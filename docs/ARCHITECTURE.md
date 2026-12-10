# Form-Builder Architecture

## 1. Purpose

Form-Builder is a multi-tenant form design and data collection platform. It provides:

- Form and JSON Schema design.
- Validated form submission.
- Durable ingestion and asynchronous batch persistence.
- Tenant-isolated PostgreSQL databases.
- Filtered record querying and saved views.
- Temporal workflows and approval actions.
- REST and Kafka-based delivery integrations.
- HMAC-signed webhooks, retries, and dead-letter queues.
- Auditing and time-boxed support access.

## 2. Repository Layout

```text
Form-Builder/
├── backend/        Spring Boot 3, Java 21, Maven
├── frontend/       React + Vite + TypeScript
├── deploy/         docker-compose.yml, Helm charts
└── docs/           Architecture and operational documentation
```

The backend uses `com.formbuilder` as the root Java package. One application JAR supports multiple runtime profiles:

- `api`
- `writer`
- `dispatcher`
- `workflow`

## 3. Backend Architecture

### 3.1 Application Entry Point

`com.formbuilder.FormBuilderApplication` is the main Spring Boot application class.

### 3.2 Tenant Isolation

Every tenant request is resolved before data access begins.

- `TenantContext` stores the tenant ID in a `ThreadLocal` and exposes `setTenant`, `id`, and `clear`.
- `TenantFilter` resolves the tenant from the JWT claim or API key.
- `TenantRegistry` loads tenant metadata from the registry database.
- `TenantDataSourceRouter` returns a jOOQ context and manages one Hikari pool per tenant.
- Caffeine caches tenant pools and evicts idle pools.
- Pool sizing is intentionally small per tenant.

Tenant database routing must never rely on user-provided schema names or SQL concatenation.

### 3.3 Registry Database

The registry database contains shared tenant control-plane data:

- `tenants`
- `api_keys`
- `support_access_grants`

Tenant metadata includes:

- `id`
- `name`
- `clusterHost`
- `dbName`
- `region`
- `kmsKeyId`
- `tier`
- `status`

### 3.4 Tenant Provisioning

`TenantProvisioningService` handles tenant lifecycle operations:

- `provision(CreateTenantRequest)` creates the tenant record and database.
- `migrateAll()` runs migrations for all tenants.
- `migrateOne(tenantId)` migrates one tenant database.
- Tenant provisioning creates an AWS KMS key and runs Flyway migrations.

Tenant deletion must suspend first, schedule database cleanup, and schedule KMS key destruction.

### 3.5 Security

- Spring Security configures an OAuth2 resource server.
- Access is protected using role-based authorization rules.
- `ApiKeyAuthFilter` authenticates machine clients.
- The tenant filter runs after authentication and sets the tenant context for the request.
- The tenant context is always cleared in a `finally` block.
- `AuditService` stores action, entity type, and entity IDs only; payloads must not be audited.
- `FieldEncryptionService` obtains or caches tenant-scoped KMS data keys and encrypts field values before storage where required.

### 3.6 Data Encryption

`FieldEncryptionService` accepts a tenant ID and plaintext. It encrypts and decrypts with a tenant-specific KMS data key and must avoid logging plaintext values.

## 4. Form Management

### 4.1 Domain Model

- `FormDefinition`: `id`, `key`, `name`, `currentVersion`, `status`
- `FormVersion`: `formId`, `version`, `jsonSchema`, `uiSchema`, `createdAt`

### 4.2 Form API

- `POST /v1/forms`
- `GET /v1/forms`
- `GET /v1/forms/{id}`
- `POST /v1/forms/{id}/versions`

`FormService` creates forms, publishes versions, retrieves forms, and lists forms.

`SchemaValidator` uses NetworkNT JSON Schema Validator and returns a `ValidationResult`.

## 5. Record Ingestion

### 5.1 Record API

- `POST /v1/forms/{id}/records`
- `GET /v1/records`
- `GET /v1/records/{id}`
- `POST /v1/records/query`

The record POST endpoint returns `202 Accepted` and requires an `Idempotency-Key` header.

### 5.2 Ingestion Flow

1. `TenantFilter` establishes tenant context.
2. `RecordIngestService.accept(...)` validates the payload and applies rate limits.
3. The service creates an ingest message and places it on the queue.
4. `RecordBatchWriter` receives a batch of messages.
5. Messages are grouped by tenant.
6. `RecordRepository.batchInsert(...)` inserts records and outbox rows in one transaction.
7. PostgreSQL `ON CONFLICT (idem_key) DO NOTHING` provides idempotency.

`IngestMessage` fields:

- `tenantId`
- `formId`
- `formVersion`
- `recordId`
- `payload`
- `idemKey`
- `receivedAt`

### 5.3 Record Storage

Tenant databases use jOOQ and PostgreSQL.

The `records` table stores:

- `id`
- `form_id`
- `form_version`
- `data` JSONB
- `status`
- `created_at`
- `idem_key` with a unique constraint

Records are partitioned by month. JSONB fields use a GIN index with `jsonb_path_ops`.

## 6. Record Querying

`FilterDsl` represents filters, sorting, limits, and cursors:

```json
{
  "and": [],
  "or": [],
  "sort": null,
  "limit": 50,
  "cursor": null
}
```

Filters support:

- `eq`
- `ne`
- `gt`
- `lt`
- `in`
- `contains`
- `exists`

`FilterCompiler` uses allowlisted fields and JSONB jOOQ conditions. SQL values are always bound parameters, never concatenated.

`QueryService.run(...)`:

- Applies a statement timeout.
- Applies a per-tenant rate limit.
- Returns `Page<RecordSummary>`.

`RecordSummary` is a slim list projection containing:

- `id`
- `formId`
- `status`
- `title`
- `createdAt`

### 6.1 Saved Views and Cache

`SavedViewController` and `SavedViewService` manage named views for users.

`ListCacheService` stores Redis-backed list cache entries keyed by tenant and view. Cache entries are evicted with `evict(tenantId)` after relevant mutations.

## 7. Workflow Engine

Workflow definitions use a JSON DSL with:

- Steps
- Conditions
- Actions

`WorkflowTrigger.onRecordCreated(...)` starts workflows after record creation.

`RecordWorkflow` is a Temporal workflow interface implemented by `RecordWorkflowImpl`.

Workflow activities include:

- Updating record status.
- Calling webhooks.
- Sending email.
- Requesting approval.

## 8. Outbox and Delivery

### 8.1 Transactional Outbox

Record mutations and outbox rows are committed in the same tenant database transaction.

`OutboxRepository.fetchPending(...)` uses `FOR UPDATE SKIP LOCKED` so multiple dispatch workers do not process the same rows.

`OutboxDispatcher.dispatch()` matches events to active subscriptions and creates deliveries.

### 8.2 Subscriptions

A `Subscription` contains:

- `id`
- `targetUrl`
- `secret`
- `eventTypes`
- `fieldAllowlist`
- `active`

Subscription APIs support CRUD and test delivery.

### 8.3 Webhook Delivery

`WebhookSender`:

- Signs payloads using HMAC.
- Applies a Resilience4j circuit breaker.
- Uses a per-tenant bulkhead.
- Performs bounded retries.

`DeliveryService` supports retry, DLQ movement, and replay.

Delivery API:

- `GET /v1/deliveries`
- `POST /v1/deliveries/{id}/replay`

The export endpoint supports pull delivery:

- `GET /v1/export/records?since=cursor`

## 9. Administration

`TenantAdminController` supports tenant creation, suspension, and deletion.

Deleting a tenant schedules KMS key destruction and tenant database cleanup rather than destroying resources synchronously.

`SupportAccessService` implements:

- Access requests.
- Approval.
- Automatic or explicit expiration.
- Audited time-boxed support access.

## 10. Database Tables

### Registry Database

- `tenants`
- `api_keys`
- `support_access_grants`

### Tenant Database

- `forms`
- `form_versions`
- `records`
- `outbox`
- `subscriptions`
- `deliveries`
- `saved_views`
- `workflows`
- `audit_log`

Tenant databases use Flyway migrations, beginning with `V1__init.sql`.

## 11. Frontend Architecture

The frontend is located in `frontend/src` and uses React, Vite, and TypeScript.

### 11.1 Entry and Routing

- `main.tsx`
- `App.tsx`
- `routes.tsx`
- `auth/AuthProvider.tsx`
- `auth/useAuth.ts`
- `auth/ProtectedRoute.tsx`

OIDC authentication uses Authorization Code Flow with PKCE through `oidc-client-ts`.

### 11.2 API Layer

- `api/client.ts`: fetch wrapper that adds bearer tokens and normalizes errors.
- `api/types.ts`: generated OpenAPI types.
- `api/forms.ts`
- `api/records.ts`
- `api/views.ts`
- `api/subscriptions.ts`
- `api/workflows.ts`

### 11.3 Pages

- `FormsPage.tsx`
- `FormBuilderPage.tsx`
- `FormFillPage.tsx`
- `RecordsPage.tsx`
- `RecordDetailPage.tsx`
- `WorkflowsPage.tsx`
- `SubscriptionsPage.tsx`
- `SettingsPage.tsx`
- `AuditPage.tsx`

### 11.4 Components

- Forms: schema renderer, field palette, and preview.
- Records: virtualized table, filter builder, filter rows, and saved views.
- Workflow: React Flow canvas, step nodes, and inspector.
- Common: layout, loading/error states, and confirmation dialogs.

### 11.5 Libraries

- `@tanstack/react-query`
- `@tanstack/react-table`
- `react-router-dom`
- `@rjsf/core`
- `reactflow`
- `oidc-client-ts`
- `zod`

### 11.6 Runtime Configuration

`public/config.json` supplies runtime API and OIDC settings so frontend containers need no rebuild for environment changes.

## 12. Deployment Architecture

### 12.1 Docker Compose

Local development services include:

- PostgreSQL
- Redis
- LocalStack
- Keycloak
- Temporal

Backend and frontend Dockerfiles build the application for local and container deployments.

### 12.2 Kubernetes Helm Chart

`deploy/helm/formbuilder/` includes deployments and supporting resources for:

- `api`
- `writer`
- `dispatcher`
- `workflow`
- `ui`

The chart also includes:

- Ingress
- HPA
- KEDA `ScaledObject`
- ConfigMaps
- Secrets references

## 13. Implementation Sequence

Recommended delivery order:

1. Repository structure and Maven/React builds.
2. Security context, tenant filter, tenant registry, and routing.
3. Flyway registry and tenant migrations.
4. Form definitions and schema publishing.
5. Record ingestion, batching, idempotency, and transactional outbox.
6. Query DSL, jOOQ repository methods, saved views, and cache.
7. Workflow models and Temporal activities.
8. Subscription, webhook, delivery, retry, DLQ, and replay APIs.
9. Admin and support access flows.
10. Frontend pages and reusable components.
11. Docker Compose and Helm production configuration.
12. Integration tests, security tests, and load tests.

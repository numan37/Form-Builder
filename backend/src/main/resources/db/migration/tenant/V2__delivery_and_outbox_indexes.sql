CREATE INDEX IF NOT EXISTS outbox_status_created_idx ON outbox(status, created_at);
CREATE INDEX IF NOT EXISTS deliveries_status_created_idx ON deliveries(status, created_at);
CREATE INDEX IF NOT EXISTS saved_views_user_created_idx ON saved_views(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS workflows_enabled_idx ON workflows(enabled);

CREATE TABLE IF NOT EXISTS workflow_approvals (
    workflow_id VARCHAR(500) PRIMARY KEY,
    record_id UUID NOT NULL REFERENCES records(id),
    approver VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    decided_at TIMESTAMPTZ
);

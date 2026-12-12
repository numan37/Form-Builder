package com.formbuilder.workflow;

import com.formbuilder.tenant.TenantContext;
import com.formbuilder.tenant.TenantDataSourceRouter;
import com.formbuilder.delivery.Delivery;
import com.formbuilder.delivery.WebhookSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Component
public class WorkflowActivities implements RecordWorkflowActivities {
    private final TenantDataSourceRouter router;
    private final WebhookSender webhookSender;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    public WorkflowActivities(TenantDataSourceRouter router, WebhookSender webhookSender,
                              ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.router = router;
        this.webhookSender = webhookSender;
        this.mailSenderProvider = mailSenderProvider;
    }

    @Override
    public String getRecordData(String tenantId, String recordId) {
        return withTenant(tenantId, () -> {
            var value = router.dsl().select(field("data", org.jooq.JSONB.class))
                    .from(table("records"))
                    .where(field("id", UUID.class).eq(UUID.fromString(recordId)))
                    .fetchOne(field("data", org.jooq.JSONB.class));
            if (value == null) throw new IllegalArgumentException("Record not found");
            return value.data();
        });
    }

    @Override
    public void updateRecordStatus(String tenantId, String recordId, String status) {
        withTenant(tenantId, () -> router.dsl().update(table("records"))
                .set(field("status", String.class), status)
                .where(field("id", UUID.class).eq(UUID.fromString(recordId))).execute());
    }

    @Override
    public void callWebhook(String targetUrl, String secret, String payload) {
        webhookSender.send(new Delivery(UUID.randomUUID(), UUID.randomUUID(), targetUrl, secret, payload));
    }

    @Override
    public void sendEmail(String recipient, String subject, String body) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            throw new IllegalStateException("Email action requires spring.mail configuration");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }

    @Override
    public void requestApproval(String tenantId, String workflowId, String recordId, String approver) {
        withTenant(tenantId, () -> router.dsl().insertInto(table("workflow_approvals"))
                .columns(field("workflow_id", String.class), field("record_id", UUID.class),
                        field("approver", String.class), field("status", String.class))
                .values(workflowId, UUID.fromString(recordId), approver, "PENDING")
                .onConflict(field("workflow_id")).doNothing()
                .execute());
    }

    private <T> T withTenant(String tenantId, java.util.function.Supplier<T> action) {
        TenantContext.setTenant(tenantId);
        try {
            return action.get();
        } finally {
            TenantContext.clear();
        }
    }
}

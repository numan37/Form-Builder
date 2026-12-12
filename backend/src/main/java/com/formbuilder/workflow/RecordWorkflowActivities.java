package com.formbuilder.workflow;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface RecordWorkflowActivities {
    @ActivityMethod
    String getRecordData(String tenantId, String recordId);

    @ActivityMethod
    void updateRecordStatus(String tenantId, String recordId, String status);

    @ActivityMethod
    void callWebhook(String targetUrl, String secret, String payload);

    @ActivityMethod
    void sendEmail(String recipient, String subject, String body);

    @ActivityMethod
    void requestApproval(String tenantId, String workflowId, String recordId, String approver);
}

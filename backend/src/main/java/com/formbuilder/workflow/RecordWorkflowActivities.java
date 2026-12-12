package com.formbuilder.workflow;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface RecordWorkflowActivities {
    @ActivityMethod
    void updateRecordStatus(String recordId, String status);

    @ActivityMethod
    void callWebhook(String targetUrl, String payload);

    @ActivityMethod
    void sendEmail(String recipient, String subject, String body);

    @ActivityMethod
    void requestApproval(String recordId, String approver);
}

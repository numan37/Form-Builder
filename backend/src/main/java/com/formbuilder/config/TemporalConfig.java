package com.formbuilder.config;

import com.formbuilder.workflow.RecordWorkflowImpl;
import com.formbuilder.workflow.WorkflowActivities;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "formbuilder.temporal", name = "enabled", havingValue = "true")
public class TemporalConfig {
    @Bean(destroyMethod = "shutdown")
    public WorkerFactory workerFactory(WorkflowActivities activities) {
        String address = System.getenv().getOrDefault("TEMPORAL_ADDRESS", "localhost:7233");
        WorkflowServiceStubs service = WorkflowServiceStubs.newInstance(
                WorkflowServiceStubsOptions.newBuilder().setTarget(address).build());
        WorkflowClient client = WorkflowClient.newInstance(service,
                WorkflowClientOptions.newBuilder().build());
        WorkerFactory factory = WorkerFactory.newInstance(client);
        Worker worker = factory.newWorker("formbuilder-workflows");
        worker.registerWorkflowImplementationTypes(RecordWorkflowImpl.class);
        worker.registerActivitiesImplementations(activities);
        factory.start();
        return factory;
    }
}

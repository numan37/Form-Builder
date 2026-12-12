package com.formbuilder.workflow;

import org.springframework.http.HttpStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/v1/workflow-approvals")
@ConditionalOnProperty(prefix = "formbuilder.temporal", name = "enabled", havingValue = "true")
public class WorkflowApprovalController {
    private final WorkflowApprovalService service;

    public WorkflowApprovalController(WorkflowApprovalService service) {
        this.service = service;
    }

    @GetMapping
    public List<WorkflowApprovalService.Approval> list() {
        return service.list();
    }

    @PostMapping("/{workflowId}/decision")
    public void decide(@PathVariable String workflowId, @RequestBody DecisionRequest request) {
        try {
            service.decide(workflowId, request.decision());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
    }

    public record DecisionRequest(String decision) {}
}

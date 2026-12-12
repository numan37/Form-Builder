package com.formbuilder.workflow;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/workflows")
public class WorkflowController {
    private final WorkflowService service;

    public WorkflowController(WorkflowService service) { this.service = service; }

    @GetMapping
    public List<WorkflowDefinition> list() { return service.list(); }

    @GetMapping("/{id}")
    public WorkflowDefinition get(@PathVariable UUID id) {
        var workflow = service.get(id);
        if (workflow == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return workflow;
    }

    @PostMapping
    public WorkflowDefinition create(@RequestBody CreateWorkflowRequest request) { return service.create(request); }

    @PutMapping("/{id}")
    public WorkflowDefinition update(@PathVariable UUID id, @RequestBody CreateWorkflowRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/enable")
    public WorkflowDefinition enable(@PathVariable UUID id) { return service.setEnabled(id, true); }

    @PostMapping("/{id}/disable")
    public WorkflowDefinition disable(@PathVariable UUID id) { return service.setEnabled(id, false); }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) { service.delete(id); }
}

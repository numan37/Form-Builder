package com.formbuilder.forms;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/forms")
public class FormController {
    private final FormService formService;

    public FormController(FormService formService) {
        this.formService = formService;
    }

    @PostMapping
    public ResponseEntity<FormDefinition> create(@RequestBody CreateFormRequest request) {
        FormDefinition created = formService.create(request);
        return ResponseEntity.created(URI.create("/v1/forms/" + created.id())).body(created);
    }

    @GetMapping
    public List<FormDefinition> list() {
        return formService.list();
    }

    @GetMapping("/{id}")
    public FormDefinition get(@PathVariable UUID id) {
        return formService.get(id);
    }

    @GetMapping("/{id}/versions/{version}")
    public FormVersion getVersion(@PathVariable UUID id, @PathVariable int version) {
        return formService.getVersion(id, version);
    }

    @PostMapping("/{id}/versions")
    public FormDefinition publish(@PathVariable UUID id, @RequestBody PublishVersionRequest request) {
        return formService.publishVersion(id, request);
    }
}

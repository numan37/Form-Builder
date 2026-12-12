package com.formbuilder.savedviews;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.security.Principal;

@RestController
@RequestMapping("/v1/saved-views")
public class SavedViewController {
    private final SavedViewService service;

    public SavedViewController(SavedViewService service) { this.service = service; }

    @PostMapping
    public SavedView create(Principal principal,
                            @RequestBody CreateSavedViewRequest request) {
        return service.create(principal.getName(), request);
    }

    @GetMapping
    public List<SavedView> list(Principal principal) {
        return service.list(principal.getName());
    }

    @DeleteMapping("/{id}")
    public void delete(Principal principal, @PathVariable UUID id) {
        service.delete(principal.getName(), id);
    }
}

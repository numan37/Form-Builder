package com.formbuilder.savedviews;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/saved-views")
public class SavedViewController {
    private final SavedViewService service;

    public SavedViewController(SavedViewService service) { this.service = service; }

    @PostMapping
    public SavedView create(@RequestHeader("X-User-ID") String userId,
                            @RequestBody CreateSavedViewRequest request) {
        return service.create(userId, request);
    }

    @GetMapping
    public List<SavedView> list(@RequestHeader("X-User-ID") String userId) {
        return service.list(userId);
    }

    @DeleteMapping("/{id}")
    public void delete(@RequestHeader("X-User-ID") String userId, @PathVariable UUID id) {
        service.delete(userId, id);
    }
}

package com.formbuilder.delivery;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/deliveries")
public class DeliveryController {
    private final DeliveryService service;

    public DeliveryController(DeliveryService service) { this.service = service; }

    @GetMapping
    public List<DeliveryService.DeliveryRecord> list() { return service.list(); }

    @PostMapping("/{id}/replay")
    public void replay(@PathVariable UUID id) {
        try { service.replay(id); }
        catch (IllegalArgumentException exception) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage()); }
    }
}

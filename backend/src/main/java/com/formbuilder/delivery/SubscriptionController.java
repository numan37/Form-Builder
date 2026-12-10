package com.formbuilder.delivery;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/subscriptions")
public class SubscriptionController {
    private final SubscriptionService service;
    private final WebhookSender sender;

    public SubscriptionController(SubscriptionService service, WebhookSender sender) {
        this.service = service;
        this.sender = sender;
    }

    @GetMapping
    public List<Subscription> list() { return service.list(); }

    @GetMapping("/{id}")
    public Subscription get(@PathVariable UUID id) {
        Subscription subscription = service.get(id);
        if (subscription == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return subscription;
    }

    @PostMapping
    public Subscription create(@RequestBody CreateSubscriptionRequest request) { return service.create(request); }

    @PutMapping("/{id}")
    public void update(@PathVariable UUID id, @RequestBody CreateSubscriptionRequest request) { service.update(id, request); }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) { service.delete(id); }

    @PostMapping("/{id}/test")
    public String test(@PathVariable UUID id) {
        Subscription subscription = service.get(id);
        if (subscription == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        sender.send(new Delivery(UUID.randomUUID(), id, subscription.targetUrl(), subscription.secret(),
                "{\"event\":\"subscription.test\"}"));
        return "TEST_DELIVERY_ACCEPTED";
    }
}

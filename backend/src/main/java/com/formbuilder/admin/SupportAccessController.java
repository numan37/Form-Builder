package com.formbuilder.admin;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/v1/admin/support-access")
public class SupportAccessController {
    private final SupportAccessService service;

    public SupportAccessController(SupportAccessService service) {
        this.service = service;
    }

    public record RequestAccess(UUID tenantId, String supportUserId, String reason, Instant expiresAt) {}

    @PostMapping("/request")
    @ResponseStatus(HttpStatus.CREATED)
    public UUID request(@RequestBody RequestAccess request) {
        return service.requestAccess(request.tenantId(), request.supportUserId(), request.reason(), request.expiresAt());
    }

    @PostMapping("/{grantId}/approve")
    public void approve(@PathVariable UUID grantId, @RequestParam String approvedBy) {
        service.approve(grantId, approvedBy);
    }

    @PostMapping("/{grantId}/expire")
    public void expire(@PathVariable UUID grantId) {
        service.expire(grantId);
    }
}

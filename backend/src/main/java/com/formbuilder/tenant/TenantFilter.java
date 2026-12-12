package com.formbuilder.tenant;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class TenantFilter extends OncePerRequestFilter {
    private final TenantRegistry tenantRegistry;

    public TenantFilter(TenantRegistry tenantRegistry) {
        this.tenantRegistry = tenantRegistry;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (request.getRequestURI().startsWith("/actuator/")) return true;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return request.getRequestURI().startsWith("/v1/admin/")
                && authentication != null
                && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            String tenantId = resolveTenant();
            if (tenantId == null || tenantId.isBlank()) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Authenticated tenant is required");
                return;
            }
            Tenant tenant;
            try {
                tenant = tenantRegistry.get(tenantId);
            } catch (TenantNotFoundException exception) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Tenant is not registered");
                return;
            }
            if (!"ACTIVE".equalsIgnoreCase(tenant.status())) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Tenant is suspended");
                return;
            }
            TenantContext.setTenant(tenantId);
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private String resolveTenant() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) return null;
        Object principal = authentication.getPrincipal();
        if (principal instanceof Jwt jwt) {
            Object claim = jwt.getClaim("tenant_id");
            return claim == null ? null : claim.toString();
        }
        // API-key authentication stores the verified tenant ID as its principal.
        if (principal instanceof String tenantId && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_MACHINE"))) {
            return tenantId;
        }
        return null;
    }
}

package com.formbuilder.tenant;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            String tenantId = resolveTenant(request);
            if (tenantId == null) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Tenant ID is required");
                return;
            }
            Tenant tenant = tenantRegistry.get(tenantId);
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

    private String resolveTenant(HttpServletRequest request) {
        Object principal = SecurityContextHolder.getContext().getAuthentication() != null
                ? SecurityContextHolder.getContext().getAuthentication().getPrincipal() : null;
        if (principal instanceof Jwt jwt) {
            Object claim = jwt.getClaim("tenant_id");
            if (claim != null) return claim.toString();
        }
        return request.getHeader("X-Tenant-ID");
    }
}

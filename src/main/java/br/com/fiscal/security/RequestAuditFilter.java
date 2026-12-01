package br.com.fiscal.security;

import br.com.fiscal.infrastructure.AuditContext;
import br.com.fiscal.infrastructure.AuditLog;
import br.com.fiscal.model.AuditModels.RequestEvent;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.service.SecurityAuditService;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.slf4j.MDC;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

public class RequestAuditFilter extends OncePerRequestFilter {
    private static final Set<String> METHODS =
            Set.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS");
    private final SecurityAuditService audit;

    public RequestAuditFilter(SecurityAuditService audit) {
        this.audit = audit;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (!path.startsWith("/api/")
                && !path.startsWith("/login/oauth2/code/")
                && !path.startsWith("/oauth2/authorization/")) return true;
        return "GET".equals(request.getMethod())
                && Set.of(
                                "/api/auth/session",
                                "/api/me",
                                "/api/dashboard",
                                "/api/office/dashboard",
                                "/api/municipalities")
                        .contains(path);
    }

    private AuthModels.Account actor(HttpServletRequest request) {
        Object declared = request.getAttribute(AuditContext.ACTOR_ATTRIBUTE);
        if (declared instanceof AuthModels.Account account) return account;
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                        && authentication.getPrincipal() instanceof AuthModels.Account account
                ? account
                : null;
    }

    private String sourceIp(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        return ip != null && ip.length() <= 45 && ip.matches("[0-9a-fA-F:.%]+") ? ip : null;
    }

    private UUID resourceId(HttpServletRequest request) {
        if (AuditContext.resourceId() != null) return AuditContext.resourceId();
        Object variables = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (variables instanceof java.util.Map<?, ?> values) {
            Object id =
                    values.containsKey("recipientId")
                            ? values.get("recipientId")
                            : values.get("id");
            if (id instanceof String value)
                try {
                    return UUID.fromString(value);
                } catch (IllegalArgumentException ignored) {
                }
        }
        return null;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        UUID requestId = UUID.randomUUID();
        String previous = MDC.get(AuditContext.REQUEST_ID);
        String previousResource = MDC.get("auditResourceId");
        MDC.remove("auditResourceId");
        MDC.put(AuditContext.REQUEST_ID, requestId.toString());
        response.setHeader("X-Request-ID", requestId.toString());
        long start = System.nanoTime();
        boolean failed = false;
        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException ex) {
            failed = true;
            throw ex;
        } finally {
            try {
                int status =
                        request.getAttribute("audit.authStatus") instanceof Integer authStatus
                                ? authStatus
                                : failed && response.getStatus() < 400 ? 500 : response.getStatus();
                Object pattern =
                        request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
                // Log the server's route template, never an actual URL or query string
                // (CNPJ/tokens).
                String route =
                        pattern instanceof String value
                                        && value.startsWith("/api/")
                                        && value.length() <= 160
                                ? value
                                : request.getRequestURI().startsWith("/login/oauth2/code/")
                                        ? "/login/oauth2/code/**"
                                        : request.getRequestURI()
                                                        .startsWith("/oauth2/authorization/")
                                                ? "/oauth2/authorization/**"
                                                : "/api/**";
                String method =
                        METHODS.contains(request.getMethod()) ? request.getMethod() : "OTHER";
                long duration = Math.max(0, (System.nanoTime() - start) / 1_000_000);
                var actor = actor(request);
                UUID resourceId = resourceId(request);
                AuditLog.request(requestId, actor, resourceId, method, route, status, duration);
                try {
                    audit.record(
                            new RequestEvent(
                                    requestId,
                                    actor,
                                    resourceId,
                                    method,
                                    route,
                                    status,
                                    duration,
                                    sourceIp(request)));
                } catch (RuntimeException unavailable) {
                    AuditLog.unavailable(requestId);
                }
            } finally {
                if (previousResource == null) MDC.remove("auditResourceId");
                else MDC.put("auditResourceId", previousResource);
                if (previous == null) MDC.remove(AuditContext.REQUEST_ID);
                else MDC.put(AuditContext.REQUEST_ID, previous);
            }
        }
    }
}

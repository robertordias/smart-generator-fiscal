package br.com.fiscal.security;

import br.com.fiscal.model.AuthModels.Account;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class RateLimitFilter extends OncePerRequestFilter {
    private final RequestLimits limits;
    private final boolean identityOnly;

    public RateLimitFilter(RequestLimits limits) {
        this(limits, false);
    }

    public RateLimitFilter(RequestLimits limits, boolean identityOnly) {
        this.limits = limits;
        this.identityOnly = identityOnly;
    }

    @Override
    protected String getAlreadyFilteredAttributeName() {
        return getClass().getName() + "." + identityOnly;
    }

    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!path.startsWith("/api/") && !path.startsWith("/oauth2/")) {
            chain.doFilter(request, response);
            return;
        }
        boolean login = path.equals("/api/auth/login") || path.startsWith("/oauth2/authorization/");
        boolean allowed =
                identityOnly
                        || limits.allow(
                                (login ? "login:" : "ip:") + request.getRemoteAddr(),
                                login ? 10 : 240);
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (identityOnly && auth != null && auth.getPrincipal() instanceof Account account) {
            request.setAttribute(
                    br.com.fiscal.infrastructure.AuditContext.ACTOR_ATTRIBUTE, account);
            allowed &= limits.allow("user:" + account.tenant() + ":" + account.username(), 120);
            allowed &= limits.allow("tenant:" + account.tenant(), 1200);
            if (request.getMethod().equals("POST") && path.endsWith("/transmit"))
                allowed &= limits.allow("issue:" + account.tenant() + ":" + account.issuer(), 30);
        }
        if (!allowed) {
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Limite temporário de requisições excedido\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}

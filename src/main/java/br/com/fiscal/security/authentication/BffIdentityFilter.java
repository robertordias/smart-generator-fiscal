package br.com.fiscal.security.authentication;

import br.com.fiscal.infrastructure.AuditContext;
import br.com.fiscal.model.AuthModels.Account;
import br.com.fiscal.repository.MembershipRepository;
import br.com.fiscal.service.*;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.*;
import java.util.UUID;

/** Browser sees an HttpOnly session; authorized client and refresh tokens remain server-side. */
public class BffIdentityFilter extends OncePerRequestFilter {
    public static final String ACCOUNT = BffIdentityFilter.class.getName() + ".account";
    public static final String DEADLINE = BffIdentityFilter.class.getName() + ".deadline";
    public static final String COMPANY = BffIdentityFilter.class.getName() + ".company";
    private final MembershipRepository identities;
    private final MembershipService memberships;
    private final UserService users;
    private final OAuth2AuthorizedClientManager clients;
    private final JwtDecoder decoder;
    private final Clock clock;

    public BffIdentityFilter(
            MembershipRepository identities,
            MembershipService memberships,
            UserService users,
            OAuth2AuthorizedClientManager clients,
            JwtDecoder decoder,
            Clock clock) {
        this.identities = identities;
        this.memberships = memberships;
        this.users = users;
        this.clients = clients;
        this.decoder = decoder;
        this.clock = clock;
    }

    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var originalContext = SecurityContextHolder.getContext();
        var original = originalContext.getAuthentication();
        if (!(original instanceof OAuth2AuthenticationToken oauth)
                || !request.getRequestURI().startsWith("/api/")) {
            chain.doFilter(request, response);
            return;
        }
        try {
            var session = request.getSession(false);
            if (session == null) throw new IllegalStateException();
            Instant deadline = (Instant) session.getAttribute(DEADLINE);
            if (deadline == null) {
                deadline = clock.instant().plus(Duration.ofHours(8));
                session.setAttribute(DEADLINE, deadline);
            }
            if (!deadline.isAfter(clock.instant())) throw new IllegalStateException();
            // Serialize refresh-token rotation for concurrent requests in this server session.
            OAuth2AuthorizedClient client;
            synchronized (session) {
                client =
                        clients.authorize(
                                OAuth2AuthorizeRequest.withClientRegistrationId("keycloak")
                                        .principal(oauth)
                                        .attribute(HttpServletRequest.class.getName(), request)
                                        .attribute(HttpServletResponse.class.getName(), response)
                                        .build());
            }
            if (client == null) throw new IllegalStateException();
            decoder.decode(client.getAccessToken().getTokenValue());
            var oidc =
                    (org.springframework.security.oauth2.core.oidc.user.OidcUser)
                            oauth.getPrincipal();
            String email =
                    identities
                            .emailForSubject(oidc.getIssuer().toString(), oidc.getSubject())
                            .orElseThrow();
            Account account =
                    memberships.resolve(
                            users.loadByEmail(email), (UUID) session.getAttribute(COMPANY));
            request.setAttribute(ACCOUNT, account);
            request.setAttribute(AuditContext.ACTOR_ATTRIBUTE, account);
            var scoped = SecurityContextHolder.createEmptyContext();
            scoped.setAuthentication(
                    UsernamePasswordAuthenticationToken.authenticated(
                            account, null, account.getAuthorities()));
            SecurityContextHolder.setContext(scoped);
            request.setAttribute("bff.oauth", oauth);
        } catch (Exception invalid) {
            var session = request.getSession(false);
            if (session != null) session.invalidate();
            SecurityContextHolder.clearContext();
            response.setStatus(401);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Sessão inválida ou expirada\"}");
            return;
        }
        try {
            chain.doFilter(request, response);
        } finally {
            if (request.getSession(false) != null)
                SecurityContextHolder.setContext(originalContext);
            else SecurityContextHolder.clearContext();
        }
    }
}

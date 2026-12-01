package br.com.fiscal.security.authentication;

import br.com.fiscal.repository.MembershipRepository;
import br.com.fiscal.security.RequestAuditFilter;
import br.com.fiscal.service.*;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.*;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.csrf.*;

import java.time.Clock;

@Configuration
@ConditionalOnProperty(name = "APP_AUTH_MODE", havingValue = "oidc")
public class OidcSecurityConfiguration {
    @Bean
    SecurityFilterChain oidcChain(
            HttpSecurity http,
            SecuritySettings settings,
            ClientRegistrationRepository registrations,
            MembershipRepository identities,
            MembershipService memberships,
            UserService users,
            OAuth2AuthorizedClientManager clients,
            JwtDecoder decoder,
            Clock clock,
            SecurityAuditService audit,
            br.com.fiscal.security.RequestLimits limits)
            throws Exception {
        settings.validate();
        br.com.fiscal.security.SecurityHeaders.apply(http);
        var resolver =
                new DefaultOAuth2AuthorizationRequestResolver(
                        registrations, "/oauth2/authorization");
        resolver.setAuthorizationRequestCustomizer(
                OAuth2AuthorizationRequestCustomizers.withPkce());
        var csrf = new HttpSessionCsrfTokenRepository();
        csrf.setHeaderName("X-CSRF-Token");
        var csrfHandler = new CsrfTokenRequestAttributeHandler();
        http.csrf(c -> c.csrfTokenRepository(csrf).csrfTokenRequestHandler(csrfHandler))
                .requestCache(c -> c.disable())
                .authorizeHttpRequests(
                        a ->
                                a.requestMatchers(
                                                "/health",
                                                "/api/auth/config",
                                                "/api/auth/csrf",
                                                "/oauth2/authorization/**",
                                                "/login/oauth2/code/**")
                                        .permitAll()
                                        .requestMatchers(
                                                "/api/auth/login", "/actuator/**", "/error")
                                        .denyAll()
                                        .anyRequest()
                                        .authenticated())
                .exceptionHandling(
                        e ->
                                e.authenticationEntryPoint(
                                                (req, res, ex) ->
                                                        error(res, 401, "Autenticação necessária"))
                                        .accessDeniedHandler(
                                                (req, res, ex) ->
                                                        error(
                                                                res,
                                                                403,
                                                                "Acesso negado ou proteção CSRF"
                                                                        + " inválida")))
                .oauth2Login(
                        o ->
                                o.authorizationEndpoint(
                                                e -> e.authorizationRequestResolver(resolver))
                                        .successHandler(
                                                (req, res, auth) -> {
                                                    try {
                                                        var oidc =
                                                                (org.springframework.security.oauth2
                                                                                .core.oidc.user
                                                                                .OidcUser)
                                                                        auth.getPrincipal();
                                                        String email =
                                                                identities
                                                                        .emailForSubject(
                                                                                oidc.getIssuer()
                                                                                        .toString(),
                                                                                oidc.getSubject())
                                                                        .orElseThrow();
                                                        var actor =
                                                                memberships.resolve(
                                                                        users.loadByEmail(email),
                                                                        null);
                                                        req.setAttribute(
                                                                br.com.fiscal.infrastructure
                                                                        .AuditContext
                                                                        .ACTOR_ATTRIBUTE,
                                                                actor);
                                                        req.setAttribute("audit.authStatus", 200);
                                                    } catch (Exception denied) {
                                                        req.setAttribute("audit.authStatus", 403);
                                                        req.getSession().invalidate();
                                                        org.springframework.security.core.context
                                                                .SecurityContextHolder
                                                                .clearContext();
                                                        res.sendRedirect(
                                                                settings.publicUrl()
                                                                        + "/?authError=1");
                                                        return;
                                                    }
                                                    req.getSession()
                                                            .setAttribute(
                                                                    BffIdentityFilter.DEADLINE,
                                                                    clock.instant()
                                                                            .plus(
                                                                                    java.time
                                                                                            .Duration
                                                                                            .ofHours(
                                                                                                    8)));
                                                    res.sendRedirect(settings.publicUrl());
                                                })
                                        .failureHandler(
                                                (req, res, ex) -> {
                                                    req.setAttribute("audit.authStatus", 401);
                                                    res.sendRedirect(
                                                            settings.publicUrl() + "/?authError=1");
                                                }))
                .oidcLogout(
                        c ->
                                c.backChannel(
                                        org.springframework.security.config.Customizer
                                                .withDefaults()))
                .logout(c -> c.disable())
                .sessionManagement(s -> s.sessionFixation(f -> f.migrateSession()))
                .addFilterBefore(
                        new BffIdentityFilter(
                                identities, memberships, users, clients, decoder, clock),
                        AuthorizationFilter.class)
                .addFilterBefore(
                        new br.com.fiscal.security.RateLimitFilter(limits, true),
                        AuthorizationFilter.class)
                .addFilterBefore(
                        new RequestAuditFilter(audit),
                        org.springframework.security.web.context.SecurityContextHolderFilter.class);
        http.addFilterAfter(
                new br.com.fiscal.security.RateLimitFilter(limits, false),
                RequestAuditFilter.class);
        return http.build();
    }

    static void error(jakarta.servlet.http.HttpServletResponse response, int code, String message)
            throws java.io.IOException {
        response.setStatus(code);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}

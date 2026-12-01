package br.com.fiscal.controller;

import br.com.fiscal.model.AuthModels.Account;
import br.com.fiscal.security.authentication.*;
import br.com.fiscal.service.MembershipService;

import jakarta.servlet.http.*;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
@ConditionalOnProperty(name = "APP_AUTH_MODE", havingValue = "oidc")
public class BffAuthController {
    private final OAuth2AuthorizedClientRepository clients;
    private final TokenRevocation revocation;
    private final SecuritySettings settings;
    private final MembershipService memberships;

    public BffAuthController(
            OAuth2AuthorizedClientRepository clients,
            TokenRevocation revocation,
            SecuritySettings settings,
            MembershipService memberships) {
        this.clients = clients;
        this.revocation = revocation;
        this.settings = settings;
        this.memberships = memberships;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrf) {
        return Map.of("csrfToken", csrf.getToken());
    }

    @GetMapping("/session")
    public br.com.fiscal.dto.response.SessionResponse session(
            HttpServletRequest request, CsrfToken csrf) {
        var account = (Account) request.getAttribute(BffIdentityFilter.ACCOUNT);
        if (account == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var user =
                new br.com.fiscal.dto.response.UserResponse(
                        account.username(),
                        account.username(),
                        account.name(),
                        account.tenant(),
                        account.issuer(),
                        account.role(),
                        "OIDC_BFF",
                        account.securityRole(),
                        account.permissions(),
                        account.companies(),
                        account.allCompanies());
        return new br.com.fiscal.dto.response.SessionResponse(
                user,
                (Instant) request.getSession().getAttribute(BffIdentityFilter.DEADLINE),
                csrf.getToken());
    }

    @PostMapping("/company")
    public br.com.fiscal.dto.response.SessionResponse company(
            @RequestBody br.com.fiscal.dto.request.ActiveCompanyRequest company,
            HttpServletRequest request,
            CsrfToken csrf) {
        var original = (Account) request.getAttribute(BffIdentityFilter.ACCOUNT);
        if (original == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var resolved = memberships.resolve(original, company.issuerId());
        if (company.issuerId() != null && !resolved.mayAccess(company.issuerId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        request.getSession().setAttribute(BffIdentityFilter.COMPANY, company.issuerId());
        request.setAttribute(BffIdentityFilter.ACCOUNT, resolved);
        return session(request, csrf);
    }

    @PostMapping("/logout")
    public br.com.fiscal.dto.response.LogoutResponse logout(
            HttpServletRequest request, HttpServletResponse response) {
        var authentication = (OAuth2AuthenticationToken) request.getAttribute("bff.oauth");
        try {
            revocation.revoke(clients.loadAuthorizedClient("keycloak", authentication, request));
        } catch (Exception ex) {
            org.slf4j.LoggerFactory.getLogger("fiscal.audit")
                    .warn("event=OIDC_REVOCATION_UNCONFIRMED");
        } finally {
            clients.removeAuthorizedClient("keycloak", authentication, request, response);
            request.getSession().invalidate();
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
        return new br.com.fiscal.dto.response.LogoutResponse(
                settings.issuer()
                        + "/protocol/openid-connect/logout?client_id="
                        + URLEncoder.encode(
                                settings.required("OIDC_CLIENT_ID"), StandardCharsets.UTF_8)
                        + "&post_logout_redirect_uri="
                        + URLEncoder.encode(settings.publicUrl(), StandardCharsets.UTF_8));
    }
}

package br.com.fiscal.service;

import static br.com.fiscal.model.AuthModels.*;

import br.com.fiscal.model.AuthModels;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class AuthService {
    private final AuthenticationManager authentication;
    private final LoginSessionService sessions;

    public AuthService(AuthenticationManager authentication, LoginSessionService sessions) {
        this.authentication = authentication;
        this.sessions = sessions;
    }

    public LoginSessionService.Issued login(Credentials credentials, String previousToken) {
        var result =
                authentication.authenticate(
                        UsernamePasswordAuthenticationToken.unauthenticated(
                                credentials.username().trim().toLowerCase(Locale.ROOT),
                                credentials.password()));
        sessions.revoke(previousToken);
        return sessions.create((AuthModels.Account) result.getPrincipal());
    }

    public void logout(String token) {
        sessions.revoke(token);
    }

    public SessionResponse describe(LoginSessionService.Session session) {
        var a = session.account();
        return new SessionResponse(
                new User(
                        a.username(),
                        a.username(),
                        a.name(),
                        a.tenant(),
                        a.issuer(),
                        a.role(),
                        "NFSE_NATIONAL",
                        a.securityRole(),
                        a.permissions(),
                        a.companies(),
                        a.allCompanies()),
                session.expiresAt(),
                session.csrfToken());
    }
}

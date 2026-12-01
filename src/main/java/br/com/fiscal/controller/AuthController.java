package br.com.fiscal.controller;

import static br.com.fiscal.dto.mapper.DtoMapper.toModel;
import static br.com.fiscal.dto.mapper.DtoMapper.toResponse;

import br.com.fiscal.dto.request.LoginRequest;
import br.com.fiscal.dto.response.ErrorResponse;
import br.com.fiscal.dto.response.SessionResponse;
import br.com.fiscal.infrastructure.AuditContext;
import br.com.fiscal.security.SessionAuthenticationFilter;
import br.com.fiscal.service.AuthService;
import br.com.fiscal.service.LoginSessionService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
        name = "APP_AUTH_MODE",
        havingValue = "legacy",
        matchIfMissing = true)
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;
    private final boolean secureCookie;

    public AuthController(AuthService service, Environment env) {
        this.service = service;
        this.secureCookie = env.getProperty("APP_COOKIE_SECURE", Boolean.class, false);
    }

    private void cookie(HttpServletResponse response, String token, long maxAge) {
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                ResponseCookie.from(LoginSessionService.COOKIE_NAME, token)
                        .httpOnly(true)
                        .secure(secureCookie)
                        .sameSite("Strict")
                        .path("/api")
                        .maxAge(maxAge)
                        .build()
                        .toString());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
    }

    @PostMapping(value = "/login", consumes = "application/json")
    public SessionResponse login(
            @Valid @RequestBody LoginRequest credentials,
            HttpServletRequest request,
            HttpServletResponse response) {
        var issued =
                service.login(toModel(credentials), SessionAuthenticationFilter.cookie(request));
        request.setAttribute(AuditContext.ACTOR_ATTRIBUTE, issued.session().account());
        cookie(response, issued.token(), LoginSessionService.LIFETIME.toSeconds());
        return toResponse(service.describe(issued.session()));
    }

    @GetMapping("/session")
    public SessionResponse session(HttpServletRequest request, HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        var session =
                (LoginSessionService.Session)
                        request.getAttribute(LoginSessionService.REQUEST_ATTRIBUTE);
        if (session == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return toResponse(service.describe(session));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        service.logout(SessionAuthenticationFilter.cookie(request));
        cookie(response, "", 0);
    }

    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse invalidCredentials() {
        return new ErrorResponse("E-mail ou senha incorretos.");
    }
}

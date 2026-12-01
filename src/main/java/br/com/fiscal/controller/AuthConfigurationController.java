package br.com.fiscal.controller;

import br.com.fiscal.security.authentication.SecuritySettings;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthConfigurationController {
    private final SecuritySettings settings;

    public AuthConfigurationController(SecuritySettings settings) {
        this.settings = settings;
        settings.validate();
    }

    @GetMapping("/config")
    public br.com.fiscal.dto.response.AuthConfigurationResponse configuration() {
        return new br.com.fiscal.dto.response.AuthConfigurationResponse(
                settings.oidc() ? "oidc" : "legacy",
                settings.oidc() ? "/oauth2/authorization/keycloak" : null);
    }
}

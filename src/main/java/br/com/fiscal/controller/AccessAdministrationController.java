package br.com.fiscal.controller;

import br.com.fiscal.dto.request.*;
import br.com.fiscal.model.AuthModels.Account;
import br.com.fiscal.service.AccessAdministrationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/security/users")
public class AccessAdministrationController {
    private final AccessAdministrationService service;

    public AccessAdministrationController(AccessAdministrationService service) {
        this.service = service;
    }

    @PutMapping("/{id}/membership")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void grant(
            @AuthenticationPrincipal Account actor,
            @PathVariable UUID id,
            @Valid @RequestBody MembershipRequest input) {
        service.grant(actor, id, input.issuerId(), input.role(), input.permissions());
    }

    @DeleteMapping("/{id}/membership")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(
            @AuthenticationPrincipal Account actor,
            @PathVariable UUID id,
            @RequestParam(required = false) UUID issuerId) {
        service.revoke(actor, id, issuerId);
    }

    @PostMapping("/{id}/identity")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void bind(
            @AuthenticationPrincipal Account actor,
            @PathVariable UUID id,
            @Valid @RequestBody IdentityBindingRequest input) {
        service.bind(actor, id, input.subject());
    }
}

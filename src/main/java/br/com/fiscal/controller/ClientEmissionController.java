package br.com.fiscal.controller;

import static br.com.fiscal.dto.mapper.DtoMapper.toModel;
import static br.com.fiscal.dto.mapper.DtoMapper.toResponse;

import br.com.fiscal.dto.mapper.DtoMapper;
import br.com.fiscal.dto.request.CreateClientDraftRequest;
import br.com.fiscal.dto.request.CreateClientUserRequest;
import br.com.fiscal.dto.request.SaveClientAccessRequest;
import br.com.fiscal.dto.response.ClientAccessLinkResponse;
import br.com.fiscal.dto.response.ClientAccessResponse;
import br.com.fiscal.dto.response.ClientSetupResponse;
import br.com.fiscal.dto.response.ClientUserResponse;
import br.com.fiscal.dto.response.DraftResponse;
import br.com.fiscal.dto.response.NfseResponse;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.service.ClientEmissionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ClientEmissionController {
    private final ClientEmissionService service;

    public ClientEmissionController(ClientEmissionService service) {
        this.service = service;
    }

    @GetMapping("/issuers/{id}/client-access")
    public ClientAccessResponse configuration(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return toResponse(service.configuration(a, id));
    }

    @GetMapping("/issuers/{id}/client-access/link")
    public ClientAccessLinkResponse accessLink(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return toResponse(service.accessLink(a, id));
    }

    @PutMapping("/issuers/{id}/client-access")
    public ClientAccessResponse configure(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @Valid @RequestBody SaveClientAccessRequest input) {
        return toResponse(service.configure(a, id, toModel(input)));
    }

    @GetMapping("/issuers/{id}/client-access/users")
    public List<ClientUserResponse> users(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return service.users(a, id).stream().map(DtoMapper::toResponse).toList();
    }

    @PostMapping("/issuers/{id}/client-access/users")
    @ResponseStatus(HttpStatus.CREATED)
    public ClientUserResponse createUser(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @Valid @RequestBody CreateClientUserRequest input) {
        return toResponse(service.createUser(a, id, toModel(input)));
    }

    @GetMapping("/client/setup")
    public ClientSetupResponse setup(
            @AuthenticationPrincipal AuthModels.Account a, @RequestParam LocalDate competence) {
        return toResponse(service.setup(a, competence));
    }

    @PostMapping("/client/drafts")
    @ResponseStatus(HttpStatus.CREATED)
    public DraftResponse draft(
            @AuthenticationPrincipal AuthModels.Account a,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody CreateClientDraftRequest input) {
        return toResponse(service.draft(a, key, toModel(input)));
    }

    @GetMapping("/client/drafts/{id}")
    public DraftResponse getDraft(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return toResponse(service.getDraft(a, id));
    }

    @PostMapping("/client/drafts/{id}/prepare")
    @ResponseStatus(HttpStatus.CREATED)
    public NfseResponse prepare(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return toResponse(service.prepare(a, id));
    }
}

package br.com.fiscal.controller;

import static br.com.fiscal.dto.mapper.DtoMapper.toModel;
import static br.com.fiscal.dto.mapper.DtoMapper.toResponse;

import br.com.fiscal.config.NfseSettings;
import br.com.fiscal.dto.mapper.DtoMapper;
import br.com.fiscal.dto.request.CancelNfseRequest;
import br.com.fiscal.dto.request.ConfirmIssuerRequest;
import br.com.fiscal.dto.request.ImportCertificateRequest;
import br.com.fiscal.dto.request.PrepareNfseRequest;
import br.com.fiscal.dto.request.SaveNfseProfileRequest;
import br.com.fiscal.dto.request.SaveProxyRequest;
import br.com.fiscal.dto.response.CertificateResponse;
import br.com.fiscal.dto.response.NfseAuditResponse;
import br.com.fiscal.dto.response.NfseConfigurationResponse;
import br.com.fiscal.dto.response.NfsePageResponse;
import br.com.fiscal.dto.response.NfseProfileResponse;
import br.com.fiscal.dto.response.NfseResponse;
import br.com.fiscal.dto.response.ProxyResponse;
import br.com.fiscal.dto.response.SharingResponse;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.service.CertificateService;
import br.com.fiscal.service.NfseService;

import jakarta.validation.Valid;

import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/nfse")
public class NfseController {
    private final NfseService service;
    private final CertificateService vault;
    private final NfseSettings settings;

    public NfseController(NfseService service, CertificateService vault, NfseSettings settings) {
        this.service = service;
        this.vault = vault;
        this.settings = settings;
    }

    @GetMapping("/config")
    public NfseConfigurationResponse config() {
        var config = settings.describe();
        return new NfseConfigurationResponse(
                (String) config.get("environment"),
                (boolean) config.get("productionEnabled"),
                (boolean) config.get("vaultConfigured"),
                (boolean) config.get("trustConfigured"),
                (String) config.get("layoutVersion"),
                (boolean) config.get("officialAuthorizationTested"));
    }

    @GetMapping("/certificates")
    public List<CertificateResponse> certificates(@AuthenticationPrincipal AuthModels.Account a) {
        return vault.list(a).stream().map(DtoMapper::toResponse).toList();
    }

    @PostMapping("/certificates")
    @ResponseStatus(HttpStatus.CREATED)
    public CertificateResponse certificate(
            @AuthenticationPrincipal AuthModels.Account a,
            @Valid @RequestBody ImportCertificateRequest input) {
        return toResponse(vault.importCertificate(a, toModel(input)));
    }

    @DeleteMapping("/certificates/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        vault.revoke(a, id);
    }

    @PostMapping("/certificates/{id}/rotate-key")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rotateKey(@AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        vault.rotateKey(a, id);
    }

    @GetMapping("/issuers/{id}/proxy")
    public ProxyResponse proxy(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return toResponse(service.proxy(a, id));
    }

    @PutMapping("/issuers/{id}/proxy")
    public ProxyResponse proxy(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @Valid @RequestBody SaveProxyRequest input) {
        return toResponse(service.saveProxy(a, id, toModel(input)));
    }

    @GetMapping("/issuers/{id}/profile")
    public NfseProfileResponse profile(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return toResponse(service.profile(a, id));
    }

    @PutMapping("/issuers/{id}/profile")
    public NfseProfileResponse profile(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @Valid @RequestBody SaveNfseProfileRequest input) {
        return toResponse(service.saveProfile(a, id, toModel(input)));
    }

    @PostMapping("/prepare")
    @ResponseStatus(HttpStatus.CREATED)
    public NfseResponse prepare(
            @AuthenticationPrincipal AuthModels.Account a,
            @Valid @RequestBody PrepareNfseRequest input) {
        return toResponse(service.prepare(a, toModel(input)));
    }

    @GetMapping("/notes")
    public NfsePageResponse list(
            @AuthenticationPrincipal AuthModels.Account a,
            @RequestParam(required = false) UUID issuerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String environment,
            @RequestParam(required = false) java.time.LocalDate from,
            @RequestParam(required = false) java.time.LocalDate to,
            @RequestParam(defaultValue = "") String search) {
        return toResponse(
                service.list(a, issuerId, page, size, status, environment, from, to, search));
    }

    @GetMapping("/notes/{id}/sharing")
    public SharingResponse sharing(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return toResponse(service.sharing(a, id));
    }

    @GetMapping("/notes/{id}")
    public NfseResponse note(@AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return toResponse(service.get(a, id));
    }

    @PostMapping("/notes/{id}/transmit")
    public NfseResponse transmit(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @Valid @RequestBody ConfirmIssuerRequest input) {
        return toResponse(service.transmit(a, id, toModel(input)));
    }

    @PostMapping("/notes/{id}/query")
    public NfseResponse query(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return toResponse(service.reconcile(a, id));
    }

    @PostMapping("/notes/{id}/cancel")
    public NfseResponse cancel(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @Valid @RequestBody CancelNfseRequest input) {
        return toResponse(service.cancel(a, id, toModel(input)));
    }

    @PostMapping("/notes/{id}/retry-cancel")
    public NfseResponse retryCancel(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @Valid @RequestBody ConfirmIssuerRequest input) {
        return toResponse(service.retryCancel(a, id, toModel(input)));
    }

    @GetMapping("/notes/{id}/audit")
    public NfseAuditResponse audit(
            @AuthenticationPrincipal AuthModels.Account account, @PathVariable UUID id) {
        return toResponse(service.auditReport(account, id));
    }

    @GetMapping("/notes/{id}/history")
    public List<Map<String, Object>> history(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return service.history(a, id);
    }

    @GetMapping("/notes/{id}/files/{kind}")
    public ResponseEntity<byte[]> file(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @PathVariable String kind) {
        byte[] content = service.artifact(a, id, kind).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + kind + "-" + id + ".xml\"")
                .body(content);
    }
}

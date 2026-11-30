package br.com.fiscal.controller;

import static br.com.fiscal.dto.mapper.DtoMapper.toModel;
import static br.com.fiscal.dto.mapper.DtoMapper.toResponse;

import br.com.fiscal.dto.mapper.DtoMapper;
import br.com.fiscal.dto.request.CreateDraftRequest;
import br.com.fiscal.dto.request.CreateIssuerRequest;
import br.com.fiscal.dto.request.FiscalDefaultsRequest;
import br.com.fiscal.dto.request.LinkRecipientRequest;
import br.com.fiscal.dto.request.SaveRecipientRequest;
import br.com.fiscal.dto.response.CnpjLookupResponse;
import br.com.fiscal.dto.response.CurrentUserResponse;
import br.com.fiscal.dto.response.DraftDashboardResponse;
import br.com.fiscal.dto.response.DraftPageResponse;
import br.com.fiscal.dto.response.DraftResponse;
import br.com.fiscal.dto.response.FiscalDefaultsResponse;
import br.com.fiscal.dto.response.IssuerImportResponse;
import br.com.fiscal.dto.response.IssuerRegistrationResponse;
import br.com.fiscal.dto.response.IssuerResponse;
import br.com.fiscal.dto.response.RecipientCatalogResponse;
import br.com.fiscal.dto.response.RecipientLinkResponse;
import br.com.fiscal.dto.response.SavedRecipientResponse;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.service.DraftService;
import br.com.fiscal.service.FiscalDefaultsService;
import br.com.fiscal.service.IssuerService;
import br.com.fiscal.service.RecipientService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class FiscalController {
    private final IssuerService issuerService;
    private final RecipientService recipientService;
    private final FiscalDefaultsService fiscalDefaultsService;
    private final DraftService draftService;

    public FiscalController(
            IssuerService issuerService,
            RecipientService recipientService,
            FiscalDefaultsService fiscalDefaultsService,
            DraftService draftService) {
        this.issuerService = issuerService;
        this.recipientService = recipientService;
        this.fiscalDefaultsService = fiscalDefaultsService;
        this.draftService = draftService;
    }

    @PostMapping(value = "/issuers/import/preview", consumes = "multipart/form-data")
    public IssuerImportResponse previewImport(
            @AuthenticationPrincipal AuthModels.Account a,
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file,
            @RequestParam(defaultValue = "{}") String corrections)
            throws java.io.IOException {
        return toResponse(issuerService.previewImport(a, file.getBytes(), corrections));
    }

    @PostMapping(value = "/issuers/import", consumes = "multipart/form-data")
    public IssuerImportResponse importIssuers(
            @AuthenticationPrincipal AuthModels.Account a,
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file,
            @RequestParam(defaultValue = "{}") String corrections)
            throws java.io.IOException {
        return toResponse(issuerService.importIssuers(a, file.getBytes(), corrections));
    }

    @GetMapping("/issuers/{id}/registration")
    public IssuerRegistrationResponse registration(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return toResponse(issuerService.registration(a, id));
    }

    @GetMapping("/issuers/{id}/recipients/cnpj/{cnpj}")
    public CnpjLookupResponse lookupRecipient(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @PathVariable String cnpj) {
        return toResponse(issuerService.lookupRecipient(a, id, cnpj));
    }

    @GetMapping("/issuers/{id}/recipients")
    public List<SavedRecipientResponse> recipients(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return recipientService.recipients(a, id).stream().map(DtoMapper::toResponse).toList();
    }

    @PostMapping("/issuers/{id}/recipients")
    @ResponseStatus(HttpStatus.CREATED)
    public SavedRecipientResponse createRecipient(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @Valid @RequestBody SaveRecipientRequest input) {
        return toResponse(recipientService.createRecipient(a, id, toModel(input)));
    }

    @PutMapping("/issuers/{id}/recipients/{recipientId}")
    public SavedRecipientResponse updateRecipient(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @PathVariable UUID recipientId,
            @Valid @RequestBody SaveRecipientRequest input) {
        return toResponse(recipientService.updateRecipient(a, id, recipientId, toModel(input)));
    }

    @GetMapping("/recipients")
    public List<RecipientCatalogResponse> recipientCatalog(
            @AuthenticationPrincipal AuthModels.Account a) {
        return recipientService.recipientCatalog(a).stream().map(DtoMapper::toResponse).toList();
    }

    @PostMapping("/recipients/{recipientId}/issuers")
    public RecipientLinkResponse linkRecipient(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID recipientId,
            @Valid @RequestBody LinkRecipientRequest input) {
        return new RecipientLinkResponse(
                recipientService.linkRecipient(a, recipientId, toModel(input)).get("linked"));
    }

    @GetMapping("/drafts")
    public DraftPageResponse drafts(
            @AuthenticationPrincipal AuthModels.Account a,
            @RequestParam(required = false) UUID issuerId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return toResponse(draftService.drafts(a, issuerId, from, to, page, size));
    }

    @GetMapping("/dashboard")
    public DraftDashboardResponse dashboard(
            @AuthenticationPrincipal AuthModels.Account a,
            @RequestParam(required = false) UUID issuerId,
            @RequestParam LocalDate referenceDate) {
        return toResponse(draftService.dashboard(a, issuerId, referenceDate));
    }

    @GetMapping(value = "/municipalities", produces = "application/json")
    public org.springframework.core.io.Resource municipalityCatalog() {
        return issuerService.municipalityCatalog();
    }

    @GetMapping("/me")
    public CurrentUserResponse me(@AuthenticationPrincipal AuthModels.Account a) {
        return new CurrentUserResponse(a.username(), a.tenant(), a.role(), "NFSE_NATIONAL");
    }

    @PostMapping("/issuers")
    @ResponseStatus(HttpStatus.CREATED)
    public IssuerResponse createIssuer(
            @AuthenticationPrincipal AuthModels.Account a,
            @Valid @RequestBody CreateIssuerRequest input) {
        return toResponse(issuerService.createIssuer(a, toModel(input)));
    }

    @GetMapping("/issuers")
    public List<IssuerResponse> issuers(@AuthenticationPrincipal AuthModels.Account a) {
        return issuerService.issuers(a).stream().map(DtoMapper::toResponse).toList();
    }

    @PostMapping("/issuers/{id}/defaults")
    @ResponseStatus(HttpStatus.CREATED)
    public FiscalDefaultsResponse defaults(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @Valid @RequestBody FiscalDefaultsRequest v) {
        return toResponse(fiscalDefaultsService.defaults(a, id, toModel(v)));
    }

    @PutMapping("/issuers/{id}/defaults/{defaultsId}")
    public FiscalDefaultsResponse updateDefaults(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @PathVariable UUID defaultsId,
            @RequestParam int version,
            @Valid @RequestBody FiscalDefaultsRequest v) {
        return toResponse(
                fiscalDefaultsService.updateDefaults(a, id, defaultsId, version, toModel(v)));
    }

    @GetMapping("/issuers/{id}/defaults")
    public FiscalDefaultsResponse effectiveDefaults(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @RequestParam LocalDate competence,
            @RequestParam(defaultValue = "Padrão") String variantName) {
        return toResponse(fiscalDefaultsService.effectiveDefaults(a, id, competence, variantName));
    }

    @GetMapping("/issuers/{id}/services")
    public List<FiscalDefaultsResponse> services(
            @AuthenticationPrincipal AuthModels.Account a,
            @PathVariable UUID id,
            @RequestParam LocalDate competence) {
        return fiscalDefaultsService.services(a, id, competence).stream()
                .map(DtoMapper::toResponse)
                .toList();
    }

    @PostMapping("/drafts")
    @ResponseStatus(HttpStatus.CREATED)
    public DraftResponse draft(
            @AuthenticationPrincipal AuthModels.Account a,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody CreateDraftRequest v) {
        return toResponse(draftService.draft(a, key, toModel(v)));
    }

    @GetMapping("/drafts/{id}")
    public DraftResponse getDraft(
            @AuthenticationPrincipal AuthModels.Account a, @PathVariable UUID id) {
        return toResponse(draftService.getDraft(a, id));
    }
}

package br.com.fiscal.service;

import static br.com.fiscal.model.FiscalModels.*;

import br.com.fiscal.domain.InvoiceForm;
import br.com.fiscal.infrastructure.AuditContext;
import br.com.fiscal.infrastructure.JsonCodec;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.repository.DraftRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.*;

@Service
public class DraftService {
    private final DraftRepository drafts;
    private final IssuerService issuerService;
    private final FiscalDefaultsService fiscalDefaultsService;
    private final JsonCodec json;

    public DraftService(
            DraftRepository drafts,
            IssuerService issuerService,
            FiscalDefaultsService fiscalDefaultsService,
            JsonCodec json) {
        this.drafts = drafts;
        this.issuerService = issuerService;
        this.fiscalDefaultsService = fiscalDefaultsService;
        this.json = json;
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public DraftPage drafts(
            AuthModels.Account a, UUID issuerId, LocalDate from, LocalDate to, int page, int size) {
        if (page < 0
                || page > 100000
                || size < 1
                || size > 100
                || (from != null && to != null && from.isAfter(to)))
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Paginação ou período inválido");
        return drafts.list(
                a.tenant(), issuerService.scopedIssuer(a, issuerId), from, to, page, size);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public Dashboard dashboard(AuthModels.Account a, UUID issuerId, LocalDate referenceDate) {
        return drafts.dashboard(
                a.tenant(), a.issuer(), issuerService.scopedIssuer(a, issuerId), referenceDate);
    }

    private String serialize(Object value) {
        return json.encode(value);
    }

    private String hash(Object value) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(serialize(value).getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:create')")
    @Transactional
    public Draft draft(AuthModels.Account a, String key, DraftInput v) {
        if (!key.matches("[a-zA-Z0-9_-]{1,100}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key inválida");
        issuerService.issuer(a, v.issuerId(), true);
        var previous = drafts.previous(a.tenant(), key);
        if (previous.isPresent()) {
            if (!hash(v).equals(previous.get().requestHash()))
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Chave reutilizada com outro conteúdo");
            return getDraft(a, previous.get().id());
        }
        var defaults =
                fiscalDefaultsService.resolve(a, v.issuerId(), v.competence(), v.variantName());
        boolean override =
                v.description() != null && !v.description().equals(defaults.values().description());
        if (override
                && (v.overrideReason() == null
                        || v.overrideReason().isBlank()
                        || v.description().isBlank()))
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Alteração da descrição exige texto e justificativa");
        String description = override ? v.description() : defaults.values().description();
        InvoiceForm.Totals totals = null;
        FiscalDefaults source = null;
        if (v.commercial() != null) {
            totals = InvoiceForm.calculate(v.commercial());
            if (totals.gross().compareTo(v.amount()) != 0)
                throw new ResponseStatusException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "Valor informado difere da soma dos itens");
            var applied = InvoiceForm.applied(defaults.values(), v.commercial());
            if (InvoiceForm.changed(defaults.values(), applied)) {
                if (!a.hasPermission("company:manage"))
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "As regras fiscais do cliente são definidas pelo contador");
                if (v.overrideReason() == null || v.overrideReason().isBlank())
                    throw new ResponseStatusException(
                            HttpStatus.UNPROCESSABLE_ENTITY,
                            "Alterar retenções ou alíquotas do padrão exige justificativa");
                source = defaults;
                defaults = new FiscalDefaults(defaults.id(), defaults.version(), applied);
            }
            description = InvoiceForm.itemDescription(description, v.commercial());
        }
        var snapshot =
                new Snapshot(
                        defaults,
                        description,
                        override
                                ? "MANUAL"
                                : v.commercial() != null ? "SERVICE_ITEMS" : "ISSUER_DEFAULT",
                        v.overrideReason(),
                        a.username(),
                        v.commercial(),
                        totals,
                        source);
        var id = UUID.randomUUID();
        drafts.insert(
                a.tenant(),
                new Draft(id, v.issuerId(), v.competence(), v.amount(), "DRAFT", snapshot),
                key,
                hash(v));
        AuditContext.resourceId(id);
        return new Draft(id, v.issuerId(), v.competence(), v.amount(), "DRAFT", snapshot);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public Draft getDraft(AuthModels.Account a, UUID id) {
        return drafts.find(a.tenant(), a.issuer(), id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}

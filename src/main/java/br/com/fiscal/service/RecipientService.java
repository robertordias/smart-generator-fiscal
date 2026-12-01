package br.com.fiscal.service;

import static br.com.fiscal.model.FiscalModels.*;

import br.com.fiscal.domain.AccessPolicy;
import br.com.fiscal.infrastructure.AuditContext;
import br.com.fiscal.integration.NationalXml;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.model.NfseModels;
import br.com.fiscal.repository.RecipientRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class RecipientService {
    private final RecipientRepository recipients;
    private final IssuerService issuerService;

    public RecipientService(RecipientRepository recipients, IssuerService issuerService) {
        this.recipients = recipients;
        this.issuerService = issuerService;
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public List<SavedRecipient> recipients(AuthModels.Account a, UUID id) {
        issuerService.issuer(a, id, false);
        return recipients.list(a.tenant(), id);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:create')")
    @Transactional
    public SavedRecipient createRecipient(
            AuthModels.Account a, UUID id, NfseModels.Recipient input) {
        issuerService.issuer(a, id, true);
        if (!NationalXml.validTaxId(input.taxId()))
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "CPF/CNPJ do tomador inválido");
        if (recipients.duplicate(a.tenant(), id, input.taxId(), null))
            throw new DataIntegrityViolationException("CPF/CNPJ já vinculado ao prestador");
        var recipient = new SavedRecipient(UUID.randomUUID(), input);
        recipients.insert(a.tenant(), id, recipient);
        recipients.link(a.tenant(), recipient.id(), id);
        AuditContext.resourceId(recipient.id());
        return recipient;
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:create')")
    @Transactional
    public SavedRecipient updateRecipient(
            AuthModels.Account a, UUID id, UUID recipientId, NfseModels.Recipient input) {
        issuerService.issuer(a, id, false);
        recipients
                .lock(a.tenant(), recipientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!NationalXml.validTaxId(input.taxId()))
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "CPF/CNPJ do tomador inválido");
        if (!recipients.linked(a.tenant(), recipientId, id))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var linkedIssuers = recipients.linkedIssuers(a.tenant(), recipientId);
        if (!a.role().equals("GESTOR") && linkedIssuers.size() > 1)
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Tomador compartilhado: solicite ao contador a edição do cadastro");
        for (var linked : linkedIssuers) issuerService.issuer(a, linked, true);
        for (var linked : linkedIssuers)
            if (recipients.duplicate(a.tenant(), linked, input.taxId(), recipientId))
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "CPF/CNPJ já cadastrado em um dos prestadores vinculados");
        var recipient = new SavedRecipient(recipientId, input);
        if (recipients.update(a.tenant(), recipient) == 0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        AuditContext.resourceId(recipient.id());
        return recipient;
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public List<RecipientCatalog> recipientCatalog(AuthModels.Account a) {
        AccessPolicy.requireManager(a);
        var result = new LinkedHashMap<UUID, RecipientCatalog>();
        for (var issuer : issuerService.issuers(a))
            for (var row : recipients(a, issuer.id())) {
                var entry =
                        result.computeIfAbsent(
                                row.id(),
                                key -> new RecipientCatalog(key, row.values(), new ArrayList<>()));
                entry.issuerIds().add(issuer.id());
            }
        return result.values().stream()
                .sorted(Comparator.comparing(row -> row.values().name()))
                .toList();
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'company:manage')")
    @Transactional
    public Map<String, Integer> linkRecipient(
            AuthModels.Account a, UUID recipientId, RecipientLinks input) {
        AccessPolicy.requireManager(a);
        var taxId =
                recipients
                        .lock(a.tenant(), recipientId)
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Tomador não encontrado"));
        int added = 0;
        for (var target : new TreeSet<>(input.issuerIds())) {
            issuerService.issuer(a, target, true);
            if (recipients.linked(a.tenant(), recipientId, target)) continue;
            if (recipients.duplicate(a.tenant(), target, taxId, null))
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Um dos prestadores já possui outro cadastro com este CPF/CNPJ. Revise os"
                                + " cadastros antes de vincular");
            recipients.link(a.tenant(), recipientId, target);
            added++;
        }
        return Map.of("linked", added);
    }
}

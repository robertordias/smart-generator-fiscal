package br.com.fiscal.service;

import static br.com.fiscal.model.FiscalModels.*;

import br.com.fiscal.domain.AccessPolicy;
import br.com.fiscal.infrastructure.AuditContext;
import br.com.fiscal.integration.CnpjRegistry;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.model.IssuerImportModels;
import br.com.fiscal.repository.IssuerRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class IssuerService {
    private final IssuerRepository issuers;
    private final IssuerImportService csvImport;
    private final CnpjRegistry cnpjRegistry;

    public IssuerService(
            IssuerRepository issuers, IssuerImportService csvImport, CnpjRegistry cnpjRegistry) {
        this.issuers = issuers;
        this.csvImport = csvImport;
        this.cnpjRegistry = cnpjRegistry;
    }

    public IssuerImportModels.Result previewImport(
            AuthModels.Account a, byte[] bytes, String corrections) {
        AccessPolicy.requireManager(a);
        if (bytes.length > IssuerImportService.MAX_BYTES)
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Selecione um CSV de até 1 MB");
        return csvImport.preview(a, bytes, csvImport.readCorrections(corrections));
    }

    public IssuerImportModels.Result importIssuers(
            AuthModels.Account a, byte[] bytes, String corrections) {
        AccessPolicy.requireManager(a);
        if (bytes.length > IssuerImportService.MAX_BYTES)
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Selecione um CSV de até 1 MB");
        return csvImport.save(a, bytes, csvImport.readCorrections(corrections));
    }

    public IssuerImportModels.Registration registration(AuthModels.Account a, UUID id) {
        issuer(a, id, false);
        return issuers.registration(a.tenant(), id);
    }

    public CnpjRegistry.Result lookupRecipient(AuthModels.Account a, UUID id, String cnpj) {
        issuer(a, id, false);
        return cnpjRegistry.lookup(cnpj);
    }

    public UUID scopedIssuer(AuthModels.Account a, UUID requested) {
        if (requested != null) {
            issuer(a, requested, false);
            return requested;
        }
        return a.issuer();
    }

    public Issuer issuer(AuthModels.Account account, UUID id, boolean lock) {
        if (account.issuer() != null && !account.issuer().equals(id))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return issuers.find(account.tenant(), id, lock)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public org.springframework.core.io.Resource municipalityCatalog() {
        return new org.springframework.core.io.ClassPathResource("registry/municipalities.json");
    }

    public Map<String, Object> me(AuthModels.Account a) {
        return Map.of(
                "username",
                a.username(),
                "tenantId",
                a.tenant(),
                "role",
                a.role(),
                "mode",
                "NFSE_NATIONAL");
    }

    public Issuer createIssuer(AuthModels.Account a, IssuerInput input) {
        AccessPolicy.requireManager(a);
        var issuer =
                new Issuer(UUID.randomUUID(), input.cnpj(), input.name(), input.municipality());
        issuers.insert(a.tenant(), issuer);
        AuditContext.resourceId(issuer.id());
        return issuer;
    }

    public List<Issuer> issuers(AuthModels.Account a) {
        return issuers.list(a.tenant(), a.issuer());
    }
}

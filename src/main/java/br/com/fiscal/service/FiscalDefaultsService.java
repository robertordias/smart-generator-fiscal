package br.com.fiscal.service;

import static br.com.fiscal.model.FiscalModels.*;

import br.com.fiscal.domain.AccessPolicy;
import br.com.fiscal.infrastructure.AuditContext;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.repository.FiscalDefaultsRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;

@Service
public class FiscalDefaultsService {
    private final FiscalDefaultsRepository policies;
    private final IssuerService issuerService;

    public FiscalDefaultsService(FiscalDefaultsRepository policies, IssuerService issuerService) {
        this.policies = policies;
        this.issuerService = issuerService;
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'company:manage')")
    @Transactional
    public FiscalDefaults defaults(AuthModels.Account a, UUID id, DefaultsInput v) {
        AccessPolicy.requireManager(a);
        issuerService.issuer(a, id, true);
        var defaults =
                new FiscalDefaults(UUID.randomUUID(), policies.nextVersion(a.tenant(), id), v);
        policies.insert(a.tenant(), id, defaults);
        AuditContext.resourceId(defaults.id());
        return defaults;
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'company:manage')")
    @Transactional
    public FiscalDefaults updateDefaults(
            AuthModels.Account a, UUID id, UUID defaultsId, int version, DefaultsInput v) {
        AccessPolicy.requireManager(a);
        issuerService.issuer(a, id, true);
        var current =
                policies.version(a.tenant(), id, defaultsId)
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Configuração fiscal não encontrada"));
        if (current != version)
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Configuração alterada por outro usuário. Atualize a tela antes de editar"
                            + " novamente");
        var defaults = new FiscalDefaults(defaultsId, policies.nextVersion(a.tenant(), id), v);
        policies.update(a.tenant(), id, defaults);
        AuditContext.resourceId(defaults.id());
        return defaults;
    }

    public FiscalDefaults resolve(
            AuthModels.Account a, UUID id, LocalDate date, String variantName) {
        return policies.effective(a.tenant(), id, date, variantName)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.UNPROCESSABLE_ENTITY,
                                        "Sem padrão vigente na competência"));
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public FiscalDefaults effectiveDefaults(
            AuthModels.Account a, UUID id, LocalDate competence, String variantName) {
        issuerService.issuer(a, id, false);
        return resolve(a, id, competence, variantName);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public FiscalDefaults effectiveDefaults(AuthModels.Account a, UUID id, LocalDate competence) {
        return effectiveDefaults(a, id, competence, "Padrão");
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public List<FiscalDefaults> services(AuthModels.Account a, UUID id, LocalDate competence) {
        issuerService.issuer(a, id, false);
        return policies.variants(a.tenant(), id, competence).stream()
                .map(name -> resolve(a, id, competence, name))
                .toList();
    }
}

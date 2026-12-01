package br.com.fiscal.service;

import br.com.fiscal.domain.Permissions;
import br.com.fiscal.infrastructure.JsonCodec;
import br.com.fiscal.model.AuthModels.Account;
import br.com.fiscal.repository.MembershipRepository;
import br.com.fiscal.security.authentication.SecuritySettings;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class AccessAdministrationService {
    private final MembershipRepository repository;
    private final JsonCodec json;
    private final SecuritySettings settings;

    public AccessAdministrationService(
            MembershipRepository repository, JsonCodec json, SecuritySettings settings) {
        this.repository = repository;
        this.json = json;
        this.settings = settings;
    }

    @Transactional
    @PreAuthorize("@permissions.allowed(#actor,'user:manage')")
    public void grant(
            Account actor, UUID user, UUID company, String role, Set<String> permissions) {
        if (!Permissions.validRole(role) || !Permissions.ALL.containsAll(permissions))
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Papel ou permissão inválidos");
        if (!actor.permissions().containsAll(Permissions.effective(role, permissions)))
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Não é permitido conceder poderes superiores aos seus");
        if (role.equals("SUPER_ADMIN") && !actor.securityRole().equals("SUPER_ADMIN"))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (!repository.userBelongs(actor.tenant(), user))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (company != null
                && (!actor.mayAccess(company)
                        || !repository.companyExists(actor.tenant(), company)))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (company == null && !actor.allCompanies())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        repository.upsert(user, actor.tenant(), company, role, json.encode(permissions));
    }

    @Transactional
    @PreAuthorize("@permissions.allowed(#actor,'user:manage')")
    public void revoke(Account actor, UUID user, UUID company) {
        if (!repository.userBelongs(actor.tenant(), user))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (company == null && !actor.allCompanies())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (company != null && !actor.mayAccess(company))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        repository.revoke(user, actor.tenant(), company);
    }

    @Transactional
    @PreAuthorize("@permissions.allowed(#actor,'user:manage')")
    public void bind(Account actor, UUID user, String subject) {
        if (!repository.userBelongs(actor.tenant(), user))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        repository.bind(settings.issuer(), subject, user);
    }
}

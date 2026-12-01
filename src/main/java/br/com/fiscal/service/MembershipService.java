package br.com.fiscal.service;

import br.com.fiscal.domain.Permissions;
import br.com.fiscal.infrastructure.JsonCodec;
import br.com.fiscal.model.AuthModels.Account;
import br.com.fiscal.repository.MembershipRepository;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class MembershipService {
    private final MembershipRepository repository;
    private final JsonCodec json;
    private final Environment env;

    public MembershipService(MembershipRepository repository, JsonCodec json, Environment env) {
        this.repository = repository;
        this.json = json;
        this.env = env;
    }

    public Account resolve(Account original, UUID selected) {
        UUID user =
                repository
                        .userId(original.username())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (selected != null && !repository.companyExists(original.tenant(), selected))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var grants = repository.grants(user, original.tenant());
        if (grants.isEmpty()) {
            if (repository.hasMembershipHistory(user, original.tenant())
                    || !env.getProperty("APP_AUTH_MODE", "legacy").equals("legacy"))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem vínculo autorizado");
            return original;
        }
        var office = grants.stream().filter(MembershipRepository.Grant::allCompanies).findFirst();
        var companies = new TreeSet<UUID>();
        grants.stream()
                .map(MembershipRepository.Grant::company)
                .filter(Objects::nonNull)
                .forEach(companies::add);
        UUID active =
                selected != null
                        ? selected
                        : original.issuer() != null && companies.contains(original.issuer())
                                ? original.issuer()
                                : companies.stream().findFirst().orElse(null);
        var effective =
                office.orElseGet(
                        () ->
                                grants.stream()
                                        .filter(g -> Objects.equals(g.company(), active))
                                        .findFirst()
                                        .orElseThrow(
                                                () ->
                                                        new ResponseStatusException(
                                                                HttpStatus.FORBIDDEN,
                                                                "Empresa não autorizada")));
        if (!effective.allCompanies() && (!companies.contains(active)))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var explicit = List.of(json.decode(effective.permissions(), String[].class));
        return new Account(
                original.username(),
                original.password(),
                original.tenant(),
                effective.allCompanies() ? selected : active,
                original.role(),
                original.name(),
                user,
                Permissions.effective(effective.role(), explicit),
                companies,
                effective.allCompanies(),
                effective.role());
    }
}

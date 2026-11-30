package br.com.fiscal.domain;

import br.com.fiscal.model.AuthModels;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class AccessPolicy {
    private AccessPolicy() {}

    public static void requireManager(AuthModels.Account account) {
        if (!"GESTOR".equals(account.role()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Exige perfil gestor/contador");
    }
}

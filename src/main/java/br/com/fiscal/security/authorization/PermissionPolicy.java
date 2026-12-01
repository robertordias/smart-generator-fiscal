package br.com.fiscal.security.authorization;

import br.com.fiscal.model.AuthModels.Account;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component("permissions")
public class PermissionPolicy {
    public boolean allowed(Account account, String permission) {
        if (account == null || !account.hasPermission(permission)) return false;
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        // Internal jobs/tests supply a trusted server-side Account; HTTP always requires
        // authentication.
        if (authentication != null && authentication.getPrincipal() instanceof Account current)
            return current.tenant().equals(account.tenant())
                    && current.username().equals(account.username());
        return authentication == null;
    }
}

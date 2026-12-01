package br.com.fiscal.security.tenant;

import br.com.fiscal.model.AuthModels.Account;

import org.springframework.security.core.context.SecurityContextHolder;

/** Explicit bounded scope, never inherited by worker threads. */
public final class TenantContext {
    private static final ThreadLocal<Account> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static Account current() {
        var account = CURRENT.get();
        if (account != null) return account;
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof Account a ? a : null;
    }

    public static Scope use(Account account) {
        var previous = CURRENT.get();
        if (account == null) CURRENT.remove();
        else CURRENT.set(account);
        return () -> {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        };
    }

    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }
}

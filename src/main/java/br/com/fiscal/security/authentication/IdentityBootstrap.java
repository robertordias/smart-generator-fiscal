package br.com.fiscal.security.authentication;

import br.com.fiscal.repository.MembershipRepository;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Explicit one-time binding by subject. Never auto-link identities based on an email claim. */
@Component
@ConditionalOnProperty(name = "APP_AUTH_MODE", havingValue = "oidc")
public class IdentityBootstrap {
    private final MembershipRepository identities;
    private final Environment env;
    private final SecuritySettings settings;

    public IdentityBootstrap(
            MembershipRepository identities, Environment env, SecuritySettings settings) {
        this.identities = identities;
        this.env = env;
        this.settings = settings;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void bind() {
        String subject = env.getProperty("OIDC_BOOTSTRAP_SUBJECT", "");
        if (subject.isBlank()) return;
        String email =
                env.getRequiredProperty("OIDC_BOOTSTRAP_EMAIL")
                        .strip()
                        .toLowerCase(java.util.Locale.ROOT);
        var existing = identities.emailForSubject(settings.issuer(), subject);
        if (existing.isPresent()) {
            if (!existing.get().equals(email))
                throw new IllegalStateException("Vínculo OIDC divergente; não será substituído");
            return;
        }
        var user =
                identities
                        .userId(email)
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "Usuário de bootstrap deve existir antes do vínculo"
                                                        + " OIDC"));
        identities.bind(settings.issuer(), subject, user);
    }
}

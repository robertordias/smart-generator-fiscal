package br.com.fiscal.service;

import br.com.fiscal.model.AuthModels;
import br.com.fiscal.repository.UserRepository;

import org.springframework.core.env.Environment;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class UserService {
    private final UserRepository users;
    private final BCryptPasswordEncoder encoder;
    private MembershipService memberships;

    @org.springframework.beans.factory.annotation.Autowired
    public UserService(
            UserRepository users, BCryptPasswordEncoder encoder, MembershipService memberships) {
        this(users, encoder);
        this.memberships = memberships;
    }

    public UserService(UserRepository users, BCryptPasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    public AuthModels.Account loadByEmail(String email) {
        var account =
                users.activeByEmail(email.strip().toLowerCase(Locale.ROOT))
                        .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas"));
        return memberships == null ? account : memberships.resolve(account, null);
    }

    /** First installation only: never reset an existing account from environment variables. */
    @org.springframework.transaction.annotation.Transactional
    public void initializeFirstUser(Environment env) {
        String email = env.getProperty("APP_ADMIN_EMAIL", "").strip().toLowerCase(Locale.ROOT);
        if (email.isEmpty() || users.count() != 0) return;
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || email.length() > 100)
            throw new IllegalArgumentException(
                    "APP_ADMIN_EMAIL deve ser um e-mail válido com até 100 caracteres");
        String password = env.getRequiredProperty("APP_ADMIN_PASSWORD");
        if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException(
                    "A senha inicial deve ter ao menos 8 caracteres e até 72 bytes");
        users.insertManager(
                UUID.randomUUID(),
                UUID.fromString(
                        env.getProperty("APP_TENANT_ID", "00000000-0000-0000-0000-000000000001")),
                email,
                env.getProperty("APP_ADMIN_NAME", "Contador"),
                encoder.encode(password));
    }
}

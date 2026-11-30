package br.com.fiscal.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AuthModels {
    private AuthModels() {}

    public record Credentials(
            @NotBlank @Email @Size(max = 100) String username,
            @NotBlank @Size(max = 1024) String password) {
        @Override
        public String toString() {
            return "Credentials[username=" + username + ", password=[PROTECTED]]";
        }
    }

    public record User(
            String username,
            String email,
            String name,
            java.util.UUID tenantId,
            java.util.UUID issuerId,
            String role,
            String mode) {}

    public record SessionResponse(User user, Instant expiresAt, String csrfToken) {
        @Override
        public String toString() {
            return "SessionResponse[user="
                    + user
                    + ", expiresAt="
                    + expiresAt
                    + ", csrfToken=[PROTECTED]]";
        }
    }

    public record Account(
            String username, String password, UUID tenant, UUID issuer, String role, String name)
            implements org.springframework.security.core.userdetails.UserDetails {
        public Account(String username, String password, UUID tenant, UUID issuer, String role) {
            this(username, password, tenant, issuer, role, username);
        }

        @Override
        public String toString() {
            return "Account[username=" + username + ", role=" + role + ", password=[PROTECTED]]";
        }

        public String getUsername() {
            return username;
        }

        public String getPassword() {
            return password;
        }

        public java.util.Collection<? extends org.springframework.security.core.GrantedAuthority>
                getAuthorities() {
            return java.util.List.of(
                    new org.springframework.security.core.authority.SimpleGrantedAuthority(
                            "ROLE_" + role));
        }
    }
}

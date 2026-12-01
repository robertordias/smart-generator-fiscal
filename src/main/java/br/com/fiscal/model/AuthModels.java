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
            String mode,
            String securityRole,
            java.util.Set<String> permissions,
            java.util.Set<UUID> companyIds,
            boolean allCompanies) {}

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
            String username,
            String password,
            UUID tenant,
            UUID issuer,
            String role,
            String name,
            UUID userId,
            java.util.Set<String> permissions,
            java.util.Set<UUID> companies,
            boolean allCompanies,
            String securityRole)
            implements org.springframework.security.core.userdetails.UserDetails {
        public Account {
            permissions = java.util.Set.copyOf(permissions);
            companies = java.util.Set.copyOf(companies);
        }

        public Account(
                String username,
                String password,
                UUID tenant,
                UUID issuer,
                String role,
                String name) {
            this(
                    username,
                    password,
                    tenant,
                    issuer,
                    role,
                    name,
                    null,
                    br.com.fiscal.domain.Permissions.legacy(role),
                    issuer == null ? java.util.Set.of() : java.util.Set.of(issuer),
                    role.equals("GESTOR"),
                    role.equals("GESTOR") ? "ADMIN" : "OPERATOR");
        }

        public boolean mayAccess(UUID company) {
            return allCompanies || companies.contains(company);
        }

        public boolean hasPermission(String permission) {
            return permissions.contains(permission);
        }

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
            var result =
                    new java.util.ArrayList<org.springframework.security.core.GrantedAuthority>();
            result.add(
                    new org.springframework.security.core.authority.SimpleGrantedAuthority(
                            "ROLE_" + securityRole));
            for (String permission : permissions)
                result.add(
                        new org.springframework.security.core.authority.SimpleGrantedAuthority(
                                permission));
            return java.util.List.copyOf(result);
        }
    }
}

package br.com.fiscal.domain;

import java.util.*;

/** Explicit allowlists, including SUPER_ADMIN: no wildcard or cross-tenant bypass. */
public final class Permissions {
    public static final Set<String> ALL =
            Set.of(
                    "fiscal:read",
                    "fiscal:create",
                    "fiscal:issue",
                    "fiscal:cancel",
                    "fiscal:download",
                    "certificate:manage",
                    "company:manage",
                    "user:manage",
                    "audit:read");
    private static final Map<String, Set<String>> ROLES =
            Map.of(
                    "SUPER_ADMIN",
                    ALL,
                    "ADMIN",
                    ALL,
                    "ACCOUNTANT",
                    Set.of(
                            "fiscal:read",
                            "fiscal:create",
                            "fiscal:issue",
                            "fiscal:cancel",
                            "fiscal:download",
                            "certificate:manage",
                            "company:manage",
                            "audit:read"),
                    "OPERATOR",
                    Set.of("fiscal:read", "fiscal:create", "fiscal:issue", "fiscal:download"),
                    "VIEWER",
                    Set.of("fiscal:read", "fiscal:download"));

    private Permissions() {}

    public static Set<String> forRole(String role) {
        return ROLES.getOrDefault(role, Set.of());
    }

    public static boolean validRole(String role) {
        return ROLES.containsKey(role);
    }

    public static Set<String> effective(String role, Collection<String> explicit) {
        var result = new HashSet<>(forRole(role));
        for (String permission : explicit) if (ALL.contains(permission)) result.add(permission);
        return Set.copyOf(result);
    }

    public static Set<String> legacy(String role) {
        return role.equals("GESTOR")
                ? ALL
                : role.equals("CLIENTE") ? effective("OPERATOR", List.of("audit:read")) : Set.of();
    }
}

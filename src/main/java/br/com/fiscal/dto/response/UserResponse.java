package br.com.fiscal.dto.response;

public record UserResponse(
        String username,
        String email,
        String name,
        java.util.UUID tenantId,
        java.util.UUID issuerId,
        String role,
        String mode,
        String securityRole,
        java.util.Set<String> permissions,
        java.util.Set<java.util.UUID> companyIds,
        boolean allCompanies) {}

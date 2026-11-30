package br.com.fiscal.dto.response;

import java.util.UUID;

public record CurrentUserResponse(String username, UUID tenantId, String role, String mode) {}

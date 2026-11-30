package br.com.fiscal.dto.response;

import java.util.UUID;

public record ClientUserResponse(UUID id, String email, String name, boolean active) {}

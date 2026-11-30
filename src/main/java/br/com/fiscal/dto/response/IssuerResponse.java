package br.com.fiscal.dto.response;

import java.util.UUID;

public record IssuerResponse(UUID id, String cnpj, String name, String municipality) {}

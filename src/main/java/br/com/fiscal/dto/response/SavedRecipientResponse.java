package br.com.fiscal.dto.response;

import java.util.UUID;

public record SavedRecipientResponse(UUID id, RecipientResponse values) {}

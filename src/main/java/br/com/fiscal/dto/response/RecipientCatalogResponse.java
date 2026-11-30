package br.com.fiscal.dto.response;

import java.util.List;
import java.util.UUID;

public record RecipientCatalogResponse(UUID id, RecipientResponse values, List<UUID> issuerIds) {}

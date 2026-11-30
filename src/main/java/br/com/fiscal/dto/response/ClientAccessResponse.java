package br.com.fiscal.dto.response;

import java.util.List;

public record ClientAccessResponse(
        int version, boolean enabled, List<ClientServiceModelResponse> models) {}

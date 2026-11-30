package br.com.fiscal.dto.response;

import java.util.List;

public record ClientSetupResponse(
        IssuerResponse issuer,
        boolean enabled,
        int version,
        String environment,
        List<AvailableServiceModelResponse> models) {}

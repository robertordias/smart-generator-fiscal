package br.com.fiscal.dto.response;

import java.util.List;
import java.util.Map;

public record IssuerImportRowResponse(
        int line,
        String name,
        String cnpj,
        String municipality,
        IssuerRegistrationResponse registration,
        String status,
        List<String> messages,
        Map<String, String> fieldErrors,
        String rawLine) {}

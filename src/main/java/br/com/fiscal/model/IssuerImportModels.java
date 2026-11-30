package br.com.fiscal.model;

import java.nio.charset.*;
import java.util.*;

public final class IssuerImportModels {
    private IssuerImportModels() {}

    public record Registration(
            String tradeName,
            String stateRegistration,
            String municipalRegistration,
            String cnae,
            String taxationReference,
            String street,
            String number,
            String complement,
            String zip,
            String neighborhood,
            String city,
            String uf,
            String phone,
            String email) {}

    public record Row(
            int line,
            String name,
            String cnpj,
            String municipality,
            Registration registration,
            String status,
            List<String> messages,
            Map<String, String> fieldErrors,
            String rawLine) {}

    public record Result(
            int total, int ready, int imported, int skipped, int invalid, List<Row> rows) {}

    public record Municipality(String id, String name, String uf) {}
}

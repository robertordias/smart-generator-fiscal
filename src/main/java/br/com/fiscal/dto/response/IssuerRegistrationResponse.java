package br.com.fiscal.dto.response;

public record IssuerRegistrationResponse(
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

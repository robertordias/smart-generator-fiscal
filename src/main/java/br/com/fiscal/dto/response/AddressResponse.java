package br.com.fiscal.dto.response;

public record AddressResponse(
        String municipality, String zip, String street, String number, String neighborhood) {}

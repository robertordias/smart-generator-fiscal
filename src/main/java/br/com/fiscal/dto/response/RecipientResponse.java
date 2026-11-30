package br.com.fiscal.dto.response;

public record RecipientResponse(String taxId, String name, String email, AddressResponse address) {}

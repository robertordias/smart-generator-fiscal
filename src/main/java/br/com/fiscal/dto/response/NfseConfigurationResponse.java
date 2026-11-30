package br.com.fiscal.dto.response;

public record NfseConfigurationResponse(
        String environment,
        boolean productionEnabled,
        boolean vaultConfigured,
        boolean trustConfigured,
        String layoutVersion,
        boolean officialAuthorizationTested) {}

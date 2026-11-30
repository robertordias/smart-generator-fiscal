package br.com.fiscal.dto.response;

public record NfseProfileResponse(
        String simplesOption,
        String simplesAssessment,
        String specialRegime,
        String municipalRegistration,
        String series,
        long lastDpsNumber) {}

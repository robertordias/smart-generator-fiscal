package br.com.fiscal.dto.response;

import java.util.List;

public record NfsePageResponse(List<NfseResponse> items, long total, int page, int size) {}

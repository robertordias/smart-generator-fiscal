package br.com.fiscal.dto.response;

import java.util.List;

public record DraftPageResponse(List<DraftResponse> items, long total, int page, int size) {}

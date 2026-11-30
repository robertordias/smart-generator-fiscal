package br.com.fiscal.dto.response;

import java.math.BigDecimal;

public record DraftDashboardResponse(
        long companies,
        long drafts,
        BigDecimal draftAmount,
        long monthDrafts,
        BigDecimal monthAmount) {}

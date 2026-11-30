package br.com.fiscal.dto.response;

import java.math.BigDecimal;

public record OfficeDashboardResponse(
        BigDecimal dayRevenue,
        long dayNotes,
        BigDecimal monthRevenue,
        long monthNotes,
        long cancelled,
        long pending,
        long rejected,
        long expiringCertificates,
        long expiredCertificates) {}

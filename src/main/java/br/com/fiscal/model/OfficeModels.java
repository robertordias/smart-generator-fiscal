package br.com.fiscal.model;

import org.springframework.http.*;

import java.io.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.zip.*;

public final class OfficeModels {
    private OfficeModels() {}

    public record Overview(
            BigDecimal dayRevenue,
            long dayNotes,
            BigDecimal monthRevenue,
            long monthNotes,
            long cancelled,
            long pending,
            long rejected,
            long expiringCertificates,
            long expiredCertificates) {}

    public record ExportSummary(
            long documents, long cancelled, BigDecimal documentAmount, int limit) {}
}

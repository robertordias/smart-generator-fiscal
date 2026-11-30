package br.com.fiscal.repository;

import static br.com.fiscal.model.OfficeModels.*;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Repository
public class OfficeRepository {
    private final JdbcOperations db;
    private static final int MAX_DOCUMENTS = 500;
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String ACTIVE = "('AUTHORIZED','CANCELLING','CANCEL_UNKNOWN')";

    public OfficeRepository(JdbcOperations db) {
        this.db = db;
    }

    private record Filter(String where, List<Object> args) {}

    private Filter scopeFilter(UUID tenant, UUID issuer, String env) {
        var args = new ArrayList<Object>(List.of(tenant, env));
        String where = " WHERE n.tenant_id=? AND n.environment=?";
        if (issuer != null) {
            where += " AND n.issuer_id=?";
            args.add(issuer);
        }
        return new Filter(where, args);
    }

    private Filter accounting(
            UUID tenant, UUID issuerId, String env, LocalDate from, LocalDate to) {
        var base = scopeFilter(tenant, issuerId, env);
        var args = new ArrayList<>(base.args());
        args.add(from);
        args.add(to);
        return new Filter(
                base.where()
                        + " AND n.official_xml IS NOT NULL AND n.status IN"
                        + " ('AUTHORIZED','CANCELLED','CANCELLING','CANCEL_UNKNOWN') AND"
                        + " d.competence>=? AND d.competence<=?",
                args);
    }

    public Overview dashboard(
            UUID tenant, UUID issuerId, LocalDate referenceDate, String environment) {
        var filter = scopeFilter(tenant, issuerId, environment);
        var dayStart = referenceDate.atStartOfDay(ZONE).toOffsetDateTime();
        var dayEnd = referenceDate.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime();
        var monthStart = referenceDate.withDayOfMonth(1).atStartOfDay(ZONE).toOffsetDateTime();
        var monthEnd =
                referenceDate.withDayOfMonth(1).plusMonths(1).atStartOfDay(ZONE).toOffsetDateTime();
        String source = " FROM nfse_document n JOIN draft d ON d.id=n.draft_id";
        var day = new ArrayList<>(filter.args());
        day.add(dayStart);
        day.add(dayEnd);
        var month = new ArrayList<>(filter.args());
        month.add(monthStart);
        month.add(monthEnd);
        String dayWhere =
                filter.where()
                        + " AND n.status IN "
                        + ACTIVE
                        + " AND n.authorized_at>=? AND n.authorized_at<?";
        String monthWhere =
                filter.where()
                        + " AND n.status IN "
                        + ACTIVE
                        + " AND n.authorized_at>=? AND n.authorized_at<?";
        BigDecimal dayRevenue =
                db.queryForObject(
                        "SELECT COALESCE(SUM(d.amount),0)" + source + dayWhere,
                        BigDecimal.class,
                        day.toArray());
        long dayNotes =
                db.queryForObject("SELECT COUNT(*)" + source + dayWhere, Long.class, day.toArray());
        BigDecimal monthRevenue =
                db.queryForObject(
                        "SELECT COALESCE(SUM(d.amount),0)" + source + monthWhere,
                        BigDecimal.class,
                        month.toArray());
        long monthNotes =
                db.queryForObject(
                        "SELECT COUNT(*)" + source + monthWhere, Long.class, month.toArray());
        long cancelled =
                db.queryForObject(
                        "SELECT COUNT(*)"
                                + source
                                + filter.where()
                                + " AND n.status='CANCELLED' AND n.authorized_at>=? AND"
                                + " n.authorized_at<?",
                        Long.class,
                        month.toArray());
        long pending =
                db.queryForObject(
                        "SELECT COUNT(*)"
                                + source
                                + filter.where()
                                + " AND n.status IN"
                                + " ('PREPARED','SENDING','UNKNOWN','CANCELLING','CANCEL_UNKNOWN')",
                        Long.class,
                        filter.args().toArray());
        long rejected =
                db.queryForObject(
                        "SELECT COUNT(*)" + source + filter.where() + " AND n.status='REJECTED'",
                        Long.class,
                        filter.args().toArray());
        UUID issuer = issuerId;
        var certArgs = new ArrayList<Object>();
        certArgs.add(tenant);
        String cert = " FROM fiscal_certificate c WHERE c.tenant_id=? AND c.status='ACTIVE'";
        if (issuer != null) {
            cert +=
                    " AND EXISTS(SELECT 1 FROM fiscal_proxy p WHERE p.tenant_id=c.tenant_id AND"
                            + " p.certificate_id=c.id AND p.issuer_id=?)";
            certArgs.add(issuer);
        }
        var expiring = new ArrayList<>(certArgs);
        expiring.add(dayStart);
        expiring.add(dayStart.plusDays(31));
        long soon =
                db.queryForObject(
                        "SELECT COUNT(*)" + cert + " AND c.expires_at>=? AND c.expires_at<?",
                        Long.class,
                        expiring.toArray());
        certArgs.add(dayStart);
        long expired =
                db.queryForObject(
                        "SELECT COUNT(*)" + cert + " AND c.expires_at<?",
                        Long.class,
                        certArgs.toArray());
        return new Overview(
                dayRevenue,
                dayNotes,
                monthRevenue,
                monthNotes,
                cancelled,
                pending,
                rejected,
                soon,
                expired);
    }

    public ExportSummary summary(
            UUID tenant, UUID issuerId, String environment, LocalDate from, LocalDate to) {
        var f = accounting(tenant, issuerId, environment, from, to);
        String source = " FROM nfse_document n JOIN draft d ON d.id=n.draft_id";
        long count =
                db.queryForObject(
                        "SELECT COUNT(*)" + source + f.where(), Long.class, f.args().toArray());
        long cancelled =
                db.queryForObject(
                        "SELECT COUNT(*)" + source + f.where() + " AND n.status='CANCELLED'",
                        Long.class,
                        f.args().toArray());
        BigDecimal total =
                db.queryForObject(
                        "SELECT COALESCE(SUM(d.amount),0)" + source + f.where(),
                        BigDecimal.class,
                        f.args().toArray());
        return new ExportSummary(count, cancelled, total, MAX_DOCUMENTS);
    }

    public record XmlDocument(
            UUID id,
            String officialXml,
            String cancelEvent,
            String officialNumber,
            String environment,
            String status,
            LocalDate competence,
            BigDecimal amount,
            String cnpj) {}

    public void forEachXml(
            UUID tenant,
            UUID issuerId,
            String environment,
            LocalDate from,
            LocalDate to,
            java.util.function.Consumer<XmlDocument> consumer) {
        var filter = accounting(tenant, issuerId, environment, from, to);
        String query =
                "SELECT"
                    + " n.id,n.official_xml,n.cancel_event,n.official_number,n.environment,n.status,d.competence,d.amount,i.cnpj"
                    + " FROM nfse_document n JOIN draft d ON d.id=n.draft_id JOIN issuer i ON"
                    + " i.id=n.issuer_id AND i.tenant_id=n.tenant_id"
                        + filter.where()
                        + " ORDER BY i.cnpj,d.competence,n.id";
        db.query(
                connection -> {
                    var statement = connection.prepareStatement(query);
                    statement.setFetchSize(25);
                    for (int i = 0; i < filter.args().size(); i++)
                        statement.setObject(i + 1, filter.args().get(i));
                    return statement;
                },
                (org.springframework.jdbc.core.RowCallbackHandler)
                        row ->
                                consumer.accept(
                                        new XmlDocument(
                                                row.getObject("id", UUID.class),
                                                row.getString("official_xml"),
                                                row.getString("cancel_event"),
                                                row.getString("official_number"),
                                                row.getString("environment"),
                                                row.getString("status"),
                                                row.getObject("competence", LocalDate.class),
                                                row.getBigDecimal("amount"),
                                                row.getString("cnpj"))));
    }
}

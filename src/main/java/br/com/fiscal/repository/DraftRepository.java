package br.com.fiscal.repository;

import static br.com.fiscal.model.FiscalModels.*;

import br.com.fiscal.infrastructure.JsonCodec;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Repository
public class DraftRepository {
    public record Previous(UUID id, String requestHash) {}

    private final JdbcOperations db;
    private final JsonCodec json;

    public DraftRepository(JdbcOperations db, JsonCodec json) {
        this.db = db;
        this.json = json;
    }

    private Draft readDraft(java.sql.ResultSet r, int row) throws java.sql.SQLException {
        return new Draft(
                r.getObject("id", UUID.class),
                r.getObject("issuer_id", UUID.class),
                r.getObject("competence", LocalDate.class),
                r.getBigDecimal("amount"),
                r.getString("status"),
                json.decode(r.getString("snapshot"), Snapshot.class));
    }

    public DraftPage list(
            UUID tenant, UUID selected, LocalDate from, LocalDate to, int page, int size) {
        var params = new ArrayList<Object>();
        params.add(tenant);
        String where = " WHERE tenant_id=?";
        if (selected != null) {
            where += " AND issuer_id=?";
            params.add(selected);
        }
        if (from != null) {
            where += " AND competence>=?";
            params.add(from);
        }
        if (to != null) {
            where += " AND competence<=?";
            params.add(to);
        }
        long total =
                db.queryForObject(
                        "SELECT COUNT(*) FROM draft" + where, Long.class, params.toArray());
        params.add(size);
        params.add((long) page * size);
        var items =
                db.query(
                        "SELECT * FROM draft"
                                + where
                                + " ORDER BY created_at DESC,id DESC LIMIT ? OFFSET ?",
                        this::readDraft,
                        params.toArray());
        return new DraftPage(items, total, page, size);
    }

    public Dashboard dashboard(
            UUID tenant, UUID accountIssuer, UUID selected, LocalDate referenceDate) {
        Object[] params =
                selected == null ? new Object[] {tenant} : new Object[] {tenant, selected};
        String where = " WHERE tenant_id=?" + (selected == null ? "" : " AND issuer_id=?");
        long companies =
                db.queryForObject(
                        "SELECT COUNT(*) FROM issuer WHERE tenant_id=?"
                                + (accountIssuer == null ? "" : " AND id=?"),
                        Long.class,
                        accountIssuer == null
                                ? new Object[] {tenant}
                                : new Object[] {tenant, accountIssuer});
        long count = db.queryForObject("SELECT COUNT(*) FROM draft" + where, Long.class, params);
        var amount =
                db.queryForObject(
                        "SELECT COALESCE(SUM(amount),0) FROM draft" + where,
                        BigDecimal.class,
                        params);
        var monthParams = new ArrayList<>(Arrays.asList(params));
        monthParams.add(referenceDate.withDayOfMonth(1));
        monthParams.add(referenceDate.withDayOfMonth(1).plusMonths(1));
        String monthWhere = where + " AND competence>=? AND competence<?";
        long monthCount =
                db.queryForObject(
                        "SELECT COUNT(*) FROM draft" + monthWhere,
                        Long.class,
                        monthParams.toArray());
        var monthAmount =
                db.queryForObject(
                        "SELECT COALESCE(SUM(amount),0) FROM draft" + monthWhere,
                        BigDecimal.class,
                        monthParams.toArray());
        return new Dashboard(companies, count, amount, monthCount, monthAmount);
    }

    public Optional<Previous> previous(UUID tenant, String key) {
        return db
                .query(
                        "SELECT id,request_hash FROM draft WHERE tenant_id=? AND idempotency_key=?",
                        (r, n) ->
                                new Previous(
                                        r.getObject("id", UUID.class), r.getString("request_hash")),
                        tenant,
                        key)
                .stream()
                .findFirst();
    }

    public void insert(UUID tenant, Draft draft, String key, String requestHash) {
        db.update(
                "INSERT INTO"
                    + " draft(id,tenant_id,issuer_id,defaults_id,idempotency_key,request_hash,competence,amount,status,snapshot)"
                    + " VALUES(?,?,?,?,?,?,?,?,?,?)",
                draft.id(),
                tenant,
                draft.issuerId(),
                draft.snapshot().defaults().id(),
                key,
                requestHash,
                draft.competence(),
                draft.amount(),
                draft.status(),
                json.encode(draft.snapshot()));
    }

    public Optional<Draft> find(UUID tenant, UUID issuer, UUID id) {
        return db
                .query(
                        "SELECT * FROM draft WHERE tenant_id=? AND id=?"
                                + (issuer == null ? "" : " AND issuer_id=?"),
                        this::readDraft,
                        issuer == null
                                ? new Object[] {tenant, id}
                                : new Object[] {tenant, id, issuer})
                .stream()
                .findFirst();
    }
}

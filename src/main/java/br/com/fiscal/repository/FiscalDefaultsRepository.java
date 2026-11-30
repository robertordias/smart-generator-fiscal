package br.com.fiscal.repository;

import static br.com.fiscal.model.FiscalModels.*;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.*;

@Repository
public class FiscalDefaultsRepository {
    private final JdbcOperations db;

    public FiscalDefaultsRepository(JdbcOperations db) {
        this.db = db;
    }

    public int nextVersion(UUID tenant, UUID issuer) {
        return db.queryForObject(
                "SELECT COALESCE(MAX(version),0)+1 FROM fiscal_defaults WHERE tenant_id=? AND"
                        + " issuer_id=?",
                Integer.class,
                tenant,
                issuer);
    }

    public Optional<Integer> version(UUID tenant, UUID issuer, UUID id) {
        return db
                .queryForList(
                        "SELECT version FROM fiscal_defaults WHERE tenant_id=? AND issuer_id=? AND"
                                + " id=?",
                        Integer.class,
                        tenant,
                        issuer,
                        id)
                .stream()
                .findFirst();
    }

    public void insert(UUID tenant, UUID issuer, FiscalDefaults defaults) {
        var v = defaults.values();
        db.update(
                "INSERT INTO"
                    + " fiscal_defaults(id,tenant_id,issuer_id,version,effective_from,lc116,national_service,cnae,description,iss_rate,irrf_rate,pis_rate,cofins_rate,csll_rate,inss_rate,iss_withheld,variant_name,nbs)"
                    + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                defaults.id(),
                tenant,
                issuer,
                defaults.version(),
                v.effectiveFrom(),
                v.lc116(),
                v.nationalService(),
                v.cnae(),
                v.description(),
                v.issRate(),
                v.irrfRate(),
                v.pisRate(),
                v.cofinsRate(),
                v.csllRate(),
                v.inssRate(),
                v.issWithheld(),
                v.variantName(),
                v.nbs());
    }

    public void update(UUID tenant, UUID issuer, FiscalDefaults defaults) {
        var v = defaults.values();
        db.update(
                "UPDATE fiscal_defaults SET"
                    + " version=?,effective_from=?,lc116=?,national_service=?,cnae=?,description=?,iss_rate=?,irrf_rate=?,pis_rate=?,cofins_rate=?,csll_rate=?,inss_rate=?,iss_withheld=?,variant_name=?,nbs=?"
                    + " WHERE tenant_id=? AND issuer_id=? AND id=?",
                defaults.version(),
                v.effectiveFrom(),
                v.lc116(),
                v.nationalService(),
                v.cnae(),
                v.description(),
                v.issRate(),
                v.irrfRate(),
                v.pisRate(),
                v.cofinsRate(),
                v.csllRate(),
                v.inssRate(),
                v.issWithheld(),
                v.variantName(),
                v.nbs(),
                tenant,
                issuer,
                defaults.id());
    }

    public Optional<FiscalDefaults> effective(
            UUID tenant, UUID issuer, LocalDate date, String variant) {
        return db
                .query(
                        "SELECT * FROM fiscal_defaults WHERE tenant_id=? AND issuer_id=? AND"
                            + " effective_from<=? AND variant_name=? ORDER BY effective_from DESC"
                            + " FETCH FIRST 1 ROW ONLY",
                        (r, n) ->
                                new FiscalDefaults(
                                        r.getObject("id", UUID.class),
                                        r.getInt("version"),
                                        new DefaultsInput(
                                                r.getObject("effective_from", LocalDate.class),
                                                r.getString("lc116"),
                                                r.getString("national_service"),
                                                r.getString("cnae"),
                                                r.getString("description"),
                                                r.getBigDecimal("iss_rate"),
                                                r.getBigDecimal("irrf_rate"),
                                                r.getBigDecimal("pis_rate"),
                                                r.getBigDecimal("cofins_rate"),
                                                r.getBigDecimal("csll_rate"),
                                                r.getBigDecimal("inss_rate"),
                                                r.getBoolean("iss_withheld"),
                                                r.getString("variant_name"),
                                                r.getString("nbs"))),
                        tenant,
                        issuer,
                        date,
                        variant)
                .stream()
                .findFirst();
    }

    public List<String> variants(UUID tenant, UUID issuer, LocalDate competence) {
        return db.queryForList(
                "SELECT DISTINCT variant_name FROM fiscal_defaults WHERE tenant_id=? AND"
                        + " issuer_id=? AND effective_from<=? ORDER BY variant_name",
                String.class,
                tenant,
                issuer,
                competence);
    }

    public boolean exists(UUID tenant, UUID issuer, String variant) {
        return db.queryForObject(
                        "SELECT COUNT(*) FROM fiscal_defaults WHERE tenant_id=? AND issuer_id=? AND"
                                + " variant_name=?",
                        Integer.class,
                        tenant,
                        issuer,
                        variant)
                > 0;
    }
}

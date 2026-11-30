package br.com.fiscal.repository;

import static br.com.fiscal.model.FiscalModels.*;

import br.com.fiscal.model.IssuerImportModels;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class IssuerRepository {
    private final JdbcOperations db;

    public IssuerRepository(JdbcOperations db) {
        this.db = db;
    }

    public Optional<Issuer> find(UUID tenant, UUID id, boolean lock) {
        return db
                .query(
                        "SELECT * FROM issuer WHERE tenant_id=? AND id=?"
                                + (lock ? " FOR UPDATE" : ""),
                        (r, n) ->
                                new Issuer(
                                        r.getObject("id", UUID.class),
                                        r.getString("cnpj"),
                                        r.getString("name"),
                                        r.getString("municipality")),
                        tenant,
                        id)
                .stream()
                .findFirst();
    }

    public List<Issuer> list(UUID tenant, UUID issuer) {
        return db.query(
                "SELECT * FROM issuer WHERE tenant_id=?" + (issuer == null ? "" : " AND id=?"),
                (r, n) ->
                        new Issuer(
                                r.getObject("id", UUID.class),
                                r.getString("cnpj"),
                                r.getString("name"),
                                r.getString("municipality")),
                issuer == null ? new Object[] {tenant} : new Object[] {tenant, issuer});
    }

    public void insert(UUID tenant, Issuer issuer) {
        db.update(
                "INSERT INTO issuer(id,tenant_id,cnpj,name,municipality) VALUES(?,?,?,?,?)",
                issuer.id(),
                tenant,
                issuer.cnpj(),
                issuer.name(),
                issuer.municipality());
    }

    public IssuerImportModels.Registration registration(UUID tenant, UUID issuer) {
        return db
                .query(
                        "SELECT * FROM issuer_registration WHERE tenant_id=? AND issuer_id=?",
                        (r, n) ->
                                new IssuerImportModels.Registration(
                                        r.getString("trade_name"),
                                        r.getString("state_registration"),
                                        r.getString("municipal_registration"),
                                        r.getString("cnae"),
                                        r.getString("taxation_reference"),
                                        r.getString("street"),
                                        r.getString("address_number"),
                                        r.getString("complement"),
                                        r.getString("zip"),
                                        r.getString("neighborhood"),
                                        r.getString("city"),
                                        r.getString("uf"),
                                        r.getString("phone"),
                                        r.getString("email")),
                        tenant,
                        issuer)
                .stream()
                .findFirst()
                .orElse(
                        new IssuerImportModels.Registration(
                                "", "", "", "", "", "", "", "", "", "", "", "", "", ""));
    }
}

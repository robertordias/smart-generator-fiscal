package br.com.fiscal.repository;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.time.*;
import java.util.*;

@Repository
public class IssuerImportRepository {
    private final JdbcOperations db;

    public IssuerImportRepository(JdbcOperations db) {
        this.db = db;
    }

    public int insertIssuer(UUID id, UUID tenant, String cnpj, String name, String municipality) {
        return db.update(
                "INSERT INTO issuer(id,tenant_id,cnpj,name,municipality) VALUES(?,?,?,?,?)",
                id,
                tenant,
                cnpj,
                name,
                municipality);
    }

    public int insertRegistration(
            UUID tenant,
            UUID id,
            String tradeName,
            String stateRegistration,
            String municipalRegistration,
            String cnae,
            String taxationReference,
            String street,
            String number,
            String complement,
            String zip,
            String neighborhood,
            String city,
            String uf,
            String phone,
            String email) {
        return db.update(
                "INSERT INTO"
                    + " issuer_registration(tenant_id,issuer_id,trade_name,state_registration,municipal_registration,cnae,taxation_reference,street,address_number,complement,zip,neighborhood,city,uf,phone,email)"
                    + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                tenant,
                id,
                tradeName,
                stateRegistration,
                municipalRegistration,
                cnae,
                taxationReference,
                street,
                number,
                complement,
                zip,
                neighborhood,
                city,
                uf,
                phone,
                email);
    }

    public List<String> existingTaxIds(UUID tenant) {
        return db.queryForList("SELECT cnpj FROM issuer WHERE tenant_id=?", String.class, tenant);
    }
}

package br.com.fiscal.repository;

import static br.com.fiscal.model.FiscalModels.*;

import br.com.fiscal.infrastructure.JsonCodec;
import br.com.fiscal.model.NfseModels;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class RecipientRepository {
    private final JdbcOperations db;
    private final JsonCodec json;

    public RecipientRepository(JdbcOperations db, JsonCodec json) {
        this.db = db;
        this.json = json;
    }

    public List<SavedRecipient> list(UUID tenant, UUID issuer) {
        return db.query(
                "SELECT r.* FROM recipient r JOIN recipient_issuer l ON l.recipient_id=r.id AND"
                        + " l.tenant_id=r.tenant_id WHERE l.tenant_id=? AND l.issuer_id=? ORDER BY"
                        + " r.name,r.id",
                (r, n) -> {
                    var address = r.getString("address_json");
                    return new SavedRecipient(
                            r.getObject("id", UUID.class),
                            new NfseModels.Recipient(
                                    r.getString("tax_id"),
                                    r.getString("name"),
                                    r.getString("email"),
                                    address == null
                                            ? registeredAddress(tenant, r.getString("tax_id"))
                                            : json.decode(address, NfseModels.Address.class)));
                },
                tenant,
                issuer);
    }

    private NfseModels.Address registeredAddress(UUID tenant, String taxId) {
        return db
                .query(
                        "SELECT i.municipality,r.zip,r.street,r.address_number,r.neighborhood FROM"
                                + " issuer i JOIN issuer_registration r ON r.issuer_id=i.id AND"
                                + " r.tenant_id=i.tenant_id WHERE i.tenant_id=? AND i.cnpj=?",
                        (r, n) -> {
                            String zip =
                                    Objects.toString(r.getString("zip"), "")
                                            .replaceAll("[^0-9]", "");
                            String street = r.getString("street"),
                                    number = r.getString("address_number"),
                                    neighborhood = r.getString("neighborhood");
                            if (!zip.matches("[0-9]{8}")
                                    || street == null
                                    || street.isBlank()
                                    || number == null
                                    || number.isBlank()
                                    || neighborhood == null
                                    || neighborhood.isBlank()
                                    || street.length() > 255
                                    || number.length() > 60
                                    || neighborhood.length() > 60) return null;
                            return new NfseModels.Address(
                                    r.getString("municipality"), zip, street, number, neighborhood);
                        },
                        tenant,
                        taxId)
                .stream()
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    public boolean duplicate(UUID tenant, UUID issuer, String taxId, UUID except) {
        String sql =
                "SELECT COUNT(*) FROM recipient r JOIN recipient_issuer l ON l.recipient_id=r.id"
                        + " AND l.tenant_id=r.tenant_id WHERE l.tenant_id=? AND l.issuer_id=? AND"
                        + " r.tax_id=?";
        return db.queryForObject(
                        sql + (except == null ? "" : " AND r.id<>?"),
                        Integer.class,
                        except == null
                                ? new Object[] {tenant, issuer, taxId}
                                : new Object[] {tenant, issuer, taxId, except})
                > 0;
    }

    public Optional<String> lock(UUID tenant, UUID id) {
        return db
                .queryForList(
                        "SELECT tax_id FROM recipient WHERE tenant_id=? AND id=? FOR UPDATE",
                        String.class,
                        tenant,
                        id)
                .stream()
                .findFirst();
    }

    public List<UUID> linkedIssuers(UUID tenant, UUID id) {
        return db.queryForList(
                "SELECT issuer_id FROM recipient_issuer WHERE tenant_id=? AND recipient_id=? ORDER"
                        + " BY issuer_id",
                UUID.class,
                tenant,
                id);
    }

    public boolean linked(UUID tenant, UUID recipient, UUID issuer) {
        return db.queryForObject(
                        "SELECT COUNT(*) FROM recipient_issuer WHERE tenant_id=? AND recipient_id=?"
                                + " AND issuer_id=?",
                        Integer.class,
                        tenant,
                        recipient,
                        issuer)
                > 0;
    }

    public void link(UUID tenant, UUID recipient, UUID issuer) {
        db.update(
                "INSERT INTO recipient_issuer(tenant_id,recipient_id,issuer_id) VALUES(?,?,?)",
                tenant,
                recipient,
                issuer);
    }

    public void insert(UUID tenant, UUID issuer, SavedRecipient recipient) {
        var v = recipient.values();
        db.update(
                "INSERT INTO recipient(id,tenant_id,issuer_id,tax_id,name,email,address_json)"
                        + " VALUES(?,?,?,?,?,?,?)",
                recipient.id(),
                tenant,
                issuer,
                v.taxId(),
                v.name().strip(),
                v.email(),
                v.address() == null ? null : json.encode(v.address()));
    }

    public int update(UUID tenant, SavedRecipient recipient) {
        var v = recipient.values();
        return db.update(
                "UPDATE recipient SET"
                    + " tax_id=?,name=?,email=?,address_json=?,updated_at=CURRENT_TIMESTAMP WHERE"
                    + " tenant_id=? AND id=?",
                v.taxId(),
                v.name().strip(),
                v.email(),
                v.address() == null ? null : json.encode(v.address()),
                tenant,
                recipient.id());
    }
}

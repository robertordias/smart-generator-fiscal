package br.com.fiscal.repository;

import static br.com.fiscal.model.ClientEmissionModels.*;

import br.com.fiscal.infrastructure.JsonCodec;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.time.*;
import java.util.*;

@Repository
public class ClientEmissionRepository {
    private final JdbcOperations db;
    private final JsonCodec json;

    public ClientEmissionRepository(JdbcOperations db, JsonCodec json) {
        this.db = db;
        this.json = json;
    }

    public List<br.com.fiscal.model.ClientEmissionModels.Settings> settings(
            UUID tenant, UUID issuer) {
        return db.query(
                "SELECT settings_json FROM client_emission_settings WHERE tenant_id=? AND"
                        + " issuer_id=?",
                (r, n) -> {
                    return json.decode(r.getString(1), Settings.class);
                },
                tenant,
                issuer);
    }

    public int insertSettings(
            UUID tenant, UUID id, int version, boolean enabled, String settingsJson) {
        return db.update(
                "INSERT INTO"
                    + " client_emission_settings(tenant_id,issuer_id,version,enabled,settings_json)"
                    + " VALUES(?,?,?,?,?)",
                tenant,
                id,
                version,
                enabled,
                settingsJson);
    }

    public int updateSettings(
            int version, boolean enabled, String settingsJson, UUID tenant, UUID id) {
        return db.update(
                "UPDATE client_emission_settings SET"
                        + " version=?,enabled=?,settings_json=?,updated_at=CURRENT_TIMESTAMP WHERE"
                        + " tenant_id=? AND issuer_id=?",
                version,
                enabled,
                settingsJson,
                tenant,
                id);
    }

    public List<Map<String, Object>> previousDraft(UUID tenant, String key) {
        return db.queryForList(
                "SELECT draft_id,request_hash,created_by,issuer_id FROM client_emission_draft WHERE"
                        + " tenant_id=? AND request_key=?",
                tenant,
                key);
    }

    public int insertDraftMarker(
            UUID draftId,
            UUID tenant,
            UUID issuer,
            int version,
            String key,
            String hash,
            String actor) {
        return db.update(
                "INSERT INTO"
                    + " client_emission_draft(draft_id,tenant_id,issuer_id,settings_version,request_key,request_hash,created_by)"
                    + " VALUES(?,?,?,?,?,?,?)",
                draftId,
                tenant,
                issuer,
                version,
                key,
                hash,
                actor);
    }
}

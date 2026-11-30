package br.com.fiscal.repository;

import static br.com.fiscal.model.NfseModels.*;

import br.com.fiscal.model.AuditModels;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.*;
import java.util.*;

@Repository
public class NfseRepository {
    private final JdbcOperations db;

    public NfseRepository(JdbcOperations db) {
        this.db = db;
    }

    public List<String> profiles(UUID tenant, UUID issuerId) {
        return db.queryForList(
                "SELECT profile FROM nfse_profile WHERE tenant_id=? AND issuer_id=?",
                String.class,
                tenant,
                issuerId);
    }

    public List<Long> sequence(UUID tenant, UUID issuerId, String environment, String series) {
        return db.queryForList(
                "SELECT last_number FROM nfse_sequence WHERE tenant_id=? AND issuer_id=? AND"
                        + " environment=? AND series=?",
                Long.class,
                tenant,
                issuerId,
                environment,
                series);
    }

    public int updateSequence(
            long lastDpsNumber, UUID tenant, UUID issuerId, String environment, String series) {
        return db.update(
                "UPDATE nfse_sequence SET last_number=? WHERE tenant_id=? AND issuer_id=? AND"
                        + " environment=? AND series=?",
                lastDpsNumber,
                tenant,
                issuerId,
                environment,
                series);
    }

    public int insertSequence(
            UUID tenant, UUID issuerId, String environment, String series, long lastDpsNumber) {
        return db.update(
                "INSERT INTO nfse_sequence(tenant_id,issuer_id,environment,series,last_number)"
                        + " VALUES(?,?,?,?,?)",
                tenant,
                issuerId,
                environment,
                series,
                lastDpsNumber);
    }

    public int updateProfile(String profileJson, UUID tenant, UUID issuerId) {
        return db.update(
                "UPDATE nfse_profile SET profile=? WHERE tenant_id=? AND issuer_id=?",
                profileJson,
                tenant,
                issuerId);
    }

    public int insertProfile(UUID tenant, UUID issuerId, String profileJson) {
        return db.update(
                "INSERT INTO nfse_profile(tenant_id,issuer_id,profile) VALUES(?,?,?)",
                tenant,
                issuerId,
                profileJson);
    }

    public List<Proxy> proxies(UUID tenant, UUID issuerId) {
        return db.query(
                "SELECT * FROM fiscal_proxy WHERE tenant_id=? AND issuer_id=?",
                (r, n) ->
                        new Proxy(
                                issuerId,
                                r.getObject("certificate_id", UUID.class),
                                r.getString("reference"),
                                r.getObject("valid_from", LocalDate.class),
                                r.getObject("valid_to", LocalDate.class),
                                r.getBoolean("can_issue"),
                                r.getBoolean("can_query"),
                                r.getBoolean("can_cancel"),
                                r.getBoolean("active"),
                                r.getString("verification_status"),
                                r.getObject("verified_at", OffsetDateTime.class)),
                tenant,
                issuerId);
    }

    public int updateProxy(
            UUID certificateId,
            String reference,
            LocalDate validFrom,
            LocalDate validTo,
            boolean canIssue,
            boolean canQuery,
            boolean canCancel,
            boolean active,
            String actor,
            UUID tenant,
            UUID issuerId) {
        return db.update(
                "UPDATE fiscal_proxy SET"
                    + " certificate_id=?,reference=?,valid_from=?,valid_to=?,can_issue=?,can_query=?,can_cancel=?,active=?,declared_by=?,verification_status='DECLARED',verified_at=NULL"
                    + " WHERE tenant_id=? AND issuer_id=?",
                certificateId,
                reference,
                validFrom,
                validTo,
                canIssue,
                canQuery,
                canCancel,
                active,
                actor,
                tenant,
                issuerId);
    }

    public int insertProxy(
            UUID tenant,
            UUID issuerId,
            UUID certificateId,
            String reference,
            LocalDate validFrom,
            LocalDate validTo,
            boolean canIssue,
            boolean canQuery,
            boolean canCancel,
            boolean active,
            String actor) {
        return db.update(
                "INSERT INTO"
                    + " fiscal_proxy(tenant_id,issuer_id,certificate_id,reference,valid_from,valid_to,can_issue,can_query,can_cancel,active,declared_by,verification_status)"
                    + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                tenant,
                issuerId,
                certificateId,
                reference,
                validFrom,
                validTo,
                canIssue,
                canQuery,
                canCancel,
                active,
                actor,
                "DECLARED");
    }

    public Integer enabledClientSettings(UUID tenant, UUID issuerId) {
        return db.queryForObject(
                "SELECT COUNT(*) FROM client_emission_settings WHERE tenant_id=? AND issuer_id=?"
                        + " AND enabled=TRUE",
                Integer.class,
                tenant,
                issuerId);
    }

    public List<Map<String, Object>> clientDraftAuthorization(
            UUID tenant, UUID issuerId, UUID draftId) {
        return db.queryForList(
                "SELECT d.settings_version,s.version,s.enabled FROM client_emission_draft d LEFT"
                        + " JOIN client_emission_settings s ON s.tenant_id=d.tenant_id AND"
                        + " s.issuer_id=d.issuer_id WHERE d.tenant_id=? AND d.issuer_id=? AND"
                        + " d.draft_id=?",
                tenant,
                issuerId,
                draftId);
    }

    public List<Map<String, Object>> preparedDocument(UUID tenant, UUID draftId, String env) {
        return db.queryForList(
                "SELECT id,status FROM nfse_document WHERE tenant_id=? AND draft_id=? AND"
                        + " environment=?",
                tenant,
                draftId,
                env);
    }

    public int revisePreparedDocument(
            UUID certificateId, String dps, String snapshotJson, UUID tenant, UUID id) {
        return db.update(
                "UPDATE nfse_document SET"
                    + " certificate_id=?,signed_dps=?,request_snapshot=?,status='PREPARED',last_code=NULL,last_message=NULL,retry_allowed=FALSE,updated_at=CURRENT_TIMESTAMP"
                    + " WHERE tenant_id=? AND id=? AND status IN ('PREPARED','REJECTED')",
                certificateId,
                dps,
                snapshotJson,
                tenant,
                id);
    }

    public Long nextDpsNumber(UUID tenant, UUID issuerId, String env, String series) {
        return db.queryForObject(
                "SELECT last_number+1 FROM nfse_sequence WHERE tenant_id=? AND issuer_id=? AND"
                        + " environment=? AND series=?",
                Long.class,
                tenant,
                issuerId,
                env,
                series);
    }

    public int insertDocument(
            UUID id,
            UUID tenant,
            UUID issuerId,
            UUID draftId,
            UUID certificateId,
            String env,
            String dpsId,
            String series,
            long number,
            String signed,
            String snapshotJson,
            String actor) {
        return db.update(
                "INSERT INTO"
                    + " nfse_document(id,tenant_id,issuer_id,draft_id,certificate_id,environment,dps_id,series,dps_number,status,signed_dps,request_snapshot,created_by)"
                    + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id,
                tenant,
                issuerId,
                draftId,
                certificateId,
                env,
                dpsId,
                series,
                number,
                "PREPARED",
                signed,
                snapshotJson,
                actor);
    }

    public Map<String, Object> documentData(UUID tenant, UUID documentId) {
        return db.queryForMap(
                "SELECT * FROM nfse_document WHERE tenant_id=? AND id=?", tenant, documentId);
    }

    public List<Map<String, Object>> auditHistory(UUID tenant, UUID id) {
        return db.queryForList(
                "SELECT actor AS \"ACTOR\",operation AS \"OPERATION\",outcome AS"
                        + " \"OUTCOME\",response_code AS \"RESPONSE_CODE\",message AS"
                        + " \"MESSAGE\",occurred_at AS \"OCCURRED_AT\" FROM nfse_audit WHERE"
                        + " tenant_id=? AND document_id=? ORDER BY occurred_at,id",
                tenant,
                id);
    }

    public int insertAudit(
            UUID id,
            UUID tenant,
            UUID documentId,
            String actor,
            String role,
            UUID requestId,
            String operation,
            String outcome,
            String code,
            String message,
            String request,
            String responseJson) {
        return db.update(
                """
INSERT INTO nfse_audit(id,tenant_id,document_id,actor,actor_user_id,actor_role,request_id,
  operation,outcome,response_code,message,request_xml,response_payload,
  issuer_id,draft_id,environment,document_created_at,document_created_by,amount,competence,
  dps_id,series,dps_number,certificate_id,official_number)
SELECT ?,n.tenant_id,n.id,?,(SELECT u.id FROM app_user u WHERE u.tenant_id=n.tenant_id AND u.email=?),?,?,
  ?,?,?,?,?,?,n.issuer_id,n.draft_id,n.environment,n.created_at,n.created_by,d.amount,d.competence,
  n.dps_id,n.series,n.dps_number,n.certificate_id,n.official_number
FROM nfse_document n JOIN draft d ON d.id=n.draft_id AND d.tenant_id=n.tenant_id
WHERE n.tenant_id=? AND n.id=?
""",
                id,
                actor,
                actor,
                role,
                requestId,
                operation,
                outcome,
                code,
                message,
                request,
                responseJson,
                tenant,
                documentId);
    }

    public int updateProxyVerification(String state, UUID tenant, UUID issuerId) {
        return db.update(
                "UPDATE fiscal_proxy SET verification_status=?,verified_at=CURRENT_TIMESTAMP WHERE"
                        + " tenant_id=? AND issuer_id=?",
                state,
                tenant,
                issuerId);
    }

    public int markSending(UUID tenant, UUID id, String actor) {
        return db.update(
                """
UPDATE nfse_document SET status='SENDING',retry_allowed=FALSE,updated_at=CURRENT_TIMESTAMP,
  transmitted_by=CASE WHEN first_transmitted_at IS NULL THEN ? ELSE transmitted_by END,
  transmitted_user_id=CASE WHEN first_transmitted_at IS NULL THEN (SELECT u.id FROM app_user u WHERE u.tenant_id=? AND u.email=?) ELSE transmitted_user_id END,
  first_transmitted_at=COALESCE(first_transmitted_at,CURRENT_TIMESTAMP)
WHERE tenant_id=? AND id=? AND (status='PREPARED' OR (status='UNKNOWN' AND retry_allowed=TRUE))
""",
                actor,
                tenant,
                actor,
                tenant,
                id);
    }

    public int storeAuthorizedXml(
            String key, String official, String officialNumber, UUID tenant, UUID documentId) {
        return db.update(
                "UPDATE nfse_document SET"
                    + " access_key=?,official_xml=?,official_number=?,authorized_at=COALESCE(authorized_at,CURRENT_TIMESTAMP)"
                    + " WHERE tenant_id=? AND id=?",
                key,
                official,
                officialNumber,
                tenant,
                documentId);
    }

    public int markAuthorized(String code, UUID tenant, UUID documentId) {
        return db.update(
                "UPDATE nfse_document SET"
                    + " status='AUTHORIZED',last_code=?,last_message=?,retry_allowed=FALSE,updated_at=CURRENT_TIMESTAMP"
                    + " WHERE tenant_id=? AND id=? AND status IN"
                    + " ('PREPARED','SENDING','UNKNOWN','REJECTED','AUTHORIZED')",
                code,
                "NFS-e autorizada pelo Emissor Nacional",
                tenant,
                documentId);
    }

    public int storeAccessKey(String key, UUID tenant, UUID documentId) {
        return db.update(
                "UPDATE nfse_document SET access_key=? WHERE tenant_id=? AND id=?",
                key,
                tenant,
                documentId);
    }

    public int recordQueryFailure(
            String code, String message, UUID tenant, UUID documentId, String status) {
        return db.update(
                "UPDATE nfse_document SET"
                    + " last_code=?,last_message=?,retry_allowed=FALSE,updated_at=CURRENT_TIMESTAMP"
                    + " WHERE tenant_id=? AND id=? AND status=?",
                code,
                message,
                tenant,
                documentId,
                status);
    }

    public int allowSameDpsRetry(UUID tenant, UUID id) {
        return db.update(
                "UPDATE nfse_document SET"
                    + " status='UNKNOWN',last_code='DPS_NOT_FOUND',last_message=?,retry_allowed=TRUE,updated_at=CURRENT_TIMESTAMP"
                    + " WHERE tenant_id=? AND id=? AND status IN ('UNKNOWN','SENDING')",
                "DPS ainda não localizada. É permitido reenviar somente a mesma DPS assinada",
                tenant,
                id);
    }

    public int requestCancellation(String request, UUID tenant, UUID id) {
        return db.update(
                "UPDATE nfse_document SET"
                        + " status='CANCELLING',cancel_request=?,updated_at=CURRENT_TIMESTAMP WHERE"
                        + " tenant_id=? AND id=? AND status='AUTHORIZED'",
                request,
                tenant,
                id);
    }

    public int retryCancellation(UUID tenant, UUID id) {
        return db.update(
                "UPDATE nfse_document SET status='CANCELLING',retry_allowed=FALSE WHERE tenant_id=?"
                        + " AND id=? AND status='CANCEL_UNKNOWN' AND retry_allowed=TRUE",
                tenant,
                id);
    }

    public int storeCancelEvent(String event, UUID tenant, UUID documentId) {
        return db.update(
                "UPDATE nfse_document SET cancel_event=? WHERE tenant_id=? AND id=?",
                event,
                tenant,
                documentId);
    }

    private Note map(ResultSet r, int row) throws SQLException {
        String key = r.getString("access_key");
        String env = r.getString("environment");
        String consultation =
                key == null
                        ? null
                        : "https://www."
                                + (env.equals("PRODUCAO") ? "" : "producaorestrita.")
                                + "nfse.gov.br/ConsultaPublica/?tpc=1&chave="
                                + key;
        return new Note(
                r.getObject("id", UUID.class),
                r.getObject("issuer_id", UUID.class),
                r.getObject("draft_id", UUID.class),
                env,
                r.getString("dps_id"),
                r.getString("series"),
                r.getLong("dps_number"),
                r.getString("status"),
                key,
                r.getString("official_number"),
                r.getString("last_code"),
                r.getString("last_message"),
                r.getBoolean("retry_allowed"),
                r.getObject("created_at", OffsetDateTime.class),
                r.getBigDecimal("amount"),
                r.getObject("competence", LocalDate.class),
                consultation);
    }

    public Optional<Note> find(UUID tenant, UUID issuer, UUID id) {
        return db
                .query(
                        "SELECT n.*,d.amount,d.competence FROM nfse_document n JOIN draft d ON"
                                + " d.id=n.draft_id WHERE n.tenant_id=? AND n.id=?"
                                + (issuer == null ? "" : " AND n.issuer_id=?"),
                        this::map,
                        issuer == null
                                ? new Object[] {tenant, id}
                                : new Object[] {tenant, id, issuer})
                .stream()
                .findFirst();
    }

    public NotePage list(
            UUID tenant,
            UUID issuerId,
            int page,
            int size,
            String state,
            String environment,
            LocalDate from,
            LocalDate to,
            String search) {
        String where = " WHERE n.tenant_id=?" + (issuerId == null ? "" : " AND n.issuer_id=?");
        var args = new ArrayList<Object>();
        args.add(tenant);
        if (issuerId != null) args.add(issuerId);
        if (!state.isEmpty()) {
            where += " AND n.status=?";
            args.add(state);
        }
        if (!environment.isEmpty()) {
            where += " AND n.environment=?";
            args.add(environment);
        }
        if (from != null) {
            where += " AND d.competence>=?";
            args.add(from);
        }
        if (to != null) {
            where += " AND d.competence<=?";
            args.add(to);
        }
        if (!search.isBlank()) {
            where +=
                    " AND (LOWER(i.name) LIKE ? ESCAPE '!' OR i.cnpj LIKE ? ESCAPE '!' OR"
                        + " n.access_key LIKE ? ESCAPE '!' OR n.official_number LIKE ? ESCAPE '!'"
                        + " OR CAST(n.dps_number AS VARCHAR) LIKE ? ESCAPE '!')";
            String term =
                    "%"
                            + search.strip()
                                    .toLowerCase(Locale.ROOT)
                                    .replace("!", "!!")
                                    .replace("%", "!%")
                                    .replace("_", "!_")
                            + "%";
            String taxSearch = search.replaceAll("[./\\-\\s]", "");
            for (int i = 0; i < 5; i++)
                args.add(
                        i == 1 && taxSearch.matches("[0-9]{11,14}") ? "%" + taxSearch + "%" : term);
        }
        String source =
                " FROM nfse_document n JOIN draft d ON d.id=n.draft_id JOIN issuer i ON"
                        + " i.id=n.issuer_id AND i.tenant_id=n.tenant_id";
        long count =
                db.queryForObject("SELECT COUNT(*)" + source + where, Long.class, args.toArray());
        args.add(size);
        args.add((long) page * size);
        return new NotePage(
                db.query(
                        "SELECT n.*,d.amount,d.competence"
                                + source
                                + where
                                + " ORDER BY n.created_at DESC,n.id DESC LIMIT ? OFFSET ?",
                        this::map,
                        args.toArray()),
                count,
                page,
                size);
    }

    public void updateState(
            UUID tenant, UUID id, String state, String code, String message, boolean retry) {
        String guard =
                switch (state) {
                    case "UNKNOWN", "REJECTED" ->
                            " AND status IN ('PREPARED','SENDING','UNKNOWN','REJECTED')";
                    case "AUTHORIZED", "CANCEL_UNKNOWN" ->
                            " AND status IN ('AUTHORIZED','CANCELLING','CANCEL_UNKNOWN')";
                    default -> "";
                };
        db.update(
                "UPDATE nfse_document SET"
                    + " status=?,last_code=?,last_message=?,retry_allowed=?,updated_at=CURRENT_TIMESTAMP"
                    + " WHERE tenant_id=? AND id=?"
                        + guard,
                state,
                code,
                message,
                retry,
                tenant,
                id);
    }

    public AuditModels.Report auditReport(UUID tenant, UUID id) {
        var events =
                db.query(
                        "SELECT * FROM nfse_audit WHERE tenant_id=? AND document_id=? ORDER BY"
                                + " occurred_at,id",
                        (r, n) ->
                                new AuditModels.Event(
                                        r.getObject("id", UUID.class),
                                        r.getObject("occurred_at", OffsetDateTime.class),
                                        r.getString("actor"),
                                        r.getObject("actor_user_id", UUID.class),
                                        r.getString("actor_role"),
                                        r.getObject("request_id", UUID.class),
                                        r.getString("operation"),
                                        r.getString("outcome"),
                                        r.getString("response_code"),
                                        r.getString("message"),
                                        r.getObject("issuer_id", UUID.class),
                                        r.getString("environment"),
                                        r.getBigDecimal("amount"),
                                        r.getObject("competence", LocalDate.class),
                                        r.getString("official_number")),
                        tenant,
                        id);
        return db.query(
                        "SELECT n.*,d.amount,d.competence FROM nfse_document n JOIN draft d ON"
                            + " d.id=n.draft_id AND d.tenant_id=n.tenant_id WHERE n.tenant_id=? AND"
                            + " n.id=?",
                        (r, n) ->
                                new AuditModels.Report(
                                        id,
                                        r.getObject("issuer_id", UUID.class),
                                        r.getObject("draft_id", UUID.class),
                                        r.getString("environment"),
                                        r.getObject("created_at", OffsetDateTime.class),
                                        r.getString("created_by"),
                                        r.getObject("first_transmitted_at", OffsetDateTime.class),
                                        r.getString("transmitted_by"),
                                        r.getObject("transmitted_user_id", UUID.class),
                                        r.getObject("authorized_at", OffsetDateTime.class),
                                        r.getString("status"),
                                        r.getBigDecimal("amount"),
                                        r.getObject("competence", LocalDate.class),
                                        r.getString("series"),
                                        r.getLong("dps_number"),
                                        r.getString("official_number"),
                                        events),
                        tenant,
                        id)
                .getFirst();
    }
}

package br.com.fiscal.service;

import static br.com.fiscal.config.NfseSettings.bad;
import static br.com.fiscal.model.NfseModels.*;

import br.com.fiscal.config.NfseSettings;
import br.com.fiscal.domain.AccessPolicy;
import br.com.fiscal.domain.MunicipalRegistration;
import br.com.fiscal.infrastructure.AuditContext;
import br.com.fiscal.infrastructure.AuditLog;
import br.com.fiscal.integration.FiscalConnectionError;
import br.com.fiscal.integration.NationalGateway;
import br.com.fiscal.integration.NationalXml;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.model.CertificateModels;
import br.com.fiscal.repository.NfseRepository;

import com.fasterxml.jackson.databind.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Service
public class NfseService {
    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(NfseService.class);
    private final NfseRepository repository;
    private final IssuerService issuerService;
    private final DraftService draftService;
    private final CertificateService vault;
    private final NationalXml xml;
    private final NationalGateway gateway;
    private final NfseSettings settings;
    private final ObjectMapper json;
    private final TransactionTemplate tx;

    public NfseService(
            NfseRepository repository,
            IssuerService issuerService,
            DraftService draftService,
            CertificateService vault,
            NationalXml xml,
            NationalGateway gateway,
            NfseSettings settings,
            ObjectMapper json,
            org.springframework.transaction.PlatformTransactionManager manager) {
        this.repository = repository;
        this.issuerService = issuerService;
        this.draftService = draftService;
        this.vault = vault;
        this.xml = xml;
        this.gateway = gateway;
        this.settings = settings;
        this.json = json;
        this.tx = new TransactionTemplate(manager);
    }

    public String encode(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    public <T> T decode(String value, Class<T> type) {
        try {
            return json.readValue(value, type);
        } catch (Exception ex) {
            throw new IllegalStateException("Cadastro fiscal armazenado inválido", ex);
        }
    }

    private LocalDate today() {
        return settings.clock().instant().atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate();
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public Profile profile(AuthModels.Account a, UUID issuerId) {
        var issuer = issuerService.issuer(a, issuerId, false);
        var values = repository.profiles(a.tenant(), issuerId);
        if (values.isEmpty()) throw bad("Configure o enquadramento e a série DPS do emitente");
        var profile = decode(values.getFirst(), Profile.class);
        var numbers =
                repository.sequence(a.tenant(), issuerId, settings.environment(), profile.series());
        return new Profile(
                profile.simplesOption(),
                profile.simplesAssessment(),
                profile.specialRegime(),
                MunicipalRegistration.normalize(
                        issuer.municipality(), profile.municipalRegistration()),
                profile.series(),
                numbers.isEmpty() ? 0 : numbers.getFirst());
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'company:manage')")
    public Profile saveProfile(AuthModels.Account a, UUID issuerId, Profile profile) {
        AccessPolicy.requireManager(a);
        var issuer = issuerService.issuer(a, issuerId, false);
        if (Integer.parseInt(profile.series()) < 1 || Integer.parseInt(profile.series()) > 49999)
            throw bad("Use uma série DPS própria entre 1 e 49999");
        if (profile.simplesOption().equals("3")
                && (profile.simplesAssessment() == null
                        || !profile.simplesAssessment().matches("[123]")))
            throw bad("Informe o regime de apuração do Simples Nacional");
        String series = Integer.toString(Integer.parseInt(profile.series()));
        var normalized =
                new Profile(
                        profile.simplesOption(),
                        profile.simplesAssessment(),
                        profile.specialRegime(),
                        MunicipalRegistration.normalize(
                                issuer.municipality(), profile.municipalRegistration()),
                        series,
                        profile.lastDpsNumber());
        return tx.execute(
                status -> {
                    issuerService.issuer(a, issuerId, true);
                    var numbers =
                            repository.sequence(
                                    a.tenant(), issuerId, settings.environment(), series);
                    if (!numbers.isEmpty() && profile.lastDpsNumber() < numbers.getFirst())
                        throw bad("A numeração DPS não pode retroceder");
                    if (repository.updateSequence(
                                    profile.lastDpsNumber(),
                                    a.tenant(),
                                    issuerId,
                                    settings.environment(),
                                    series)
                            == 0)
                        repository.insertSequence(
                                a.tenant(),
                                issuerId,
                                settings.environment(),
                                series,
                                profile.lastDpsNumber());
                    if (repository.updateProfile(encode(normalized), a.tenant(), issuerId) == 0)
                        repository.insertProfile(a.tenant(), issuerId, encode(normalized));
                    return normalized;
                });
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'certificate:manage')")
    public Proxy proxy(AuthModels.Account a, UUID issuerId) {
        issuerService.issuer(a, issuerId, false);
        return repository.proxies(a.tenant(), issuerId).stream()
                .findFirst()
                .orElseThrow(
                        () -> bad("Cadastre a procuração do cliente e vincule o A1 do contador"));
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'certificate:manage')")
    public Proxy saveProxy(AuthModels.Account a, UUID issuerId, ProxyInput input) {
        AccessPolicy.requireManager(a);
        issuerService.issuer(a, issuerId, false);
        if (input.validFrom() != null
                && input.validTo() != null
                && input.validTo().isBefore(input.validFrom()))
            throw bad("A validade da procuração está invertida");
        try (var material = vault.load(a.tenant(), input.certificateId())) {
            /* Validates certificate ownership in the same tenant. */
        }
        return tx.execute(
                status -> {
                    issuerService.issuer(a, issuerId, true);
                    if (repository.updateProxy(
                                    input.certificateId(),
                                    input.reference(),
                                    input.validFrom(),
                                    input.validTo(),
                                    input.canIssue(),
                                    input.canQuery(),
                                    input.canCancel(),
                                    input.active(),
                                    a.username(),
                                    a.tenant(),
                                    issuerId)
                            == 0)
                        repository.insertProxy(
                                a.tenant(),
                                issuerId,
                                input.certificateId(),
                                input.reference(),
                                input.validFrom(),
                                input.validTo(),
                                input.canIssue(),
                                input.canQuery(),
                                input.canCancel(),
                                input.active(),
                                a.username());
                    return proxy(a, issuerId);
                });
    }

    private Proxy permitted(AuthModels.Account a, UUID issuerId, String operation) {
        if (!a.role().equals("GESTOR")) {
            if (!a.role().equals("CLIENTE")
                    || a.issuer() == null
                    || !a.issuer().equals(issuerId)
                    || operation.equals("CANCEL"))
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.FORBIDDEN,
                        "Operação reservada ao contador");
            issuerService.issuer(a, issuerId, false);
            if (operation.equals("ISSUE")
                    && repository.enabledClientSettings(a.tenant(), issuerId) == 0)
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.FORBIDDEN,
                        "Emissão pelo cliente não autorizada pelo contador");
        }
        var proxy = proxy(a, issuerId);
        if (!proxy.active()
                || (proxy.validFrom() != null && today().isBefore(proxy.validFrom()))
                || (proxy.validTo() != null && today().isAfter(proxy.validTo())))
            throw bad("Procuração inativa ou fora da validade declarada");
        boolean allowed =
                switch (operation) {
                    case "ISSUE" -> proxy.canIssue();
                    case "CANCEL" -> proxy.canCancel();
                    default -> proxy.canQuery();
                };
        if (!allowed) throw bad("A procuração declarada não contempla esta operação");
        return proxy;
    }

    public void requireClientDraft(AuthModels.Account a, UUID draftId, boolean issuing) {
        if (!a.role().equals("CLIENTE") || a.issuer() == null)
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN);
        draftService.getDraft(a, draftId);
        var rows = repository.clientDraftAuthorization(a.tenant(), a.issuer(), draftId);
        if (rows.isEmpty())
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND,
                    "Revisão da área do cliente não encontrada");
        var row = rows.getFirst();
        if (issuing
                && (!Boolean.TRUE.equals(row.get("ENABLED"))
                        || !row.get("SETTINGS_VERSION").equals(row.get("VERSION"))))
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT,
                    "A autorização ou os modelos foram alterados pelo contador. Crie uma nova"
                            + " revisão");
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:create')")
    public Note prepareClient(AuthModels.Account a, UUID draftId) {
        requireClientDraft(a, draftId, true);
        return prepareAuthorized(a, new Prepare(draftId, null, "", "", "", null, null, null, null));
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:create')")
    public Note prepare(AuthModels.Account a, Prepare input) {
        AccessPolicy.requireManager(a);
        return prepareAuthorized(a, input);
    }

    private Note prepareAuthorized(AuthModels.Account a, Prepare input) {
        var draft = draftService.getDraft(a, input.draftId());
        if (!a.hasPermission("company:manage")) {
            if (java.util.stream.Stream.of(
                            input.advancedDpsXml(),
                            input.federalTaxesXml(),
                            input.totalTaxesXml(),
                            input.ibsCbsXml())
                    .anyMatch(v -> v != null && !v.isBlank()))
                throw bad("XML fiscal avançado exige permissão de configuração");
            if (draft.snapshot().commercial() == null)
                throw bad("Revise o formulário comercial antes de preparar a nota");
        }
        var proxy = permitted(a, draft.issuerId(), "ISSUE");
        String env = settings.environment();
        settings.enabled(env);
        try (var material = vault.load(a.tenant(), proxy.certificateId())) {
            return tx.execute(
                    status -> {
                        var issuer = issuerService.issuer(a, draft.issuerId(), true);
                        if (a.role().equals("CLIENTE")) requireClientDraft(a, draft.id(), true);
                        var profile = profile(a, draft.issuerId());
                        var existing = repository.preparedDocument(a.tenant(), draft.id(), env);
                        if (!existing.isEmpty()) {
                            var id = (UUID) existing.getFirst().get("ID");
                            String state = (String) existing.getFirst().get("STATUS");
                            if (!Set.of("PREPARED", "REJECTED").contains(state))
                                throw bad(
                                        "Este rascunho já possui uma emissão. Consulte o resultado"
                                                + " antes de alterá-lo");
                            var old = get(a, id);
                            String dps =
                                    xml.sign(
                                            xml.build(
                                                    input,
                                                    profile,
                                                    draft,
                                                    issuer,
                                                    env,
                                                    old.dpsNumber()),
                                            "infDPS",
                                            material);
                            xml.validate(xml.parse(dps), "DPS_v1.01.xsd");
                            if (!old.series().equals(profile.series()))
                                throw bad(
                                        "A série deste rascunho já foi reservada. Preserve a série"
                                                + " ou crie outro rascunho");
                            if (repository.revisePreparedDocument(
                                            proxy.certificateId(),
                                            dps,
                                            encode(
                                                    Map.of(
                                                            "input", input, "issuer", issuer,
                                                            "draft", draft, "profile", profile,
                                                            "proxy", proxy)),
                                            a.tenant(),
                                            id)
                                    != 1)
                                throw bad(
                                        "A transmissão já foi iniciada. A DPS não pode mais ser"
                                                + " alterada");
                            audit(
                                    a,
                                    id,
                                    "PREPARE",
                                    "PREPARED",
                                    null,
                                    "DPS revisada e assinada",
                                    dps,
                                    null);
                            return get(a, id);
                        }
                        long number = profile.lastDpsNumber() + 1;
                        // Re-read under the emitent lock; a parallel preparation may already have
                        // reserved a number.
                        number =
                                repository.nextDpsNumber(
                                        a.tenant(), issuer.id(), env, profile.series());
                        if (number > 999999999999999L) throw bad("Numeração DPS esgotada");
                        String unsigned = xml.build(input, profile, draft, issuer, env, number),
                                signed = xml.sign(unsigned, "infDPS", material);
                        xml.validate(xml.parse(signed), "DPS_v1.01.xsd");
                        UUID id = UUID.randomUUID();
                        repository.updateSequence(
                                number, a.tenant(), issuer.id(), env, profile.series());
                        repository.insertDocument(
                                id,
                                a.tenant(),
                                issuer.id(),
                                draft.id(),
                                proxy.certificateId(),
                                env,
                                xml.dpsId(issuer, profile.series(), number),
                                profile.series(),
                                number,
                                signed,
                                encode(
                                        Map.of(
                                                "input", input, "issuer", issuer, "draft", draft,
                                                "profile", profile, "proxy", proxy)),
                                a.username());
                        audit(
                                a,
                                id,
                                "PREPARE",
                                "PREPARED",
                                null,
                                "DPS validada por XSD e assinada; ainda não enviada",
                                signed,
                                null);
                        return get(a, id);
                    });
        }
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public Note get(AuthModels.Account a, UUID id) {
        return repository
                .find(a.tenant(), a.issuer(), id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public NotePage list(AuthModels.Account a, UUID issuerId, int page, int size) {
        return list(a, issuerId, page, size, "", "", null, null, "");
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public NotePage list(
            AuthModels.Account a,
            UUID issuerId,
            int page,
            int size,
            String state,
            String environment,
            LocalDate from,
            LocalDate to,
            String search) {

        if (page < 0 || page > 100000 || size < 1 || size > 100) throw bad("Paginação inválida");
        if (!state.isEmpty()
                && !Set.of(
                                "PREPARED",
                                "SENDING",
                                "UNKNOWN",
                                "AUTHORIZED",
                                "REJECTED",
                                "CANCELLING",
                                "CANCEL_UNKNOWN",
                                "CANCELLED")
                        .contains(state)) throw bad("Situação inválida");
        if (!environment.isEmpty() && !Set.of("PRODUCAO", "HOMOLOGACAO").contains(environment))
            throw bad("Ambiente inválido");
        if (from != null && to != null && from.isAfter(to)) throw bad("Período invertido");
        if (search.length() > 100) throw bad("Busca limitada a 100 caracteres");
        if (issuerId != null) issuerService.issuer(a, issuerId, false);
        else issuerId = a.issuer();
        return repository.list(
                a.tenant(), issuerId, page, size, state, environment, from, to, search);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:download')")
    public Sharing sharing(AuthModels.Account a, UUID id) {
        var note = get(a, id);
        var data = row(a, note);
        if (data.get("OFFICIAL_XML") == null || note.consultationUrl() == null)
            throw bad("A nota ainda não possui autorização e XML oficial para compartilhar");
        try {
            var snapshot = json.readTree((String) data.get("REQUEST_SNAPSHOT"));
            var recipient = snapshot.path("input").path("recipient");
            if (recipient.isMissingNode() || recipient.isNull())
                recipient =
                        snapshot.path("draft")
                                .path("snapshot")
                                .path("commercial")
                                .path("recipient");
            return new Sharing(
                    recipient.path("name").asText(""),
                    recipient.path("email").asText(""),
                    note.consultationUrl());
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new IllegalStateException("Dados da emissão inválidos", ex);
        }
    }

    private Map<String, Object> row(AuthModels.Account a, Note note) {
        return repository.documentData(a.tenant(), note.id());
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:download')")
    public String artifact(AuthModels.Account a, UUID id, String kind) {
        var note = get(a, id);
        var row = row(a, note);
        String column =
                switch (kind) {
                    case "dps" -> "SIGNED_DPS";
                    case "event" -> "CANCEL_EVENT";
                    case "xml" -> "OFFICIAL_XML";
                    default -> throw bad("Tipo de arquivo inválido");
                };
        String value = (String) row.get(column);
        if (value == null) throw bad("Arquivo ainda não disponível");
        return value;
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'audit:read')")
    public List<Map<String, Object>> history(AuthModels.Account a, UUID id) {
        get(a, id);
        return repository.auditHistory(a.tenant(), id);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#account, 'audit:read')")
    @org.springframework.transaction.annotation.Transactional(
            readOnly = true,
            isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public br.com.fiscal.model.AuditModels.Report auditReport(AuthModels.Account account, UUID id) {
        get(account, id); // Enforce tenant and client-company boundaries before reading audit data.
        return repository.auditReport(account.tenant(), id);
    }

    private void confirm(AuthModels.Account a, Note note, String taxId) {
        if (!issuerService.issuer(a, note.issuerId(), false).cnpj().equals(taxId))
            throw bad("Confirme o CNPJ da empresa emitente");
        settings.enabled(note.environment());
    }

    private void audit(
            AuthModels.Account a,
            UUID id,
            String operation,
            String outcome,
            String code,
            String message,
            String request,
            JsonNode response) {
        AuditContext.resourceId(id);
        UUID requestId = AuditContext.requestId();
        if (repository.insertAudit(
                        UUID.randomUUID(),
                        a.tenant(),
                        id,
                        a.username(),
                        a.securityRole(),
                        requestId,
                        operation,
                        outcome,
                        clip(code, 60),
                        clip(message, 2000),
                        null,
                        null)
                != 1)
            throw new IllegalStateException("Não foi possível gravar a auditoria do documento");
        Runnable committed = () -> AuditLog.fiscal(requestId, a, id, operation, outcome);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            committed.run();
                        }
                    });
        } else committed.run();
    }

    private String clip(String s, int max) {
        return s == null ? null : s.substring(0, Math.min(max, s.length()));
    }

    private void update(
            AuthModels.Account a,
            UUID id,
            String state,
            String code,
            String message,
            boolean retry) {
        repository.updateState(a.tenant(), id, state, clip(code, 60), clip(message, 2000), retry);
    }

    private void verified(AuthModels.Account a, Note note, String state) {
        repository.updateProxyVerification(state, a.tenant(), note.issuerId());
    }

    private String code(NationalGateway.Reply reply) {
        JsonNode errors = reply.body().path("erros");
        if (errors.isArray() && !errors.isEmpty())
            return errors.get(0)
                    .path("Codigo")
                    .asText(errors.get(0).path("codigo").asText("HTTP_" + reply.status()));
        return "HTTP_" + reply.status();
    }

    private String message(NationalGateway.Reply reply) {
        JsonNode errors = reply.body().path("erros");
        if (errors.isArray() && !errors.isEmpty())
            return errors.get(0)
                    .path("Descricao")
                    .asText(errors.get(0).path("descricao").asText("Consulte o retorno fiscal"));
        return reply.body()
                .path("transportError")
                .asText("A API não confirmou a autorização. Consulte novamente antes de reenviar");
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:issue')")
    public Note transmit(AuthModels.Account a, UUID id, Confirm input) {
        var note = get(a, id);
        confirm(a, note, input.confirmIssuerTaxId());
        var proxy = permitted(a, note.issuerId(), "ISSUE");
        if (!proxy.canQuery())
            throw bad("Habilite o poder de consulta para reconciliar a emissão em caso de timeout");
        try (var material = vault.load(a.tenant(), proxy.certificateId())) {
            String signed =
                    tx.execute(
                            status -> {
                                issuerService.issuer(a, note.issuerId(), true);
                                if (a.role().equals("CLIENTE"))
                                    requireClientDraft(a, note.draftId(), true);
                                var data = row(a, note);
                                if (!proxy.certificateId().equals(data.get("CERTIFICATE_ID")))
                                    throw bad(
                                            "O A1 foi alterado. Revise e assine a DPS novamente"
                                                    + " antes da transmissão");
                                if (repository.markSending(a.tenant(), id, a.username()) != 1)
                                    throw bad(
                                            "Documento já transmitido ou em processamento. Consulte"
                                                    + " o resultado");
                                String payload = (String) data.get("SIGNED_DPS");
                                audit(
                                        a,
                                        id,
                                        "ISSUE",
                                        "SENDING",
                                        null,
                                        "Transmissão iniciada",
                                        payload,
                                        null);
                                return payload;
                            });
            try {
                var reply =
                        gateway.exchange(
                                note.environment(),
                                "POST",
                                "nfse",
                                encode(Map.of("dpsXmlGZipB64", NationalXml.gzip(signed))),
                                material);
                audit(
                        a,
                        id,
                        "ISSUE_REPLY",
                        "RECEIVED",
                        "HTTP_" + reply.status(),
                        "Resposta recebida; validação fiscal pendente",
                        null,
                        reply.body());
                applyIssue(a, note, reply, "ISSUE");
            } catch (Exception ex) {
                if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
                update(
                        a,
                        id,
                        "UNKNOWN",
                        "TRANSPORT_UNCERTAIN",
                        "Não foi possível confirmar o resultado da transmissão. Consulte a DPS"
                                + " antes de reenviar",
                        false);
                audit(
                        a,
                        id,
                        "ISSUE",
                        "UNKNOWN",
                        "TRANSPORT_UNCERTAIN",
                        "Falha de comunicação; a identidade da DPS foi preservada",
                        null,
                        null);
            }
            return get(a, id);
        }
    }

    private void applyIssue(
            AuthModels.Account a, Note note, NationalGateway.Reply reply, String operation) {
        boolean ok = reply.status() >= 200 && reply.status() < 300;
        String compressed = reply.body().path("nfseXmlGZipB64").asText("");
        if (ok && !compressed.isBlank()) {
            String official = NationalXml.unzip(compressed);
            var doc = xml.parse(official);
            xml.validate(doc, "NFSe_v1.01.xsd");
            var info = xml.element(doc.getDocumentElement(), "infNFSe");
            var dps = xml.element(info, "DPS/infDPS");
            String key = info.getAttribute("Id").replaceFirst("^NFS", "");
            var issuer = issuerService.issuer(a, note.issuerId(), false);
            if (!"NFSe".equals(doc.getDocumentElement().getLocalName())
                    || !key.matches("[0-9]{50}")
                    || !note.dpsId().equals(dps.getAttribute("Id"))
                    || !issuer.cnpj().equals(xml.text(dps, "prest/CNPJ"))
                    || !note.competence().toString().equals(xml.text(dps, "dCompet"))
                    || note.amount()
                                    .compareTo(
                                            new BigDecimal(
                                                    xml.text(dps, "valores/vServPrest/vServ")))
                            != 0
                    || !Integer.toString(settings.tpAmb(note.environment()))
                            .equals(xml.text(dps, "tpAmb")))
                throw bad("O retorno oficial não corresponde à DPS, ao ambiente ou ao emitente");
            if (!Set.of("100", "107").contains(xml.text(info, "cStat")))
                throw bad("Situação fiscal do retorno não suportada por esta emissão");
            tx.executeWithoutResult(
                    status -> {
                        repository.storeAuthorizedXml(
                                key, official, xml.text(info, "nNFSe"), a.tenant(), note.id());
                        repository.markAuthorized(xml.text(info, "cStat"), a.tenant(), note.id());
                        verified(a, note, "ACCEPTED_BY_FISCO");
                        audit(
                                a,
                                note.id(),
                                operation,
                                "AUTHORIZED",
                                xml.text(info, "cStat"),
                                "Retorno oficial validado e armazenado",
                                null,
                                reply.body());
                    });
            return;
        }
        String key = reply.body().path("chaveAcesso").asText("");
        if (key.matches("[0-9]{50}")) repository.storeAccessKey(key, a.tenant(), note.id());
        boolean rejection =
                Set.of(400, 401, 403, 422).contains(reply.status())
                        && reply.body().path("erros").isArray()
                        && !reply.body().path("erros").isEmpty();
        String state = rejection ? "REJECTED" : "UNKNOWN";
        update(a, note.id(), state, code(reply), message(reply), false);
        if (reply.status() == 403) verified(a, note, "REFUSED_BY_FISCO");
        audit(a, note.id(), operation, state, code(reply), message(reply), null, reply.body());
    }

    private void queryFailure(AuthModels.Account a, Note note, String code, String message) {
        repository.recordQueryFailure(
                clip(code, 60), clip(message, 2000), a.tenant(), note.id(), note.status());
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public Note reconcile(AuthModels.Account a, UUID id) {
        var note = get(a, id);
        settings.enabled(note.environment());
        var proxy = permitted(a, note.issuerId(), "QUERY");
        if (note.status().equals("CANCELLED")) return note;
        try (var material = vault.load(a.tenant(), proxy.certificateId())) {
            if (Set.of("CANCELLING", "CANCEL_UNKNOWN").contains(note.status()))
                return reconcileCancel(a, note, material);
            try {
                String key = note.accessKey();
                if (key == null) {
                    var response =
                            gateway.exchange(
                                    note.environment(),
                                    "GET",
                                    "dps/" + note.dpsId(),
                                    null,
                                    material);
                    if (response.status() == 404) {
                        repository.allowSameDpsRetry(a.tenant(), id);
                        audit(
                                a,
                                id,
                                "QUERY",
                                note.status(),
                                "DPS_NOT_FOUND",
                                "Consulta oficial não localizou a DPS",
                                null,
                                response.body());
                        return get(a, id);
                    }
                    if (response.status() < 200 || response.status() >= 300) {
                        String detail =
                                "Consulta recusada pelo serviço fiscal (HTTP "
                                        + response.status()
                                        + "). "
                                        + message(response);
                        queryFailure(a, note, code(response), detail);
                        audit(
                                a,
                                id,
                                "QUERY",
                                note.status(),
                                code(response),
                                detail,
                                null,
                                response.body());
                        return get(a, id);
                    }
                    key = response.body().path("chaveAcesso").asText("");
                    if (!key.matches("[0-9]{50}"))
                        throw bad("A consulta ainda não retornou chave de acesso válida");
                }
                var reply =
                        gateway.exchange(note.environment(), "GET", "nfse/" + key, null, material);
                if (reply.status() >= 200 && reply.status() < 300)
                    applyIssue(a, note, reply, "QUERY");
                else
                    audit(
                            a,
                            id,
                            "QUERY",
                            note.status(),
                            code(reply),
                            message(reply),
                            null,
                            reply.body());
            } catch (Exception ex) {
                if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
                var failure = FiscalConnectionError.describe(ex);
                log.warn(
                        "Consulta NFS-e não confirmada: {} ({})",
                        failure.code(),
                        ex.getClass().getSimpleName());
                String detail = failure.message() + ". A situação fiscal anterior foi preservada";
                queryFailure(a, note, failure.code(), detail);
                audit(a, id, "QUERY", note.status(), failure.code(), detail, null, null);
            }
            return get(a, id);
        }
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:cancel')")
    public Note cancel(AuthModels.Account a, UUID id, Cancel input) {
        var note = get(a, id);
        confirm(a, note, input.confirmIssuerTaxId());
        var proxy = permitted(a, note.issuerId(), "CANCEL");
        if (!proxy.canQuery())
            throw bad("É necessário poder de consulta para confirmar o cancelamento");
        if (!note.status().equals("AUTHORIZED"))
            throw bad("Somente uma nota autorizada pode solicitar cancelamento");
        try (var material = vault.load(a.tenant(), proxy.certificateId())) {
            String request =
                    xml.sign(
                            xml.cancellation(
                                    note.accessKey(),
                                    input.confirmIssuerTaxId(),
                                    note.environment(),
                                    input.reasonCode(),
                                    input.reason()),
                            "infPedReg",
                            material);
            xml.validate(xml.parse(request), "pedRegEvento_v1.01.xsd");
            tx.executeWithoutResult(
                    status -> {
                        if (repository.requestCancellation(request, a.tenant(), id) != 1)
                            throw bad("Cancelamento já solicitado");
                        audit(a, id, "CANCEL", "CANCELLING", null, input.reason(), request, null);
                    });
            try {
                var reply =
                        gateway.exchange(
                                note.environment(),
                                "POST",
                                "nfse/" + note.accessKey() + "/eventos",
                                encode(
                                        Map.of(
                                                "pedidoRegistroEventoXmlGZipB64",
                                                NationalXml.gzip(request))),
                                material);
                applyCancel(a, note, reply);
            } catch (Exception ex) {
                if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
                update(
                        a,
                        id,
                        "CANCEL_UNKNOWN",
                        "TRANSPORT_UNCERTAIN",
                        "Cancelamento sem resultado confirmado. Consulte os eventos; a emissão"
                                + " original foi preservada",
                        false);
                audit(
                        a,
                        id,
                        "CANCEL",
                        "CANCEL_UNKNOWN",
                        "TRANSPORT_UNCERTAIN",
                        "Aguardando confirmação oficial do evento",
                        null,
                        null);
            }
            return get(a, id);
        }
    }

    private Note reconcileCancel(
            AuthModels.Account a, Note note, CertificateModels.Material material) {
        try {
            var reply =
                    gateway.exchange(
                            note.environment(),
                            "GET",
                            "nfse/" + note.accessKey() + "/eventos/101101",
                            null,
                            material);
            if (reply.status() == 404) {
                update(
                        a,
                        note.id(),
                        "CANCEL_UNKNOWN",
                        "EVENT_NOT_FOUND",
                        "Evento ainda não localizado. É permitido reenviar apenas o mesmo pedido"
                                + " assinado",
                        true);
                audit(
                        a,
                        note.id(),
                        "QUERY_CANCEL",
                        "CANCEL_UNKNOWN",
                        "EVENT_NOT_FOUND",
                        "Consulta oficial não localizou o evento",
                        null,
                        reply.body());
            } else applyCancel(a, note, reply);
        } catch (Exception ex) {
            if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
            audit(
                    a,
                    note.id(),
                    "QUERY_CANCEL",
                    "CANCEL_UNKNOWN",
                    "QUERY_UNCONFIRMED",
                    "Não foi possível confirmar o evento de cancelamento",
                    null,
                    null);
        }
        return get(a, note.id());
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:cancel')")
    public Note retryCancel(AuthModels.Account a, UUID id, Confirm input) {
        var note = get(a, id);
        confirm(a, note, input.confirmIssuerTaxId());
        var proxy = permitted(a, note.issuerId(), "CANCEL");
        if (!proxy.canQuery()) throw bad("É necessário poder de consulta");
        try (var material = vault.load(a.tenant(), proxy.certificateId())) {
            String request = (String) row(a, note).get("CANCEL_REQUEST");
            tx.executeWithoutResult(
                    status -> {
                        if (request == null || repository.retryCancellation(a.tenant(), id) != 1)
                            throw bad("Consulte os eventos antes de reenviar um cancelamento");
                        audit(
                                a,
                                id,
                                "CANCEL_RETRY",
                                "CANCELLING",
                                null,
                                "Reenvio do mesmo pedido de cancelamento",
                                request,
                                null);
                    });
            try {
                applyCancel(
                        a,
                        note,
                        gateway.exchange(
                                note.environment(),
                                "POST",
                                "nfse/" + note.accessKey() + "/eventos",
                                encode(
                                        Map.of(
                                                "pedidoRegistroEventoXmlGZipB64",
                                                NationalXml.gzip(request))),
                                material));
            } catch (Exception ex) {
                if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
                update(
                        a,
                        id,
                        "CANCEL_UNKNOWN",
                        "TRANSPORT_UNCERTAIN",
                        "Reenvio do pedido sem resultado confirmado; consulte novamente",
                        false);
            }
            return get(a, id);
        }
    }

    private void applyCancel(AuthModels.Account a, Note note, NationalGateway.Reply reply) {
        for (JsonNode value : reply.body().findValues("eventoXmlGZipB64")) {
            String event = NationalXml.unzip(value.asText());
            var doc = xml.parse(event);
            xml.validate(doc, "evento_v1.01.xsd");
            var inf = xml.element(doc.getDocumentElement(), "infEvento/pedRegEvento/infPedReg");
            if (!note.accessKey().equals(xml.text(inf, "chNFSe"))
                    || !Integer.toString(settings.tpAmb(note.environment()))
                            .equals(xml.text(inf, "tpAmb"))
                    || xml.text(inf, "e101101/xDesc").isBlank()) continue;
            if (reply.status() < 200 || reply.status() >= 300) continue;
            tx.executeWithoutResult(
                    status -> {
                        repository.storeCancelEvent(event, a.tenant(), note.id());
                        update(
                                a,
                                note.id(),
                                "CANCELLED",
                                "101101",
                                "Cancelamento confirmado por evento oficial",
                                false);
                        audit(
                                a,
                                note.id(),
                                "CANCEL",
                                "CANCELLED",
                                "101101",
                                "Evento oficial validado e armazenado",
                                null,
                                reply.body());
                    });
            return;
        }
        boolean rejected =
                Set.of(400, 401, 403, 422).contains(reply.status())
                        && reply.body().path("erros").isArray()
                        && !reply.body().path("erros").isEmpty();
        update(
                a,
                note.id(),
                rejected ? "AUTHORIZED" : "CANCEL_UNKNOWN",
                code(reply),
                rejected
                        ? "Cancelamento rejeitado: " + message(reply)
                        : "Cancelamento ainda sem evento oficial confirmado",
                false);
        audit(
                a,
                note.id(),
                "CANCEL",
                rejected ? "CANCEL_REJECTED" : "CANCEL_UNKNOWN",
                code(reply),
                message(reply),
                null,
                reply.body());
    }
}

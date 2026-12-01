package br.com.fiscal.service;

import static br.com.fiscal.config.NfseSettings.bad;
import static br.com.fiscal.model.ClientEmissionModels.*;

import br.com.fiscal.config.NfseSettings;
import br.com.fiscal.domain.AccessPolicy;
import br.com.fiscal.domain.InvoiceForm;
import br.com.fiscal.infrastructure.AuditContext;
import br.com.fiscal.infrastructure.JsonCodec;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.model.FiscalModels;
import br.com.fiscal.model.NfseModels;
import br.com.fiscal.repository.ClientEmissionRepository;
import br.com.fiscal.repository.FiscalDefaultsRepository;
import br.com.fiscal.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.*;

@Service
public class ClientEmissionService {
    private final ClientEmissionRepository repository;
    private final UserRepository users;
    private final FiscalDefaultsRepository policies;
    private final IssuerService issuerService;
    private final RecipientService recipientService;
    private final FiscalDefaultsService fiscalDefaultsService;
    private final DraftService draftService;
    private final JsonCodec json;
    private final NfseSettings settings;
    private final NfseService nfse;
    private final BCryptPasswordEncoder encoder;

    public ClientEmissionService(
            ClientEmissionRepository repository,
            UserRepository users,
            FiscalDefaultsRepository policies,
            IssuerService issuerService,
            RecipientService recipientService,
            FiscalDefaultsService fiscalDefaultsService,
            DraftService draftService,
            JsonCodec json,
            NfseSettings settings,
            NfseService nfse,
            BCryptPasswordEncoder encoder) {
        this.repository = repository;
        this.users = users;
        this.policies = policies;
        this.issuerService = issuerService;
        this.recipientService = recipientService;
        this.fiscalDefaultsService = fiscalDefaultsService;
        this.draftService = draftService;
        this.json = json;
        this.settings = settings;
        this.nfse = nfse;
        this.encoder = encoder;
    }

    private String encode(Object value) {
        return json.encode(value);
    }

    private Settings read(AuthModels.Account a, UUID issuer) {
        return repository.settings(a.tenant(), issuer).stream()
                .findFirst()
                .orElse(new Settings(0, false, List.of()));
    }

    private UUID client(AuthModels.Account a) {
        if (!"CLIENTE".equals(a.role()) || a.issuer() == null)
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Acesso exclusivo da empresa cliente");
        issuerService.issuer(a, a.issuer(), false);
        return a.issuer();
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'user:manage')")
    public Settings configuration(AuthModels.Account a, UUID id) {
        AccessPolicy.requireManager(a);
        issuerService.issuer(a, id, false);
        return read(a, id);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'user:manage')")
    public AccessLink accessLink(AuthModels.Account a, UUID id) {
        AccessPolicy.requireManager(a);
        issuerService.issuer(a, id, false);
        return new AccessLink(settings.clientAccessUrl(id), true);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'user:manage')")
    @Transactional
    public Settings configure(AuthModels.Account a, UUID id, Settings input) {
        AccessPolicy.requireManager(a);
        issuerService.issuer(a, id, true);
        var previous = read(a, id);
        if (input.version() != previous.version())
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Configuração alterada. Atualize antes de salvar");
        if (input.enabled() && input.models().isEmpty())
            throw bad("Selecione ao menos um modelo de serviço para liberar a emissão");
        var names = new HashSet<String>();
        for (var model : input.models()) {
            if (!names.add(model.variantName())) throw bad("Não repita o mesmo modelo");
            if (!policies.exists(a.tenant(), id, model.variantName()))
                throw bad("Cadastre o padrão fiscal do modelo antes de liberá-lo");
            InvoiceForm.totalTaxes(model.approximation());
        }
        var saved =
                new Settings(previous.version() + 1, input.enabled(), List.copyOf(input.models()));
        if (previous.version() == 0)
            repository.insertSettings(
                    a.tenant(), id, saved.version(), saved.enabled(), encode(saved));
        else
            repository.updateSettings(
                    saved.version(), saved.enabled(), encode(saved), a.tenant(), id);
        return saved;
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'user:manage')")
    public List<ClientUser> users(AuthModels.Account a, UUID id) {
        AccessPolicy.requireManager(a);
        issuerService.issuer(a, id, false);
        return users.users(a.tenant(), id);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'user:manage')")
    @Transactional
    public ClientUser createUser(AuthModels.Account a, UUID id, NewUser input) {
        AccessPolicy.requireManager(a);
        issuerService.issuer(a, id, true);
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw bad("A senha deve ter até 72 bytes");
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        UUID userId = UUID.randomUUID();
        try {
            users.insertUser(
                    userId,
                    a.tenant(),
                    id,
                    email,
                    input.name().strip(),
                    encoder.encode(input.password()));
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "E-mail já cadastrado. Nenhum vínculo existente foi alterado");
        }
        AuditContext.resourceId(userId);
        return new ClientUser(userId, email, input.name().strip(), true);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public Setup setup(AuthModels.Account a, LocalDate competence) {
        UUID issuer = client(a);
        var config = read(a, issuer);
        var models = new ArrayList<AvailableModel>();
        if (config.enabled())
            for (var policy : fiscalDefaultsService.services(a, issuer, competence)) {
                var model =
                        config.models().stream()
                                .filter(m -> m.variantName().equals(policy.values().variantName()))
                                .findFirst();
                if (model.isPresent())
                    models.add(
                            new AvailableModel(
                                    policy.values().variantName(),
                                    policy.values().description(),
                                    policy.version(),
                                    policy.values().nationalService(),
                                    model.get().municipalServiceCode(),
                                    policy.values().nbs(),
                                    policy.values().issWithheld()));
            }
        return new Setup(
                issuerService.issuer(a, issuer, false),
                config.enabled(),
                config.version(),
                settings.environment(),
                models);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:create')")
    @Transactional
    public FiscalModels.Draft draft(AuthModels.Account a, String key, Input input) {
        UUID issuer = client(a);
        issuerService.issuer(a, issuer, true);
        if (!key.matches("[a-zA-Z0-9_-]{1,80}")) throw bad("Chave de revisão inválida");
        String hash;
        try {
            hash =
                    HexFormat.of()
                            .formatHex(
                                    MessageDigest.getInstance("SHA-256")
                                            .digest(
                                                    encode(input)
                                                            .getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        var previous = repository.previousDraft(a.tenant(), key);
        if (!previous.isEmpty()) {
            var row = previous.getFirst();
            if (!hash.equals(row.get("REQUEST_HASH"))
                    || !a.username().equals(row.get("CREATED_BY"))
                    || !issuer.equals(row.get("ISSUER_ID")))
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Chave de revisão já utilizada com outros dados");
            return draftService.getDraft(a, (UUID) row.get("DRAFT_ID"));
        }
        var config = read(a, issuer);
        if (!config.enabled())
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "A emissão pelo cliente ainda não foi autorizada pelo contador");
        if (input.settingsVersion() != config.version())
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Os modelos foram atualizados. Recarregue e revise os dados");
        var model =
                config.models().stream()
                        .filter(m -> m.variantName().equals(input.model()))
                        .findFirst()
                        .orElseThrow(() -> bad("Modelo não autorizado pelo contador"));
        var values =
                fiscalDefaultsService
                        .effectiveDefaults(a, issuer, input.competence(), input.model())
                        .values();
        var recipient =
                recipientService.recipients(a, issuer).stream()
                        .filter(r -> r.id().equals(input.recipientId()))
                        .findFirst()
                        .orElseThrow(() -> bad("Selecione um tomador cadastrado para sua empresa"));
        var amount = InvoiceForm.money(input.amount());
        var taxes =
                new InvoiceForm.Taxes(
                        new InvoiceForm.Tax(values.issWithheld(), values.issRate(), amount),
                        tax(values.pisRate(), amount),
                        tax(values.cofinsRate(), amount),
                        tax(values.csllRate(), amount),
                        tax(values.irrfRate(), amount),
                        tax(values.inssRate(), amount),
                        model.pisCofinsCst());
        var commercial =
                new InvoiceForm.Details(
                        recipient.values(),
                        List.of(new InvoiceForm.Item(BigDecimal.ONE, amount)),
                        "NONE",
                        null,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null,
                        taxes,
                        model.approximation(),
                        model.serviceMunicipality(),
                        model.municipalServiceCode());
        String description = values.description();
        String reason = null;
        if (input.complement() != null && !input.complement().isBlank()) {
            description += " | Complemento: " + input.complement().strip();
            reason = "Complemento comercial informado pelo cliente";
        }
        if (description.length() > 1900)
            throw bad("A descrição padrão e o complemento excedem o limite. Reduza o complemento");
        if ("2".equals(nfse.profile(a, issuer).simplesOption()) && values.issWithheld())
            throw bad("O modelo está com ISS retido para MEI. Solicite a correção ao contador");
        var draft =
                draftService.draft(
                        a,
                        "client_" + key,
                        new FiscalModels.DraftInput(
                                issuer,
                                input.competence(),
                                amount,
                                description,
                                reason,
                                input.model(),
                                commercial));
        repository.insertDraftMarker(
                draft.id(), a.tenant(), issuer, config.version(), key, hash, a.username());
        return draft;
    }

    private InvoiceForm.Tax tax(BigDecimal rate, BigDecimal amount) {
        return new InvoiceForm.Tax(rate.signum() > 0, rate, amount);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public FiscalModels.Draft getDraft(AuthModels.Account a, UUID id) {
        client(a);
        nfse.requireClientDraft(a, id, false);
        return draftService.getDraft(a, id);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:create')")
    public NfseModels.Note prepare(AuthModels.Account a, UUID id) {
        client(a);
        return nfse.prepareClient(a, id);
    }
}

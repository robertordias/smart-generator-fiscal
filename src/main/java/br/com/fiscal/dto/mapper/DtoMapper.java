package br.com.fiscal.dto.mapper;

import br.com.fiscal.dto.request.AddressRequest;
import br.com.fiscal.dto.request.ApproximateTaxesRequest;
import br.com.fiscal.dto.request.CancelNfseRequest;
import br.com.fiscal.dto.request.ClientServiceModelRequest;
import br.com.fiscal.dto.request.ConfirmIssuerRequest;
import br.com.fiscal.dto.request.CreateClientDraftRequest;
import br.com.fiscal.dto.request.CreateClientUserRequest;
import br.com.fiscal.dto.request.CreateDraftRequest;
import br.com.fiscal.dto.request.CreateIssuerRequest;
import br.com.fiscal.dto.request.FiscalDefaultsRequest;
import br.com.fiscal.dto.request.ImportCertificateRequest;
import br.com.fiscal.dto.request.InvoiceDetailsRequest;
import br.com.fiscal.dto.request.LinkRecipientRequest;
import br.com.fiscal.dto.request.LoginRequest;
import br.com.fiscal.dto.request.PrepareNfseRequest;
import br.com.fiscal.dto.request.SaveClientAccessRequest;
import br.com.fiscal.dto.request.SaveNfseProfileRequest;
import br.com.fiscal.dto.request.SaveProxyRequest;
import br.com.fiscal.dto.request.SaveRecipientRequest;
import br.com.fiscal.dto.request.ServiceItemRequest;
import br.com.fiscal.dto.request.TaxRequest;
import br.com.fiscal.dto.request.TaxesRequest;
import br.com.fiscal.dto.response.AddressResponse;
import br.com.fiscal.dto.response.ApproximateTaxesResponse;
import br.com.fiscal.dto.response.AvailableServiceModelResponse;
import br.com.fiscal.dto.response.CertificateResponse;
import br.com.fiscal.dto.response.ClientAccessLinkResponse;
import br.com.fiscal.dto.response.ClientAccessResponse;
import br.com.fiscal.dto.response.ClientServiceModelResponse;
import br.com.fiscal.dto.response.ClientSetupResponse;
import br.com.fiscal.dto.response.ClientUserResponse;
import br.com.fiscal.dto.response.CnpjLookupResponse;
import br.com.fiscal.dto.response.DraftDashboardResponse;
import br.com.fiscal.dto.response.DraftPageResponse;
import br.com.fiscal.dto.response.DraftResponse;
import br.com.fiscal.dto.response.DraftSnapshotResponse;
import br.com.fiscal.dto.response.FiscalDefaultsResponse;
import br.com.fiscal.dto.response.FiscalDefaultsValuesResponse;
import br.com.fiscal.dto.response.InvoiceDetailsResponse;
import br.com.fiscal.dto.response.InvoiceTotalsResponse;
import br.com.fiscal.dto.response.IssuerImportResponse;
import br.com.fiscal.dto.response.IssuerImportRowResponse;
import br.com.fiscal.dto.response.IssuerRegistrationResponse;
import br.com.fiscal.dto.response.IssuerResponse;
import br.com.fiscal.dto.response.NfseAuditEventResponse;
import br.com.fiscal.dto.response.NfseAuditResponse;
import br.com.fiscal.dto.response.NfsePageResponse;
import br.com.fiscal.dto.response.NfseProfileResponse;
import br.com.fiscal.dto.response.NfseResponse;
import br.com.fiscal.dto.response.OfficeDashboardResponse;
import br.com.fiscal.dto.response.ProxyResponse;
import br.com.fiscal.dto.response.RecipientCatalogResponse;
import br.com.fiscal.dto.response.RecipientResponse;
import br.com.fiscal.dto.response.SavedRecipientResponse;
import br.com.fiscal.dto.response.ServiceItemResponse;
import br.com.fiscal.dto.response.SessionResponse;
import br.com.fiscal.dto.response.SharingResponse;
import br.com.fiscal.dto.response.TaxResponse;
import br.com.fiscal.dto.response.TaxesResponse;
import br.com.fiscal.dto.response.UserResponse;
import br.com.fiscal.dto.response.XmlExportSummaryResponse;
import br.com.fiscal.model.AuditModels;

/** Explicit boundary mapping; no JSON conversion, persistence, or fiscal calculations. */
public final class DtoMapper {
    private DtoMapper() {}

    public static br.com.fiscal.model.FiscalModels.IssuerInput toModel(CreateIssuerRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.FiscalModels.IssuerInput(
                value.cnpj(), value.name(), value.municipality());
    }

    public static br.com.fiscal.model.FiscalModels.DefaultsInput toModel(
            FiscalDefaultsRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.FiscalModels.DefaultsInput(
                value.effectiveFrom(),
                value.lc116(),
                value.nationalService(),
                value.cnae(),
                value.description(),
                value.issRate(),
                value.irrfRate(),
                value.pisRate(),
                value.cofinsRate(),
                value.csllRate(),
                value.inssRate(),
                value.issWithheld(),
                value.variantName(),
                value.nbs());
    }

    public static br.com.fiscal.model.FiscalModels.DraftInput toModel(CreateDraftRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.FiscalModels.DraftInput(
                value.issuerId(),
                value.competence(),
                value.amount(),
                value.description(),
                value.overrideReason(),
                value.variantName(),
                toModel(value.commercial()));
    }

    public static br.com.fiscal.model.FiscalModels.RecipientLinks toModel(
            LinkRecipientRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.FiscalModels.RecipientLinks(value.issuerIds());
    }

    public static br.com.fiscal.model.NfseModels.CertificateInput toModel(
            ImportCertificateRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.NfseModels.CertificateInput(
                value.label(), value.holderTaxId(), value.pfxBase64(), value.password());
    }

    public static br.com.fiscal.model.NfseModels.ProxyInput toModel(SaveProxyRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.NfseModels.ProxyInput(
                value.certificateId(),
                value.reference(),
                value.validFrom(),
                value.validTo(),
                value.canIssue(),
                value.canQuery(),
                value.canCancel(),
                value.active());
    }

    public static br.com.fiscal.model.NfseModels.Profile toModel(SaveNfseProfileRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.NfseModels.Profile(
                value.simplesOption(),
                value.simplesAssessment(),
                value.specialRegime(),
                value.municipalRegistration(),
                value.series(),
                value.lastDpsNumber());
    }

    public static br.com.fiscal.model.NfseModels.Recipient toModel(SaveRecipientRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.NfseModels.Recipient(
                value.taxId(), value.name(), value.email(), toModel(value.address()));
    }

    public static br.com.fiscal.model.NfseModels.Address toModel(AddressRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.NfseModels.Address(
                value.municipality(),
                value.zip(),
                value.street(),
                value.number(),
                value.neighborhood());
    }

    public static br.com.fiscal.model.NfseModels.Prepare toModel(PrepareNfseRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.NfseModels.Prepare(
                value.draftId(),
                toModel(value.recipient()),
                value.serviceMunicipality(),
                value.municipalServiceCode(),
                value.nbs(),
                value.advancedDpsXml(),
                value.federalTaxesXml(),
                value.totalTaxesXml(),
                value.ibsCbsXml());
    }

    public static br.com.fiscal.model.NfseModels.Confirm toModel(ConfirmIssuerRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.NfseModels.Confirm(value.confirmIssuerTaxId());
    }

    public static br.com.fiscal.model.NfseModels.Cancel toModel(CancelNfseRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.NfseModels.Cancel(
                value.reasonCode(), value.reason(), value.confirmIssuerTaxId());
    }

    public static br.com.fiscal.model.ClientEmissionModels.Model toModel(
            ClientServiceModelRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.ClientEmissionModels.Model(
                value.variantName(),
                value.municipalServiceCode(),
                value.serviceMunicipality(),
                value.pisCofinsCst(),
                toModel(value.approximation()));
    }

    public static br.com.fiscal.model.ClientEmissionModels.Settings toModel(
            SaveClientAccessRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.ClientEmissionModels.Settings(
                value.version(),
                value.enabled(),
                value.models() == null
                        ? null
                        : value.models().stream().map(DtoMapper::toModel).toList());
    }

    public static br.com.fiscal.model.ClientEmissionModels.Input toModel(
            CreateClientDraftRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.ClientEmissionModels.Input(
                value.competence(),
                value.model(),
                value.settingsVersion(),
                value.recipientId(),
                value.amount(),
                value.complement());
    }

    public static br.com.fiscal.model.ClientEmissionModels.NewUser toModel(
            CreateClientUserRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.ClientEmissionModels.NewUser(
                value.email(), value.name(), value.password());
    }

    public static br.com.fiscal.model.AuthModels.Credentials toModel(LoginRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.model.AuthModels.Credentials(value.username(), value.password());
    }

    public static br.com.fiscal.domain.InvoiceForm.Item toModel(ServiceItemRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.domain.InvoiceForm.Item(value.quantity(), value.unitPrice());
    }

    public static br.com.fiscal.domain.InvoiceForm.Tax toModel(TaxRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.domain.InvoiceForm.Tax(
                value.enabled(), value.rate(), value.base());
    }

    public static br.com.fiscal.domain.InvoiceForm.Taxes toModel(TaxesRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.domain.InvoiceForm.Taxes(
                toModel(value.iss()),
                toModel(value.pis()),
                toModel(value.cofins()),
                toModel(value.csll()),
                toModel(value.irrf()),
                toModel(value.inss()),
                value.pisCofinsCst());
    }

    public static br.com.fiscal.domain.InvoiceForm.Approximation toModel(
            ApproximateTaxesRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.domain.InvoiceForm.Approximation(
                value.mode(), value.simples(), value.federal(), value.state(), value.municipal());
    }

    public static br.com.fiscal.domain.InvoiceForm.Details toModel(InvoiceDetailsRequest value) {
        if (value == null) return null;
        return new br.com.fiscal.domain.InvoiceForm.Details(
                toModel(value.recipient()),
                value.items() == null
                        ? null
                        : value.items().stream().map(DtoMapper::toModel).toList(),
                value.paymentMethod(),
                value.dueDate(),
                value.unconditionalDiscount(),
                value.conditionalDiscount(),
                value.complement(),
                toModel(value.taxes()),
                toModel(value.approximation()),
                value.serviceMunicipality(),
                value.municipalServiceCode());
    }

    public static IssuerResponse toResponse(br.com.fiscal.model.FiscalModels.Issuer value) {
        if (value == null) return null;
        return new IssuerResponse(value.id(), value.cnpj(), value.name(), value.municipality());
    }

    public static FiscalDefaultsResponse toResponse(
            br.com.fiscal.model.FiscalModels.FiscalDefaults value) {
        if (value == null) return null;
        return new FiscalDefaultsResponse(value.id(), value.version(), toResponse(value.values()));
    }

    public static FiscalDefaultsValuesResponse toResponse(
            br.com.fiscal.model.FiscalModels.DefaultsInput value) {
        if (value == null) return null;
        return new FiscalDefaultsValuesResponse(
                value.effectiveFrom(),
                value.lc116(),
                value.nationalService(),
                value.cnae(),
                value.description(),
                value.issRate(),
                value.irrfRate(),
                value.pisRate(),
                value.cofinsRate(),
                value.csllRate(),
                value.inssRate(),
                value.issWithheld(),
                value.variantName(),
                value.nbs());
    }

    public static DraftSnapshotResponse toResponse(
            br.com.fiscal.model.FiscalModels.Snapshot value) {
        if (value == null) return null;
        return new DraftSnapshotResponse(
                toResponse(value.defaults()),
                value.description(),
                value.descriptionOrigin(),
                value.overrideReason(),
                value.actor(),
                toResponse(value.commercial()),
                toResponse(value.totals()),
                toResponse(value.sourceDefaults()));
    }

    public static DraftResponse toResponse(br.com.fiscal.model.FiscalModels.Draft value) {
        if (value == null) return null;
        return new DraftResponse(
                value.id(),
                value.issuerId(),
                value.competence(),
                value.amount(),
                value.status(),
                toResponse(value.snapshot()));
    }

    public static DraftPageResponse toResponse(br.com.fiscal.model.FiscalModels.DraftPage value) {
        if (value == null) return null;
        return new DraftPageResponse(
                value.items() == null
                        ? null
                        : value.items().stream().map(DtoMapper::toResponse).toList(),
                value.total(),
                value.page(),
                value.size());
    }

    public static DraftDashboardResponse toResponse(
            br.com.fiscal.model.FiscalModels.Dashboard value) {
        if (value == null) return null;
        return new DraftDashboardResponse(
                value.companies(),
                value.drafts(),
                value.draftAmount(),
                value.monthDrafts(),
                value.monthAmount());
    }

    public static SavedRecipientResponse toResponse(
            br.com.fiscal.model.FiscalModels.SavedRecipient value) {
        if (value == null) return null;
        return new SavedRecipientResponse(value.id(), toResponse(value.values()));
    }

    public static RecipientCatalogResponse toResponse(
            br.com.fiscal.model.FiscalModels.RecipientCatalog value) {
        if (value == null) return null;
        return new RecipientCatalogResponse(
                value.id(), toResponse(value.values()), value.issuerIds());
    }

    public static ProxyResponse toResponse(br.com.fiscal.model.NfseModels.Proxy value) {
        if (value == null) return null;
        return new ProxyResponse(
                value.issuerId(),
                value.certificateId(),
                value.reference(),
                value.validFrom(),
                value.validTo(),
                value.canIssue(),
                value.canQuery(),
                value.canCancel(),
                value.active(),
                value.verificationStatus(),
                value.verifiedAt());
    }

    public static NfseProfileResponse toResponse(br.com.fiscal.model.NfseModels.Profile value) {
        if (value == null) return null;
        return new NfseProfileResponse(
                value.simplesOption(),
                value.simplesAssessment(),
                value.specialRegime(),
                value.municipalRegistration(),
                value.series(),
                value.lastDpsNumber());
    }

    public static RecipientResponse toResponse(br.com.fiscal.model.NfseModels.Recipient value) {
        if (value == null) return null;
        return new RecipientResponse(
                value.taxId(), value.name(), value.email(), toResponse(value.address()));
    }

    public static AddressResponse toResponse(br.com.fiscal.model.NfseModels.Address value) {
        if (value == null) return null;
        return new AddressResponse(
                value.municipality(),
                value.zip(),
                value.street(),
                value.number(),
                value.neighborhood());
    }

    public static NfseResponse toResponse(br.com.fiscal.model.NfseModels.Note value) {
        if (value == null) return null;
        return new NfseResponse(
                value.id(),
                value.issuerId(),
                value.draftId(),
                value.environment(),
                value.dpsId(),
                value.series(),
                value.dpsNumber(),
                value.status(),
                value.accessKey(),
                value.officialNumber(),
                value.lastCode(),
                value.lastMessage(),
                value.retryAllowed(),
                value.createdAt(),
                value.amount(),
                value.competence(),
                value.consultationUrl());
    }

    public static NfsePageResponse toResponse(br.com.fiscal.model.NfseModels.NotePage value) {
        if (value == null) return null;
        return new NfsePageResponse(
                value.items() == null
                        ? null
                        : value.items().stream().map(DtoMapper::toResponse).toList(),
                value.total(),
                value.page(),
                value.size());
    }

    public static SharingResponse toResponse(br.com.fiscal.model.NfseModels.Sharing value) {
        if (value == null) return null;
        return new SharingResponse(value.recipientName(), value.email(), value.consultationUrl());
    }

    public static ClientAccessResponse toResponse(
            br.com.fiscal.model.ClientEmissionModels.Settings value) {
        if (value == null) return null;
        return new ClientAccessResponse(
                value.version(),
                value.enabled(),
                value.models() == null
                        ? null
                        : value.models().stream().map(DtoMapper::toResponse).toList());
    }

    public static ClientServiceModelResponse toResponse(
            br.com.fiscal.model.ClientEmissionModels.Model value) {
        if (value == null) return null;
        return new ClientServiceModelResponse(
                value.variantName(),
                value.municipalServiceCode(),
                value.serviceMunicipality(),
                value.pisCofinsCst(),
                toResponse(value.approximation()));
    }

    public static AvailableServiceModelResponse toResponse(
            br.com.fiscal.model.ClientEmissionModels.AvailableModel value) {
        if (value == null) return null;
        return new AvailableServiceModelResponse(
                value.name(),
                value.description(),
                value.version(),
                value.nationalService(),
                value.municipalServiceCode(),
                value.nbs(),
                value.issWithheld());
    }

    public static ClientSetupResponse toResponse(
            br.com.fiscal.model.ClientEmissionModels.Setup value) {
        if (value == null) return null;
        return new ClientSetupResponse(
                toResponse(value.issuer()),
                value.enabled(),
                value.version(),
                value.environment(),
                value.models() == null
                        ? null
                        : value.models().stream().map(DtoMapper::toResponse).toList());
    }

    public static ClientUserResponse toResponse(
            br.com.fiscal.model.ClientEmissionModels.ClientUser value) {
        if (value == null) return null;
        return new ClientUserResponse(value.id(), value.email(), value.name(), value.active());
    }

    public static ClientAccessLinkResponse toResponse(
            br.com.fiscal.model.ClientEmissionModels.AccessLink value) {
        if (value == null) return null;
        return new ClientAccessLinkResponse(value.url(), value.requiresLogin());
    }

    public static UserResponse toResponse(br.com.fiscal.model.AuthModels.User value) {
        if (value == null) return null;
        return new UserResponse(
                value.username(),
                value.email(),
                value.name(),
                value.tenantId(),
                value.issuerId(),
                value.role(),
                value.mode(),
                value.securityRole(),
                value.permissions(),
                value.companyIds(),
                value.allCompanies());
    }

    public static SessionResponse toResponse(br.com.fiscal.model.AuthModels.SessionResponse value) {
        if (value == null) return null;
        return new SessionResponse(toResponse(value.user()), value.expiresAt(), value.csrfToken());
    }

    public static IssuerRegistrationResponse toResponse(
            br.com.fiscal.model.IssuerImportModels.Registration value) {
        if (value == null) return null;
        return new IssuerRegistrationResponse(
                value.tradeName(),
                value.stateRegistration(),
                value.municipalRegistration(),
                value.cnae(),
                value.taxationReference(),
                value.street(),
                value.number(),
                value.complement(),
                value.zip(),
                value.neighborhood(),
                value.city(),
                value.uf(),
                value.phone(),
                value.email());
    }

    public static IssuerImportRowResponse toResponse(
            br.com.fiscal.model.IssuerImportModels.Row value) {
        if (value == null) return null;
        return new IssuerImportRowResponse(
                value.line(),
                value.name(),
                value.cnpj(),
                value.municipality(),
                toResponse(value.registration()),
                value.status(),
                value.messages(),
                value.fieldErrors(),
                value.rawLine());
    }

    public static IssuerImportResponse toResponse(
            br.com.fiscal.model.IssuerImportModels.Result value) {
        if (value == null) return null;
        return new IssuerImportResponse(
                value.total(),
                value.ready(),
                value.imported(),
                value.skipped(),
                value.invalid(),
                value.rows() == null
                        ? null
                        : value.rows().stream().map(DtoMapper::toResponse).toList());
    }

    public static OfficeDashboardResponse toResponse(
            br.com.fiscal.model.OfficeModels.Overview value) {
        if (value == null) return null;
        return new OfficeDashboardResponse(
                value.dayRevenue(),
                value.dayNotes(),
                value.monthRevenue(),
                value.monthNotes(),
                value.cancelled(),
                value.pending(),
                value.rejected(),
                value.expiringCertificates(),
                value.expiredCertificates());
    }

    public static XmlExportSummaryResponse toResponse(
            br.com.fiscal.model.OfficeModels.ExportSummary value) {
        if (value == null) return null;
        return new XmlExportSummaryResponse(
                value.documents(), value.cancelled(), value.documentAmount(), value.limit());
    }

    public static CertificateResponse toResponse(
            br.com.fiscal.model.CertificateModels.Metadata value) {
        if (value == null) return null;
        return new CertificateResponse(
                value.id(),
                value.label(),
                value.holderTaxId(),
                value.fingerprint(),
                value.expiresAt(),
                value.status());
    }

    public static InvoiceDetailsResponse toResponse(
            br.com.fiscal.domain.InvoiceForm.Details value) {
        if (value == null) return null;
        return new InvoiceDetailsResponse(
                toResponse(value.recipient()),
                value.items() == null
                        ? null
                        : value.items().stream().map(DtoMapper::toResponse).toList(),
                value.paymentMethod(),
                value.dueDate(),
                value.unconditionalDiscount(),
                value.conditionalDiscount(),
                value.complement(),
                toResponse(value.taxes()),
                toResponse(value.approximation()),
                value.serviceMunicipality(),
                value.municipalServiceCode());
    }

    public static ServiceItemResponse toResponse(br.com.fiscal.domain.InvoiceForm.Item value) {
        if (value == null) return null;
        return new ServiceItemResponse(value.quantity(), value.unitPrice());
    }

    public static TaxResponse toResponse(br.com.fiscal.domain.InvoiceForm.Tax value) {
        if (value == null) return null;
        return new TaxResponse(value.enabled(), value.rate(), value.base());
    }

    public static TaxesResponse toResponse(br.com.fiscal.domain.InvoiceForm.Taxes value) {
        if (value == null) return null;
        return new TaxesResponse(
                toResponse(value.iss()),
                toResponse(value.pis()),
                toResponse(value.cofins()),
                toResponse(value.csll()),
                toResponse(value.irrf()),
                toResponse(value.inss()),
                value.pisCofinsCst());
    }

    public static ApproximateTaxesResponse toResponse(
            br.com.fiscal.domain.InvoiceForm.Approximation value) {
        if (value == null) return null;
        return new ApproximateTaxesResponse(
                value.mode(), value.simples(), value.federal(), value.state(), value.municipal());
    }

    public static InvoiceTotalsResponse toResponse(br.com.fiscal.domain.InvoiceForm.Totals value) {
        if (value == null) return null;
        return new InvoiceTotalsResponse(
                value.gross(),
                value.discount(),
                value.retentions(),
                value.retained(),
                value.estimatedNet());
    }

    public static CnpjLookupResponse toResponse(
            br.com.fiscal.integration.CnpjRegistry.Result value) {
        if (value == null) return null;
        return new CnpjLookupResponse(
                value.taxId(),
                value.name(),
                value.email(),
                toResponse(value.address()),
                value.source(),
                value.consultedAt());
    }

    public static NfseAuditEventResponse toResponse(AuditModels.Event event) {
        return new NfseAuditEventResponse(
                event.id(),
                event.occurredAt(),
                event.actor(),
                event.actorUserId(),
                event.actorRole(),
                event.requestId(),
                event.operation(),
                event.outcome(),
                event.responseCode(),
                event.message(),
                event.issuerId(),
                event.environment(),
                event.amount(),
                event.competence(),
                event.officialNumber());
    }

    public static NfseAuditResponse toResponse(AuditModels.Report report) {
        return new NfseAuditResponse(
                report.documentId(),
                report.issuerId(),
                report.draftId(),
                report.environment(),
                report.createdAt(),
                report.createdBy(),
                report.firstTransmittedAt(),
                report.transmittedBy(),
                report.transmittedUserId(),
                report.authorizedAt(),
                report.status(),
                report.amount(),
                report.competence(),
                report.series(),
                report.dpsNumber(),
                report.officialNumber(),
                report.events().stream().map(DtoMapper::toResponse).toList());
    }
}

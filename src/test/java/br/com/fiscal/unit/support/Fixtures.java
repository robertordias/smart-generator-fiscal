package br.com.fiscal.unit.support;

import br.com.fiscal.domain.InvoiceForm;
import br.com.fiscal.model.AuthModels.Account;
import br.com.fiscal.model.FiscalModels.*;
import br.com.fiscal.model.NfseModels;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Synthetic, deterministic values shared by unit tests. No database or external credentials. */
public final class Fixtures {
    public static final UUID TENANT = UUID.fromString("00000000-0000-0000-0000-000000000101");
    public static final UUID ISSUER = UUID.fromString("00000000-0000-0000-0000-000000000102");
    public static final LocalDate COMPETENCE = LocalDate.of(2026, 11, 30);
    public static final BigDecimal AMOUNT = new BigDecimal("100.00");

    private Fixtures() {}

    public static Account manager() {
        return new Account(
                "manager@example.test", "protected-hash", TENANT, null, "GESTOR", "Contador");
    }

    public static Account client() {
        return new Account(
                "client@example.test", "protected-hash", TENANT, ISSUER, "CLIENTE", "Cliente");
    }

    public static Issuer issuer() {
        return new Issuer(ISSUER, "11222333000181", "Empresa de teste", "3550308");
    }

    public static DefaultsInput values() {
        var zero = BigDecimal.ZERO;
        return new DefaultsInput(
                COMPETENCE,
                "10.01",
                "100104",
                "6622300",
                "Descrição padrão",
                zero,
                zero,
                zero,
                zero,
                zero,
                zero,
                false,
                "Padrão",
                "109102000");
    }

    public static FiscalDefaults defaults() {
        return new FiscalDefaults(
                UUID.fromString("00000000-0000-0000-0000-000000000103"), 3, values());
    }

    public static DraftInput draftInput() {
        return new DraftInput(ISSUER, COMPETENCE, AMOUNT, null, null);
    }

    public static NfseModels.Recipient recipient() {
        return new NfseModels.Recipient("11222333000181", "Tomador", "client@example.test", null);
    }

    public static InvoiceForm.Details commercial(BigDecimal issRate) {
        var disabled = new InvoiceForm.Tax(false, BigDecimal.ZERO, AMOUNT);
        var iss = new InvoiceForm.Tax(true, issRate, AMOUNT);
        return new InvoiceForm.Details(
                recipient(),
                List.of(new InvoiceForm.Item(BigDecimal.ONE, AMOUNT)),
                "NONE",
                null,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                null,
                new InvoiceForm.Taxes(iss, disabled, disabled, disabled, disabled, disabled, "00"),
                null,
                "3550308",
                "001");
    }
}

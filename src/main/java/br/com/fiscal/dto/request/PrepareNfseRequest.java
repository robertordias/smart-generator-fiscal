package br.com.fiscal.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record PrepareNfseRequest(
        @NotNull UUID draftId,
        @Valid SaveRecipientRequest recipient,
        @Pattern(regexp = "[0-9]{7}|") String serviceMunicipality,
        @Pattern(regexp = "[0-9]{3}|") String municipalServiceCode,
        @Pattern(regexp = "[0-9]{9}|") String nbs,
        @Size(max = 180000) String advancedDpsXml,
        @Size(max = 10000) String federalTaxesXml,
        @Size(max = 10000) String totalTaxesXml,
        @Size(max = 60000) String ibsCbsXml) {

    @Override
    public String toString() {
        return "PrepareNfseRequest[draftId=" + draftId + ", fiscalData=PROTECTED]";
    }
}

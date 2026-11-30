package br.com.fiscal;

import static org.junit.jupiter.api.Assertions.*;

import br.com.fiscal.domain.MunicipalRegistration;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

@Tag("unit")
class MunicipalRegistrationTest {
    @Test
    void removesOnlyMaskForSaoPauloAndPreservesLeadingZeros() {
        assertEquals("64700062", MunicipalRegistration.normalize("3550308", "6.470.006-2"));
        assertEquals("00123456", MunicipalRegistration.normalize("3550308", "00.123.456"));
        assertEquals("", MunicipalRegistration.normalize("3550308", null));
        assertThrows(
                ResponseStatusException.class,
                () -> MunicipalRegistration.normalize("3550308", "AB123"));
    }

    @Test
    void doesNotApplySaoPauloRulesToOtherMunicipalities() {
        assertEquals("AB-123", MunicipalRegistration.normalize("3304557", " AB-123 "));
    }
}

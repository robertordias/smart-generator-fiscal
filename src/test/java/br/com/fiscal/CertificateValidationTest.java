package br.com.fiscal;

import static org.junit.jupiter.api.Assertions.*;

import br.com.fiscal.integration.CertificateValidation;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CertificateValidationTest {
    @Test
    void enablesCrlDistributionPointsWithoutDependingOnDockerOrVmOptions() {
        String previous = System.getProperty("com.sun.security.enableCRLDP");
        try {
            System.clearProperty("com.sun.security.enableCRLDP");
            CertificateValidation.initialize();
            assertEquals("true", System.getProperty("com.sun.security.enableCRLDP"));
            CertificateValidation.initialize();
            assertEquals("true", System.getProperty("com.sun.security.enableCRLDP"));
        } finally {
            if (previous == null) System.clearProperty("com.sun.security.enableCRLDP");
            else System.setProperty("com.sun.security.enableCRLDP", previous);
        }
    }
}

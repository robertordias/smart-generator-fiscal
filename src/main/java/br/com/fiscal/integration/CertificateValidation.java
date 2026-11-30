package br.com.fiscal.integration;

/** Enable distribution-point lookup before the JDK initializes its PKIX/CRL implementation. */
public final class CertificateValidation {
    private CertificateValidation() {}

    public static void initialize() {
        System.setProperty("com.sun.security.enableCRLDP", "true");
    }
}

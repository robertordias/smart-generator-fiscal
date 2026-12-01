package br.com.fiscal.model;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.security.cert.*;
import java.time.OffsetDateTime;
import java.util.*;

import javax.net.ssl.*;

public final class CertificateModels {
    private CertificateModels() {}

    public record Metadata(
            UUID id,
            String label,
            String holderTaxId,
            String fingerprint,
            OffsetDateTime expiresAt,
            String status) {}

    public record Material(
            PrivateKey privateKey,
            X509Certificate certificate,
            KeyStore store,
            char[] password) // gitleaks:allow -- Java type/parameter declarations only
            implements AutoCloseable {
        @Override
        public String toString() {
            return "CertificateMaterial[PROTECTED]";
        }

        public void close() {
            Arrays.fill(password, '\0');
        }

        public SSLContext sslContext() throws GeneralSecurityException {
            var keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            keys.init(store, password);
            var ssl = SSLContext.getInstance("TLS");
            ssl.init(keys.getKeyManagers(), null, new SecureRandom());
            return ssl;
        }
    }
}

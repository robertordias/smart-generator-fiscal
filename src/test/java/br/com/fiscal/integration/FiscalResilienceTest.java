package br.com.fiscal.integration;

import static org.junit.jupiter.api.Assertions.*;

import br.com.fiscal.model.CertificateModels;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.*;

import java.io.IOException;
import java.util.ArrayDeque;

@Tag("unit")
class FiscalResilienceTest {
    private static class Gateway extends HttpNationalGateway {
        int calls;
        final ArrayDeque<Object> replies = new ArrayDeque<>();

        Gateway(Object... outcomes) {
            super(null, new ObjectMapper());
            for (var item : outcomes) replies.add(item);
        }

        @Override
        protected Reply exchangeOnce(
                String env,
                String method,
                String path,
                String payload,
                CertificateModels.Material material)
                throws Exception {
            calls++;
            Object next = replies.removeFirst();
            if (next instanceof Exception failure) throw failure;
            return (Reply) next;
        }
    }

    private NationalGateway.Reply reply(int status) {
        return new NationalGateway.Reply(status, new ObjectMapper().createObjectNode());
    }

    @Test
    void postIsNeverRetriedAfterTimeout() {
        var gateway = new Gateway(new IOException("synthetic timeout"));
        assertThrows(
                IOException.class,
                () -> gateway.exchange("HOMOLOGACAO", "POST", "nfse", "{}", null));
        assertEquals(1, gateway.calls);
    }

    @Test
    void transientGetIsRetriedWithBoundedAttempts() throws Exception {
        var gateway = new Gateway(new IOException("synthetic"), reply(503), reply(200));
        assertEquals(
                200, gateway.exchange("HOMOLOGACAO", "GET", "dps/DPS123", null, null).status());
        assertEquals(3, gateway.calls);
    }

    @Test
    void fiscalRejectionIsNotRetried() throws Exception {
        var gateway = new Gateway(reply(400));
        assertEquals(
                400, gateway.exchange("HOMOLOGACAO", "GET", "dps/DPS123", null, null).status());
        assertEquals(1, gateway.calls);
    }

    @Test
    void invalidTlsIsNotRetried() {
        var gateway =
                new Gateway(
                        new javax.net.ssl.SSLHandshakeException("synthetic certificate failure"));
        assertThrows(
                javax.net.ssl.SSLHandshakeException.class,
                () -> gateway.exchange("HOMOLOGACAO", "GET", "dps/DPS123", null, null));
        assertEquals(1, gateway.calls);
    }

    @Test
    void arbitraryDestinationIsRejectedBeforeNetwork() {
        var gateway = new Gateway();
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        gateway.exchange(
                                "HOMOLOGACAO", "GET", "https://attacker.example.test", null, null));
        assertEquals(0, gateway.calls);
    }
}

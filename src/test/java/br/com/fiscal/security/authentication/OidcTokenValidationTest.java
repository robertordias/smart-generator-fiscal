package br.com.fiscal.security.authentication;

import static org.junit.jupiter.api.Assertions.*;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.*;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.*;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.oauth2.jwt.*;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Tag("unit")
class OidcTokenValidationTest {
    private HttpServer server;
    private RSAKey key;
    private JwtDecoder decoder;
    private static final String ISSUER = "https://identity.example.test/realms/fiscal";

    @BeforeEach
    void start() throws Exception {
        key = new RSAKeyGenerator(2048).keyID("test").generate();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(
                "/protocol/openid-connect/certs",
                exchange -> {
                    byte[] body =
                            new JWKSet(key.toPublicJWK())
                                    .toString()
                                    .getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, body.length);
                    try (var out = exchange.getResponseBody()) {
                        out.write(body);
                    }
                });
        server.start();
        var env =
                new MockEnvironment()
                        .withProperty("OIDC_ISSUER_URL", ISSUER)
                        .withProperty("OIDC_CLIENT_ID", "fiscal-bff")
                        .withProperty(
                                "OIDC_BACKCHANNEL_URL",
                                "http://127.0.0.1:" + server.getAddress().getPort());
        decoder = new OidcConfiguration().accessTokenDecoder(new SecuritySettings(env));
    }

    @AfterEach
    void stop() {
        if (server != null) server.stop(0);
    }

    private String token(String issuer, String audience, Instant expiry, RSAKey signingKey)
            throws Exception {
        var claims =
                new JWTClaimsSet.Builder()
                        .issuer(issuer)
                        .subject("synthetic-subject")
                        .audience(audience)
                        .issueTime(Date.from(Instant.now().minusSeconds(900)))
                        .expirationTime(Date.from(expiry))
                        .build();
        var jwt =
                new SignedJWT(
                        new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(), claims);
        jwt.sign(new RSASSASigner(signingKey));
        return jwt.serialize();
    }

    @Test
    void validTokenIsAccepted() throws Exception {
        assertEquals(
                "synthetic-subject",
                decoder.decode(token(ISSUER, "fiscal-bff", Instant.now().plusSeconds(120), key))
                        .getSubject());
    }

    @Test
    void anotherIssuerIsRejected() throws Exception {
        var token =
                token(
                        "https://attacker.example.test",
                        "fiscal-bff",
                        Instant.now().plusSeconds(120),
                        key);
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void anotherAudienceIsRejected() throws Exception {
        var token = token(ISSUER, "another-app", Instant.now().plusSeconds(120), key);
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        var token = token(ISSUER, "fiscal-bff", Instant.now().minusSeconds(300), key);
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void ForgedSignatureIsRejected() throws Exception {
        var token =
                token(
                        ISSUER,
                        "fiscal-bff",
                        Instant.now().plusSeconds(120),
                        new RSAKeyGenerator(2048).keyID("test").generate());
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }
}

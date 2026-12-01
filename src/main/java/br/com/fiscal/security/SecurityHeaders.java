package br.com.fiscal.security;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.header.writers.StaticHeadersWriter;

public final class SecurityHeaders {
    private SecurityHeaders() {}

    public static void apply(HttpSecurity http) throws Exception {
        http.headers(
                h ->
                        h.contentSecurityPolicy(
                                        c ->
                                                c.policyDirectives(
                                                        "default-src 'none'; frame-ancestors"
                                                                + " 'none'; base-uri 'none';"
                                                                + " form-action 'self'"))
                                .frameOptions(f -> f.deny())
                                .contentTypeOptions(c -> {})
                                .httpStrictTransportSecurity(
                                        s -> s.includeSubDomains(true).maxAgeInSeconds(31536000))
                                .addHeaderWriter(
                                        new StaticHeadersWriter("Referrer-Policy", "no-referrer"))
                                .addHeaderWriter(
                                        new StaticHeadersWriter(
                                                "Permissions-Policy",
                                                "camera=(), microphone=(), geolocation=()")));
    }
}

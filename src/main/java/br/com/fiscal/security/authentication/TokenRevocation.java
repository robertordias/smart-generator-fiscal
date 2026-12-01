package br.com.fiscal.security.authentication;

import br.com.fiscal.secrets.SecretProvider;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.stereotype.Component;

import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Component
@ConditionalOnProperty(name = "APP_AUTH_MODE", havingValue = "oidc")
public class TokenRevocation {
    private final SecuritySettings settings;
    private final SecretProvider secrets;

    public TokenRevocation(SecuritySettings settings, SecretProvider secrets) {
        this.settings = settings;
        this.secrets = secrets;
    }

    public void revoke(OAuth2AuthorizedClient client) throws Exception {
        if (client == null) return;
        String token =
                client.getRefreshToken() != null
                        ? client.getRefreshToken().getTokenValue()
                        : client.getAccessToken().getTokenValue();
        String kind = client.getRefreshToken() != null ? "refresh_token" : "access_token";
        String body =
                "token="
                        + URLEncoder.encode(token, StandardCharsets.UTF_8)
                        + "&token_type_hint="
                        + kind;
        String credentials =
                java.util.Base64.getEncoder()
                        .encodeToString(
                                (settings.required("OIDC_CLIENT_ID")
                                                + ":"
                                                + secrets.required("OIDC_CLIENT_SECRET"))
                                        .getBytes(StandardCharsets.UTF_8));
        try (var http =
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(5))
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build()) {
            var response =
                    http.send(
                            HttpRequest.newBuilder(
                                            URI.create(
                                                    settings.backchannel()
                                                            + "/protocol/openid-connect/revoke"))
                                    .timeout(Duration.ofSeconds(10))
                                    .header("Authorization", "Basic " + credentials)
                                    .header("Content-Type", "application/x-www-form-urlencoded")
                                    .POST(HttpRequest.BodyPublishers.ofString(body))
                                    .build(),
                            HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() != 200)
                throw new IllegalStateException("Falha na revogação remota");
        }
    }
}

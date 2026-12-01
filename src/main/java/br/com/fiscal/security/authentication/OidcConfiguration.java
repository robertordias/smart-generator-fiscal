package br.com.fiscal.security.authentication;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.registration.*;
import org.springframework.security.oauth2.client.web.*;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

@Configuration
@ConditionalOnProperty(name = "APP_AUTH_MODE", havingValue = "oidc")
public class OidcConfiguration {
    @Bean
    ClientRegistrationRepository registrations(
            SecuritySettings settings, br.com.fiscal.secrets.SecretProvider secrets) {
        settings.validate();
        return new InMemoryClientRegistrationRepository(
                ClientRegistration.withRegistrationId("keycloak")
                        .clientId(settings.required("OIDC_CLIENT_ID"))
                        .clientSecret(secrets.required("OIDC_CLIENT_SECRET"))
                        .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                        .redirectUri(settings.publicUrl() + "/login/oauth2/code/keycloak")
                        .scope("openid", "profile", "email")
                        .authorizationUri(settings.issuer() + "/protocol/openid-connect/auth")
                        .tokenUri(settings.backchannel() + "/protocol/openid-connect/token")
                        .jwkSetUri(settings.backchannel() + "/protocol/openid-connect/certs")
                        .issuerUri(settings.issuer())
                        .userNameAttributeName(IdTokenClaimNames.SUB)
                        .providerConfigurationMetadata(
                                java.util.Map.of(
                                        "end_session_endpoint",
                                        settings.issuer() + "/protocol/openid-connect/logout"))
                        .clientName("Smart Generator Fiscal")
                        .build());
    }

    @Bean
    OAuth2AuthorizedClientRepository authorizedClients() {
        return new HttpSessionOAuth2AuthorizedClientRepository();
    }

    @Bean
    OAuth2AuthorizedClientManager authorizedClientManager(
            ClientRegistrationRepository registrations, OAuth2AuthorizedClientRepository clients) {
        var manager = new DefaultOAuth2AuthorizedClientManager(registrations, clients);
        manager.setAuthorizedClientProvider(
                OAuth2AuthorizedClientProviderBuilder.builder()
                        .authorizationCode()
                        .refreshToken()
                        .build());
        return manager;
    }

    @Bean
    JwtDecoder accessTokenDecoder(SecuritySettings settings) {
        var decoder =
                NimbusJwtDecoder.withJwkSetUri(
                                settings.backchannel() + "/protocol/openid-connect/certs")
                        .jwsAlgorithm(SignatureAlgorithm.RS256)
                        .build();
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        JwtValidators.createDefaultWithIssuer(settings.issuer()),
                        jwt ->
                                jwt.getAudience().contains(settings.required("OIDC_CLIENT_ID"))
                                        ? OAuth2TokenValidatorResult.success()
                                        : OAuth2TokenValidatorResult.failure(
                                                new OAuth2Error(
                                                        "invalid_token",
                                                        "Invalid audience",
                                                        null))));
        return decoder;
    }
}

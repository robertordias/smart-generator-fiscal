package br.com.fiscal.security.authentication;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.URI;

@Component
public class SecuritySettings {
    private final Environment env;

    public SecuritySettings(Environment env) {
        this.env = env;
    }

    public boolean oidc() {
        return env.getProperty("APP_AUTH_MODE", "legacy").equals("oidc");
    }

    public boolean production() {
        return env.getProperty("APP_ENVIRONMENT", "development").equals("production");
    }

    public String required(String key) {
        return env.getRequiredProperty(key);
    }

    public String issuer() {
        return required("OIDC_ISSUER_URL").replaceAll("/+$", "");
    }

    public String backchannel() {
        return env.getProperty("OIDC_BACKCHANNEL_URL", issuer()).replaceAll("/+$", "");
    }

    public String publicUrl() {
        return env.getProperty("APP_PUBLIC_URL", "http://127.0.0.1:5173").replaceAll("/+$", "");
    }

    public void validate() {
        if (!java.util.Set.of("legacy", "oidc")
                .contains(env.getProperty("APP_AUTH_MODE", "legacy")))
            throw new IllegalStateException("APP_AUTH_MODE inválido");
        if (production() && !oidc())
            throw new IllegalStateException("Produção exige APP_AUTH_MODE=oidc");
        if (oidc())
            for (String url : new String[] {issuer(), backchannel(), publicUrl()}) {
                var uri = URI.create(url);
                if (uri.getHost() == null
                        || uri.getUserInfo() != null
                        || uri.getQuery() != null
                        || uri.getFragment() != null
                        || !uri.getScheme().equals("https")
                                && (production() || !uri.getScheme().equals("http")))
                    throw new IllegalStateException("Origem de segurança inválida ou sem HTTPS");
            }
        if (production() && !env.getProperty("APP_COOKIE_SECURE", Boolean.class, false))
            throw new IllegalStateException("Produção exige cookie Secure");
    }
}

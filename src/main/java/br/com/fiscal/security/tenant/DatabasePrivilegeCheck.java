package br.com.fiscal.security.tenant;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Component;

@Component
public class DatabasePrivilegeCheck {
    private final JdbcOperations db;
    private final Environment env;

    public DatabasePrivilegeCheck(JdbcOperations db, Environment env) {
        this.db = db;
        this.env = env;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void validate() {
        boolean production = env.getProperty("APP_ENVIRONMENT", "development").equals("production");
        if (!production && !env.getProperty("APP_RLS_ENABLED", Boolean.class, false)) return;
        if (!env.getProperty("APP_RLS_ENABLED", Boolean.class, false))
            throw new IllegalStateException("Produção exige APP_RLS_ENABLED=true");
        if (production) {
            String url = env.getProperty("spring.datasource.url", "");
            if (!url.matches(".*[?&]sslmode=verify-full(?:&.*)?$"))
                throw new IllegalStateException(
                        "Produção exige PostgreSQL com sslmode=verify-full");
            Boolean tls =
                    db.queryForObject(
                            "SELECT ssl FROM pg_stat_ssl WHERE pid=pg_backend_pid()",
                            Boolean.class);
            if (!Boolean.TRUE.equals(tls))
                throw new IllegalStateException("Conexão PostgreSQL de produção deve usar TLS");
        }
        Boolean elevated =
                db.queryForObject(
                        "SELECT rolsuper OR rolbypassrls OR rolcreaterole FROM pg_roles WHERE"
                                + " rolname=current_user",
                        Boolean.class);
        Integer owns =
                db.queryForObject(
                        "SELECT count(*) FROM pg_tables WHERE schemaname=current_schema() AND"
                                + " tablename IN"
                                + " ('issuer','draft','nfse_document','fiscal_certificate') AND"
                                + " tableowner=current_user",
                        Integer.class);
        if (Boolean.TRUE.equals(elevated) || owns == null || owns > 0)
            throw new IllegalStateException(
                    "Usuário da aplicação deve ser distinto do proprietário/migrator e não pode ser"
                            + " superuser/BYPASSRLS/CREATEROLE");
    }
}

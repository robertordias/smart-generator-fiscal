package br.com.fiscal;

import br.com.fiscal.secrets.EnvironmentSecretProvider;

import org.flywaydb.core.Flyway;
import org.springframework.core.env.StandardEnvironment;

/** One-shot migration entry point; never starts HTTP or initializes application users. */
public final class MigrationRunner {
    private MigrationRunner() {}

    public static void main(String[] args) {
        var env = new StandardEnvironment();
        var secrets = new EnvironmentSecretProvider(env);
        String url = env.getRequiredProperty("DB_URL");
        if (!url.startsWith("jdbc:postgresql:"))
            throw new IllegalStateException("MigrationRunner exige PostgreSQL");
        Flyway.configure()
                .dataSource(
                        url,
                        env.getRequiredProperty("DB_MIGRATION_USER"),
                        secrets.required("DB_MIGRATION_PASSWORD"))
                .locations("classpath:db/migration/postgresql", "classpath:db/common")
                .cleanDisabled(true)
                .validateOnMigrate(true)
                .load()
                .migrate();
    }
}

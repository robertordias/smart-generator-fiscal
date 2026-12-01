#!/bin/sh
set -eu
psql --username "$POSTGRES_USER" --dbname postgres --set ON_ERROR_STOP=1 \
  --set app_password="$DB_PASSWORD" --set migration_password="$DB_MIGRATION_PASSWORD" --set keycloak_password="$KC_DB_PASSWORD" <<'SQL'
SELECT format('CREATE ROLE fiscal_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS PASSWORD %L', :'app_password') \gexec
SELECT format('CREATE ROLE fiscal_migrator LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS PASSWORD %L', :'migration_password') \gexec
SELECT format('CREATE ROLE keycloak LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS PASSWORD %L', :'keycloak_password') \gexec
CREATE DATABASE fiscal OWNER fiscal_migrator;
CREATE DATABASE keycloak OWNER keycloak;
\connect fiscal
GRANT CONNECT ON DATABASE fiscal TO fiscal_app;
GRANT USAGE ON SCHEMA public TO fiscal_app;
ALTER DEFAULT PRIVILEGES FOR ROLE fiscal_migrator IN SCHEMA public GRANT SELECT,INSERT,UPDATE,DELETE ON TABLES TO fiscal_app;
ALTER DEFAULT PRIVILEGES FOR ROLE fiscal_migrator IN SCHEMA public GRANT USAGE,SELECT ON SEQUENCES TO fiscal_app;
SQL

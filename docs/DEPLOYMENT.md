# Hospedagem e execução segura

## Sem assinatura externa obrigatória

Keycloak, PostgreSQL, Caddy, Spring Security, Resilience4j, Gitleaks e Trivy podem executar sob seu controle. TOTP usa aplicativo autenticador, sem SMS. A configuração não exige Auth0, Entra pago, AWS Secrets Manager, Cloudflare pago, Redis gerenciado ou API fiscal mensageira.

Servidor, domínio, backups e eventual tráfego continuam custos operacionais, conforme o fornecedor escolhido. Não se contratou nem provisionou nenhum serviço. GitHub Actions está sujeito à franquia da sua conta; use runners próprios se necessário. Provedores de WhatsApp/e-mail, SMS, secrets gerenciados, WAF e SIEM externos são opcionais e não foram contratados/integrados nesta entrega.

## Ambiente local OIDC isolado

1. Copie `.env.security.example` para `.env.security` (ignorado pelo Git). Defina senhas locais próprias, secret OIDC e `NFSE_MASTER_KEY` aleatório em Base64 de 32 bytes, por exemplo com `openssl rand -base64 32`. Preserve a chave antiga se estiver migrando certificados existentes.
2. Suba: `docker compose --env-file .env.security -f compose.security.yaml up --build -d`.
3. Abra `http://127.0.0.1:3000`; o Keycloak está em `http://127.0.0.1:8180`. Aguarde a inicialização do Keycloak antes do primeiro login.
4. A identidade fictícia é `demo@example.test`, senha `LocalDemo-ChangeMe-2026!`; configure TOTP no primeiro acesso. Esses dados são apenas do realm de desenvolvimento. Nunca use esse realm em produção.

Esse compose usa volume novo `fiscal-security-local_secure_postgres`; não importa nem modifica o banco antigo. Inicialização de roles só ocorre em volume vazio. Não execute `down -v` em bancos com dados. Faça backup e migração assistida para aproveitar o banco existente; não basta alterar credenciais num volume antigo.

## Produção HTTPS

Use Docker Compose com suporte a `!reset`/`!override` e dois domínios apontando para o servidor. Configure `SITE_DOMAIN`, `AUTH_DOMAIN`, `TLS_EMAIL`, senhas próprias, secret OIDC, chave mestra e subject/e-mail do primeiro administrador.

```sh
./deploy/postgres/generate-tls.sh
docker compose --env-file .env.security -f compose.security.yaml -f compose.security.production.yaml config --quiet
docker compose --env-file .env.security -f compose.security.yaml -f compose.security.production.yaml up --build -d
```

O override usa um volume de produção separado, remove portas públicas de frontend/Keycloak, publica só Caddy em 80/443 e utiliza realm sem usuários. A administração pública `/admin` do Keycloak fica bloqueada no proxy; configure o primeiro usuário via rede/túnel de administração antes de iniciar o backend com o subject correto. Não publique a porta administrativa na internet.

`APP_ENVIRONMENT=production` é o modo de segurança da aplicação. `NFSE_ENVIRONMENT` é independente e continua HOMOLOGACAO por padrão. Habilitar segurança de produção não autoriza automaticamente notas fiscais reais.

Caddy termina TLS, e o backchannel OIDC em produção usa o domínio HTTPS do Keycloak. O override também habilita TLS PostgreSQL com CA interna e `sslmode=verify-full` no backend e no Keycloak. O script gera certificados em `secrets/postgres`, recusa sobrescrever chaves existentes e não é executado automaticamente. Guarde a chave da CA fora do servidor após a configuração e renove o certificado de servidor antes de 397 dias. O banco fica em rede Docker interna, sem porta publicada. Para banco remoto, use o hostname e a CA correspondentes. O frontend/API ficam na mesma origem.

O arquivo anterior `compose.cloud.yaml` é legado e não configura OIDC/RLS; prefira os arquivos de segurança acima para novas instalações. O modo de segurança de produção recusa configurações legadas.

## Operação

- Aplicação usa `fiscal_app`; o job de migração `MigrationRunner` usa `fiscal_migrator` e termina antes do backend; o backend de produção não recebe a senha do migrator e inicia com Flyway desabilitado; Keycloak tem banco/role próprios. O bootstrap administra apenas a criação inicial. A conta runtime não deve possuir tabelas, ser superuser ou BYPASSRLS.
- Roteiro de migração: backup validado; testar restauração em banco isolado; executar V10–V13 com usuário migrator; conferir memberships; vincular identidades; validar RLS com runtime; testar login/MFA/logout e emissão em homologação. Só então publicar. Não se executou migração destrutiva nos dados existentes.
- Versão inicial A1 usa `NFSE_MASTER_KEY`. Para rotação, configure `NFSE_ACTIVE_KEY_VERSION=v2`, `NFSE_MASTER_KEY_V2` e `NFSE_PASSWORD_KEY_V2` com duas chaves independentes. Chame POST `/api/nfse/certificates/{id}/rotate-key` com permissão; mantenha v1 para backups/itens ainda não rotacionados.
- Segredos OIDC e chaves aceitam `_FILE`. Monte arquivos somente leitura e com acesso restrito. Não registre valores em logs ou comandos compartilhados.
- Backups: criptografar fora do servidor, testar restauração e guardar chaves separadamente. Retenção e expurgo devem respeitar a obrigação fiscal e a política LGPD; não há deleção automática nesta entrega.
- Reiniciar o backend exige novo login. Alta disponibilidade e sessões distribuídas precisam de implementação adicional antes de adicionar réplicas.

Validação e limites atuais estão em [docs/security/VALIDATION.md](security/VALIDATION.md).

## Testes

```sh
mvn clean verify
mvn -Punit test
mvn -Pintegration test
npm --prefix frontend ci
npm --prefix frontend run build
npm --prefix frontend run test:e2e
```

O Playwright inicia backend H2 e Vite em portas isoladas (18081/5174), usa certificados sintéticos e desabilita rate limiting apenas nesse ambiente. Seus testes não transmitem notas reais. Para testes Java contra PostgreSQL, consulte também [TESTES.md](TESTES.md) e `DatabaseTestSupport`: exige banco isolado e consentimento explícito `TEST_POSTGRES_ALLOW_WRITES=true`.

`src/test/resources/security/postgresql-rls-contract.sql` valida SELECT/INSERT entre escritórios e reset entre transações usando o papel `fiscal_app`. Execute somente após migrações em banco isolado, conectado como administrador de teste capaz de executar `SET ROLE`. A transação é revertida ao terminar. O teste unitário `TenantDataSourceTest` também verifica reset da conexão e rollback após falha de statement.

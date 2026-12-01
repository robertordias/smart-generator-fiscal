# Arquitetura de segurança

```mermaid
flowchart LR
  U[Navegador React] -->|HTTPS e cookie HttpOnly| P[Caddy e Nginx]
  P --> B[BFF Spring Security]
  U -->|Login e MFA| K[Keycloak]
  B -->|Code e PKCE / refresh| K
  B --> A[Serviços com permissões e empresa]
  A --> D[(PostgreSQL RLS)]
  A --> C[Cofre A1 AES-GCM]
  A --> F[Gateway fiscal mTLS]
  F --> N[API Nacional]
  A --> L[Auditoria append-only]
```

MVC preservado: controllers recebem DTOs/records; serviços aplicam regras e autorização; repositories usam JDBC. Pacotes `security/authentication`, `security/authorization`, `security/tenant` e `secrets` isolam responsabilidades transversais.

O contexto de escritório/empresa é limitado à thread e restaurado após a operação. O datasource aplica variáveis locais à transação e desfaz/reset antes de devolver a conexão ao pool. O usuário de execução não é proprietário nem tem BYPASSRLS. Funções e políticas estão na migração V11; memberships na V10 e versões de chaves na V12; V13 acrescenta o IP observado na auditoria. Em produção, `MigrationRunner` é um job separado e o runtime não recebe a senha do migrator. As migrações anteriores permanecem intactas.

Tomadores e certificados podem ser compartilhados dentro do escritório; vínculos de tomador e uso do certificado são autorizados nos serviços. A RLS desses cadastros compartilhados restringe o escritório, enquanto documentos e configurações restringem também a empresa. Não interpretar essa política como isolamento completo de tabelas compartilhadas por empresa em SQL arbitrário.

Circuit breaker e retry protegem consultas recuperáveis ao serviço fiscal. A identidade da DPS e o histórico são preservados em falhas incertas. Emissão e cancelamento continuam operações explícitas e idempotentes; nenhuma fila nova retransmite documentos por conta própria.

Para menos de vinte usuários, não se adicionaram Kafka, Redis ou um serviço de secrets pago. A execução permanece em uma instância, com sessões e limites em memória. Escalar requer rever esse desenho. O modo legado de desenvolvimento facilita migração gradual, mas não pode iniciar como produção.

[Políticas RLS PostgreSQL](https://www.postgresql.org/docs/current/ddl-rowsecurity.html).

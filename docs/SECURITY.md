# Segurança

A configuração de produção exige OIDC e RLS. O modo legado existe para compatibilidade de desenvolvimento e é recusado quando `APP_ENVIRONMENT=production`.

## Controles implementados

- BFF Java com Authorization Code, PKCE S256 e cliente confidencial Keycloak; access/refresh tokens ficam na sessão do servidor. O navegador recebe somente cookie HttpOnly e token CSRF.
- Sessão com duração máxima de oito horas, troca do identificador no login, renovação de access token no servidor e revogação no logout. Reiniciar o backend encerra sessões (armazenamento em memória, instância única).
- Validação RS256, issuer, audience e expiração; vínculo explícito de subject do provedor ao usuário local. E-mail do token não concede acesso automaticamente.
- Perfis SUPER_ADMIN, ADMIN, ACCOUNTANT, OPERATOR e VIEWER; permissões verificadas nos serviços, além de restrições no React. SUPER_ADMIN continua restrito ao próprio escritório.
- Vínculos por empresa e RLS PostgreSQL com `set_config(..., true)` por transação; conta da aplicação separada da conta de migração. Sem contexto fiscal, consultas protegidas não retornam dados.
- A1 cifrado com AES-GCM; rotação por versão de chave, com chave distinta para senha nas novas versões. Chaves antigas devem ser preservadas até concluir a rotação e o prazo dos backups.
- Limites por IP observado pelo servidor, usuário e escritório; processamento e tamanho de uploads limitados. Cabeçalhos CSP, nosniff, anti-frame e HSTS em HTTPS.
- Auditoria fiscal com usuário, horário, empresa, documento, correlação e resultado. Novas linhas da auditoria não duplicam XML bruto; documentos fiscais continuam no repositório próprio. Triggers PostgreSQL impedem UPDATE/DELETE da auditoria; o usuário runtime não recebe TRUNCATE.
- Fiscal: destinos oficiais fixos, mTLS A1, sem redirecionamento HTTP; repetição limitada apenas de GET recuperável. POST de emissão/cancelamento não é repetido automaticamente; resultado incerto exige consulta.

## Segredos e dados locais

Não publique `.env`, certificados, backups ou chaves. `SecretProvider` aceita ambiente ou arquivo via sufixo `_FILE` para OIDC e chaves de certificados. Arquivos devem ter permissão restrita e ficar fora do repositório.

Rascunhos comerciais no navegador expiram após 24 horas ao serem reabertos. A referência mínima de uma operação pendente é mantida para consulta, evitando perder a reconciliação. Logout apaga os formulários locais conhecidos. Não há tokens OAuth no localStorage. O computador/navegador deve continuar protegido contra acesso de terceiros e XSS.

## Limites e operação

O rate limiter e as sessões são locais a uma instância. Antes de escalar horizontalmente, adotar armazenamento de sessão/limites compartilhado. Em proxy, o limite por IP pode agrupar usuários; não confiamos em X-Forwarded-For enviado pelo cliente. Identidade e escritório têm limites adicionais.

PostgreSQL H2 de testes não simula RLS. Políticas RLS foram verificadas em PostgreSQL isolado; repita os testes na infraestrutura final antes de publicar. A conta proprietária/migrator pode contornar RLS e deve ficar fora do acesso da aplicação. No override de produção, migrações executam em job separado e o backend não recebe credenciais do migrator. No ambiente de desenvolvimento local, Flyway permanece integrado para facilitar os testes.

Auditoria append-only protege contra a conta runtime; não substitui armazenamento externo imutável contra um administrador do banco. Backups, restauração, retenção fiscal/LGPD e monitoramento precisam ser operados pelo responsável pela hospedagem. Nenhum documento histórico é apagado automaticamente.

## Relato e manutenção

Relate vulnerabilidades de forma privada ao mantenedor, sem publicar dados fiscais ou segredos em issues. CI inclui testes, npm audit, Gitleaks e Trivy. Resultados precisam ser analisados; ter scanners configurados não comprova ausência de vulnerabilidades. Atualize dependências e imagens regularmente.

Em produção, PostgreSQL usa TLS com CA interna e verificação de hostname (`verify-full`). O startup confere TLS da conexão e privilégios do usuário. O IP registrado na auditoria é o endereço observado no servidor, que pode corresponder ao proxy interno; não é anunciado como IP original do cliente.

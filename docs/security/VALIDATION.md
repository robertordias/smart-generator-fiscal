# Relatório da implementação e validação

Data: 01/12/2026. Projeto existente preservado. Nenhuma emissão fiscal real, publicação, commit ou push foi realizado nesta entrega.

## Entrega

Implementação incremental do BFF OAuth2/OIDC com Keycloak e MFA, RBAC no serviço, memberships por escritório/empresa, seleção de contexto no servidor, RLS PostgreSQL, datasource transacional, separação de usuários runtime/migrator, rotação de chaves de A1, secrets por ambiente/arquivo, limites de requisição, headers e auditoria protegida.

O React conserva a identidade visual e os fluxos existentes; reconhece o modo OIDC, valida a troca de empresa no backend, restringe rotas/ações por permissão e limpa formulários no logout. A retenção local de formulários comerciais é de 24 horas ao reabrir, preservando somente referências de operações pendentes para reconciliação.

Novas migrações: V10 (identidade/vínculos), V11 (RLS/imutabilidade), V12 (versão da chave do A1), V13 (IP observado na auditoria). Não modificam migrações históricas, apagam documentos ou redefinem usuários existentes.

## Correções e decisões

| Situação anterior | Resultado |
|---|---|
| Autenticação apenas local e dois perfis | OIDC e permissões granulares; legado restrito a desenvolvimento |
| Roles sem vínculo multempresa granular | Grants persistidos por contexto e reavaliação nas chamadas |
| Isolamento somente nos predicados Java/SQL | RLS como defesa adicional em tabelas fiscais |
| Runtime com privilégios do proprietário | Conta separada, verificação de privilégios e Flyway distinto |
| Certificados sem versão explícita de chave | Rotação transacional mantendo compatibilidade dos registros v1 |
| Metadados de auditoria alteráveis pelo runtime | Triggers append-only e nenhum privilégio TRUNCATE no runtime |
| Evidência XML repetida em novas linhas de auditoria | Novas auditorias guardam metadados; XML fiscal fica no documento próprio |
| Ausência de limitador e circuit breaker | Limites em memória; Resilience4j com retry apenas de GET elegível |
| Possível perda de contexto em conexões reutilizadas | SET LOCAL por transação, rollback/reset e testes de contexto |
| Dependências antigas | Boot 3.5.16, patches de Jackson/Tomcat/PostgreSQL e scanners |

Tokens permanecem na sessão Java, não no navegador. Não se adicionaram password grant, login próprio em produção, microsserviços, Redis ou Kafka. Emissão/cancelamento POST nunca são repetidos automaticamente. Dados XML históricos da auditoria não foram removidos por esta migração; eventual saneamento exige política de retenção e backup.

## Verificações realizadas

- Compilação e empacotamento Maven com Java 21.
- Suíte Java: **137 testes, zero falhas/erros, um teste condicional ignorado** (transferência de banco requer ambiente explícito).
- Novos testes: assinatura/issuer/audience/expiração JWT com JWKS local, roles e negação entre tenants, revogação do último vínculo, contexto do datasource e rollback após falha, rate limiting, produção sem HTTPS e resiliência com POST sem retry e falhas TLS sem repetição.
- Frontend: build Vite e **20 testes Playwright aprovados**, incluindo oito horas de sessão, logout, formulários preservados, procurações, área simplificada e resultados autorizados/incertos simulados.
- Ambiente Docker isolado `fiscal-security-validation`, separado do banco existente: PostgreSQL 16 e Keycloak 26.8.2. Realm importado e aplicação iniciada como `fiscal_app`, com Flyway em `fiscal_migrator`.
- Fluxo real de autenticação no navegador com identidade fictícia, senha e configuração de TOTP: sessão 200, perfil ADMIN, token CSRF presente, nenhum token OAuth na resposta e nenhum cookie acessível por JavaScript.
- Alteração sem CSRF retornou **403**; criação com CSRF retornou **201**; logout retornou **200** e a consulta posterior de sessão retornou **401**.
- Contrato SQL de RLS em PostgreSQL: apenas o escritório ativo visível; INSERT em outro escritório bloqueado; contexto trocado corretamente; transação posterior sem contexto não vê registros. Dados sintéticos desse teste foram revertidos.
- Job `MigrationRunner` executado por PropertiesLauncher: saída 0, 13 migrações validadas, sem iniciar HTTP. Compose de produção confirmado sem `DB_MIGRATION_PASSWORD` no backend e com Flyway desabilitado no runtime.
- PostgreSQL TLS com CA interna: conexão `verify-full` por hostname `postgres`, com `pg_stat_ssl.ssl=true`.
- Arquivos Compose local/produção e JSON dos realms validados. O override de produção não foi publicado nem testado com domínios públicos reais.
- `npm audit --audit-level=high`: nenhuma vulnerabilidade reportada.
- Gitleaks no histórico: seis falsos positivos revisados (parâmetros Java, senhas explicitamente fictícias e variável vazia seguida de configuração). Exceções limitadas a fingerprints em `.gitleaksignore`; nova análise aprovada. Não há exclusão global de arquivos com segredos.

## Dependências e análise de vulnerabilidades

Adicionados Spring OAuth2 Client/Resource Server, AOP, Spring Security Test e Resilience4j 2.2.0. O Resource Server fornece a validação JWT no BFF; a API não passa a aceitar arbitrariamente tokens vindos do navegador.

O Trivy reconheceu 64 componentes no JAR inicial e apontou 14 ocorrências HIGH/CRITICAL pela base utilizada. Foram aplicados patches gratuitos compatíveis: Jackson BOM 2.21.9, Tomcat 10.1.62 e PostgreSQL JDBC 42.7.12. A nova análise do JAR reconheceu os mesmos 64 componentes e reduziu as ocorrências de 14 para **2**, ambas no Spring MVC descritas abaixo. O relatório deve ser reavaliado em cada execução do pipeline.

Dois alertas do componente Spring MVC 6.2.19 exigem atenção:

- [CVE-2026-47884](https://spring.io/security/cve-2026-47884/): exige XsltView com renderização e mapeamento abrangente. O backend deste projeto usa controllers REST, sem XsltView. O fabricante classifica como MEDIUM.
- [CVE-2026-47890](https://spring.io/security/cve-2026-47890/): exige fragmentos de views transmitidos por SSE. Não existem esses recursos no projeto. O fabricante classifica como LOW.

A base do scanner pode classificá-los acima da classificação do fabricante. Eles não foram apagados nem suprimidos do gate do CI. A avaliação atual é de ausência dos pré-requisitos de exploração nesses fluxos, e não de componente corrigido. Os patches 6.2.20 são publicados sob suporte comercial; não foi adicionado repositório pago. A alternativa gratuita é migrar para uma linha Spring Boot 4/Spring 7 corrigida, com validação de migração; não se forçou Spring 7 em Boot 3. Essa atualização de versão principal permanece recomendada antes de considerar o baseline de dependências encerrado.

Referências das ferramentas: [Trivy 0.76.2](https://github.com/aquasecurity/trivy/releases/tag/v0.76.2), [Gitleaks 8.30.1](https://github.com/gitleaks/gitleaks/releases/tag/v8.30.1).

## O que depende de operação/configuração externa

Sem serviços pagos obrigatórios no código. Hospedagem, domínio, backup externo, envio comercial de WhatsApp/e-mail, SMS, WAF/SIEM e secrets gerenciados podem ter custo/conta e não foram contratados. O projeto não requer essas assinaturas para autenticar, autorizar e emitir pela integração fiscal já existente.

Pendências de produção: criar usuários reais e vínculos no Keycloak, configurar domínios/HTTPS, gerar/montar TLS PostgreSQL, fornecer o truststore ICP-Brasil e chaves existentes, testar restauração, instituir retenção e monitoramento e revisar os alertas de dependências. Sessões e limitador em memória suportam uma instância; várias réplicas exigem armazenamento compartilhado. Logs estruturados são locais, sem SIEM externo contratado.

Não há Kafka/outbox/DLQ: o fluxo atual não necessita de broker para o volume informado. Se a emissão for movida para workers, será necessário transportar contexto explicitamente e validar novamente idempotência e isolamento. Não há promessa de processamento assíncrono distribuído nesta entrega.

A auditoria é imutável para o runtime, mas um administrador do banco ainda pode alterá-la. Sem WORM externo, não existe proteção contra um administrador comprometido. RLS foi validado em cenários direcionados; isso não equivale a pentest ou certificação de segurança.

## Execução e arquivos

Instruções completas, variáveis, identidade fictícia e comandos em [DEPLOYMENT.md](../DEPLOYMENT.md) e [AUTHENTICATION.md](../AUTHENTICATION.md). Inventário dos arquivos nesta entrega em [CHANGED-FILES.md](CHANGED-FILES.md).

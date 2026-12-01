# Plano e diagnóstico inicial de segurança

Base analisada: monólito Java 21/Spring Boot 3.3.5, Spring Security, JDBC/Flyway (H2 em testes, PostgreSQL 16 em execução), React 19/MUI 7/Vite 7. Pacotes MVC e DTOs separados. Integração NFS-e por HTTP Java com mTLS A1, XSD/XMLDSig, reserva transacional de DPS, idempotência, consulta e cancelamento. Auditoria V9 e 116 testes Java existentes (um condicional), 20 cenários de navegador.

## Constatações antes das alterações

- Autenticação local por BCrypt e sessão opaca em memória, prazo absoluto de oito horas, CSRF próprio e HTTP Basic. Ainda sem OIDC, MFA, permissões granulares e proteção contra abuso.
- Tenant é o escritório; empresa/emitente usa issuer_id. Clientes vinculados a uma empresa; gestores têm acesso ao escritório. A evolução deve manter ambos os níveis, sem reinterpretar IDs existentes nem apagar vínculos.
- Predicados tenant/issuer, locks, constraints, snapshots e reconciliação já protegem emissões. Não introduzir retry automático de POST fiscal.
- PostgreSQL ainda usa o mesmo usuário para migrations e aplicação; RLS não está habilitado. Auditoria append-only apenas pela aplicação; existem evidências XML/payload em nfse_audit.
- A1 e senha já usam AES-GCM com AAD tenant/documento; chave mestra por ambiente. Falta abstração de segredos, rotação explícita e bloqueio de defaults em produção.
- HTTP fiscal tem HTTPS/mTLS/timeout/limite de resposta; faltam circuit breaker e retry restrito a consultas. Mensagens de transporte ainda podem carregar detalhes de URLs.
- Frontend já centraliza HTTP/sessão e não guarda tokens de autenticação em storage. Formulários fiscais em andamento usam localStorage por pedido funcional anterior: adicionar prazo de retenção e remoção no logout, sem apagar documentos fiscais na base.
- CSP e headers precisam ser aplicados também no proxy; faltam pipeline de segurança e configuração gratuita do IdP.

## Etapas

1. Identidade: Keycloak auto-hospedado, Authorization Code + PKCE no BFF, tokens somente no servidor, CSRF Spring no modo OIDC, sessões de oito horas, logout/refresh/revogação. Manter modo local existente somente para desenvolvimento e testes, impedindo-o na configuração de produção.
2. Autorização: papéis e permissões independentes, associação persistente por escritório/empresa, seleção de empresa validada pelo servidor e verificações na camada de aplicação. Negar vínculos e permissões ausentes.
3. Defesa adicional: RLS PostgreSQL com contexto transacional e usuário sem privilégios; usuários separados para Flyway/aplicação; trilha protegida contra UPDATE/DELETE; limites de requisições/uploads e headers.
4. Integrações/segredos: provedor de segredos por ambiente/arquivos montados, rotação, Resilience4j somente com retry de GET elegível, destinos restritos e logs minimizados. Nenhum protocolo fiscal novo.
5. Frontend, Docker, testes, CI gratuito e documentação dos limites efetivamente verificados. Kafka/Redis e cofres comerciais não são necessários para menos de 20 usuários e uma instância. Não implantar, contratar serviços ou fazer commit/push automaticamente.

## Custo e dependências externas

Keycloak, PostgreSQL, Caddy, ferramentas de testes e scanners escolhidos são executáveis gratuitamente na infraestrutura própria. AWS Secrets Manager, Azure Key Vault, SonarCloud privado, WAF gerenciado, hospedagem/domínio e envio de SMS podem exigir conta/custo: não serão obrigatórios nem contratados. OTP local do Keycloak não requer SMS. Certificado A1 e acesso fiscal oficial continuam sendo fornecidos pelo titular, como no sistema existente.

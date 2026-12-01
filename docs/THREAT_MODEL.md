# Modelo de ameaças

Ativos: XML autorizado, dados de empresas/tomadores, chaves A1, senhas, tokens OIDC, procurações e trilha de emissão. Fronteiras: navegador, proxy, BFF, identidade, banco, serviço fiscal e operador da hospedagem.

| Ameaça | Controle | Limite residual |
|---|---|---|
| Credencial roubada / brute force | MFA TOTP, Keycloak com bloqueio, rate limit | Phishing e recuperação de MFA exigem governança |
| Token roubado por JavaScript | Tokens apenas no servidor, HttpOnly e CSP | XSS ainda pode agir na sessão e ler formulários locais |
| CSRF / fixation / redirect malicioso | Spring CSRF, rotação de sessão, callback fixo | Cookies e HTTPS devem estar corretamente configurados |
| Acesso a outro escritório/empresa | Subject explícito, memberships, serviços, RLS | Admin do banco/owner pode contornar RLS |
| Alteração fiscal pelo cliente | Modelos bloqueados e validação servidor | Contador continua responsável pelos parâmetros |
| Emissão duplicada após timeout | DPS/idempotência, UNKNOWN e consulta | A mesma operação não deve ser recriada manualmente |
| Certificado exposto | AES-GCM, chaves versionadas e acesso restrito | Comprometimento simultâneo de processo e chaves exige revogação |
| SSRF / XML malicioso | Host oficial, sem redirects, XML seguro, limites | Indisponibilidade externa permanece possível |
| Auditoria adulterada | Inserções de metadados, triggers append-only e sem TRUNCATE runtime | Administrador precisa de backup/armazenamento externo confiável |
| Dependência comprometida | Scanners, atualizações e CI | Scanner não garante integridade; revisar versões/digests |
| Negação de serviço | Limites e circuit breaker; GET retry limitado | Uma instância continua ponto único de falha |

Não se usa usuário/empresa de um header arbitrário para autorizar chamadas. IP vindo de X-Forwarded-For não é aceito como confiável sem configuração de infraestrutura. Logs não devem receber senha, token, certificado, XML integral ou corpo completo de requisição. Antes de abrir ao público: validar o fluxo OIDC completo, políticas em PostgreSQL real, restore de backup e TLS nos domínios finais.

# Autenticação e autorização

## Fluxo

1. React consulta `/api/auth/config`; no modo OIDC, redireciona para `/oauth2/authorization/keycloak`.
2. Spring inicia Authorization Code + PKCE S256. Keycloak realiza senha e OTP e retorna ao callback fixo `/login/oauth2/code/keycloak`.
3. Spring troca o código e armazena tokens exclusivamente na sessão Java. O BFF valida o access token e resolve o subject para o usuário local e seus vínculos a cada chamada da API.
4. React obtém `/api/auth/csrf` e envia `X-CSRF-Token` nas alterações. `/api/auth/session` fornece usuário, permissões e validade, sem tokens OAuth.
5. `/api/auth/company` seleciona empresa no servidor após conferir o vínculo; nunca confiar apenas na empresa selecionada no React.
6. POST `/api/auth/logout` revoga tokens, remove a sessão e retorna URL do logout do provedor sem tokens na URL. O navegador deve concluir esse redirecionamento.

Uma conta sem vínculo OIDC explícito não entra. Cadastre o usuário local e a identidade no Keycloak, depois vincule subject e issuer. Para o primeiro administrador, configure `OIDC_BOOTSTRAP_EMAIL` e `OIDC_BOOTSTRAP_SUBJECT` e retire essas variáveis após conferir o vínculo. Não reutilize o usuário fictício em produção.

## Permissões

| Perfil | Capacidade padrão |
|---|---|
| SUPER_ADMIN / ADMIN | Todas as permissões do escritório |
| ACCOUNTANT | Fiscal, configuração, certificados e auditoria; sem administrar usuários |
| OPERATOR | Ler, criar, emitir e baixar |
| VIEWER | Ler e baixar |

Permissões: `fiscal:read`, `fiscal:create`, `fiscal:issue`, `fiscal:cancel`, `fiscal:download`, `certificate:manage`, `company:manage`, `user:manage`, `audit:read`.

`PUT /api/security/users/{id}/membership` recebe role, permissions e issuerId opcional (sem empresa = escritório). `POST /api/security/users/{id}/identity` recebe subject. Ambos exigem `user:manage`. Perfis locais legados são mantidos para compatibilidade da interface; o servidor decide pelas permissões efetivas e pelos vínculos.

## Keycloak

Os realms em `deploy/keycloak` desabilitam auto cadastro, ativam proteção contra força bruta, access token de cinco minutos, sessão de oito horas e OTP obrigatório. O realm de desenvolvimento contém apenas identidade fictícia e exige configurar TOTP no primeiro login. O realm de produção não contém usuários. Administradores devem cadastrar usuários, conferir e-mail e exigir MFA; não habilitar password grant.

Referências: [OAuth/OIDC Keycloak](https://www.keycloak.org/securing-apps/oidc-layers), [clientes autorizados Spring](https://docs.spring.io/spring-security/reference/servlet/oauth2/client/authorized-clients.html), [CSRF Spring](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).

## Chamadas autenticadas pelo navegador

O cookie é administrado pelo navegador; não copie access tokens para o React.

```js
const session = await fetch('/api/auth/session', { credentials: 'same-origin' }).then(r => r.json());
await fetch('/api/auth/company', {
  method: 'POST', credentials: 'same-origin',
  headers: { 'Content-Type': 'application/json', 'X-CSRF-Token': session.csrfToken },
  body: JSON.stringify({ issuerId: 'UUID-de-uma-empresa-autorizada' }),
});
```

Para revogar um vínculo: `DELETE /api/security/users/{id}/membership?issuerId={empresa}`. Sem issuerId, revoga o vínculo do escritório. Requer `user:manage`; alterações passam a valer na próxima requisição autenticada. A revogação do último vínculo também impede a recuperação de privilégios pelo modo legado. Não revogue o último administrador sem preparar outro acesso administrativo.

> Configuração legada. Para novas instalações com OIDC, MFA, RLS e TLS PostgreSQL, use [DEPLOYMENT.md](DEPLOYMENT.md). O compose cloud antigo agora recusa iniciar sem a configuração de segurança de produção.

# Hospedagem com Docker e HTTPS

Esta configuração prepara a aplicação para um servidor Linux com Docker Engine e Docker Compose. Não cria servidor, conta, domínio ou cobrança; nenhum serviço externo é contratado automaticamente. A publicação real depende de escolher a hospedagem e configurar o DNS.

## Arquivos

- `compose.cloud.yaml`: stack independente, com Caddy, frontend/Nginx, backend Java e PostgreSQL.
- `deploy/Caddyfile`: proxy HTTPS com certificado automático e renovação pelo Caddy.
- `.env.cloud.example`: variáveis sem credenciais reais, para copiar como `.env.cloud` no servidor.

Somente o Caddy publica portas no host: 80 e 443 (TCP, e UDP 443 para HTTP/3). Java, frontend/Nginx e PostgreSQL não têm portas publicadas. O backend acessa uma rede interna do banco e a rede de saída necessária às APIs fiscais. Não combine este arquivo com o `compose.yaml` local, que possui seus próprios mapeamentos de portas.

## Pré-requisitos

1. Servidor com Docker e Compose, acesso administrativo e política de atualização/backup definida.
2. Um domínio ou subdomínio com registro A apontando para o IP público do servidor. Se houver AAAA, ele também precisa apontar para um IPv6 funcional nesse servidor.
3. Entrada nas portas 80/443 permitida no firewall; mantenha administração/SSH restrita conforme sua infraestrutura.
4. Saída HTTPS/DNS disponível para obtenção do certificado, APIs fiscais e validação de certificados ICP-Brasil.

O Caddy emite e renova o certificado quando o domínio e as validações de acesso estão corretos. Veja [HTTPS automático](https://caddyserver.com/docs/automatic-https) e [proxy reverso](https://caddyserver.com/docs/quick-starts/reverse-proxy).

## Preparar o servidor

Na raiz do projeto no servidor:

```sh
cp -n .env.cloud.example .env.cloud
chmod 600 .env.cloud
```

Edite `.env.cloud`:

- `SITE_DOMAIN`: somente o domínio, por exemplo `emissor.seudominio.com.br`, sem esquema, porta ou caminho.
- `TLS_EMAIL`: contato para os certificados HTTPS.
- `DB_PASSWORD`: senha própria para esse banco; não use a senha publicada no exemplo local.
- `NFSE_MASTER_KEY`: chave do cofre. Se restaurar certificados já cadastrados, preserve exatamente a chave anterior; não gere outra.
- `NFSE_ICP_TRUSTSTORE_PASSWORD`: senha do truststore com raízes ICP-Brasil confiáveis.
- `APP_TENANT_ID`: preserve o tenant ao migrar uma base existente.
- `APP_ADMIN_EMAIL`, `APP_ADMIN_NAME`, `APP_ADMIN_PASSWORD`: somente se precisar criar o primeiro gestor em banco vazio. Se restaurar usuários existentes, deixe esses campos vazios; eles não redefinem contas já cadastradas.

O Compose define `APP_PUBLIC_URL=https://SITE_DOMAIN` e cookies Secure. A configuração fiscal começa em homologação, mesmo sendo uma hospedagem pública. Publicar o site e habilitar emissão fiscal em produção são ações distintas; o segundo passo usa `NFSE_ENVIRONMENT=PRODUCAO` e `NFSE_PRODUCTION_ENABLED=true`, após conferir credenciais, regras e numeração.

Copie o truststore confiável para `secrets/icp-truststore.p12`. No Linux, o processo do backend usa UID 10001; dê a esse usuário acesso de leitura ao arquivo e de travessia ao diretório. Não torne o cofre ou suas credenciais públicos. Certificados A1 importados ficam criptografados no banco; esta pasta contém o truststore de validação.

O arquivo `.env.cloud` é ignorado pelo Git, e os arquivos `.env*` ficam fora dos contextos de build Docker. Não coloque credenciais reais nos arquivos de exemplo.

## Publicar e conferir

```sh
docker compose --env-file .env.cloud -f compose.cloud.yaml config --quiet
docker compose --env-file .env.cloud -f compose.cloud.yaml up -d --build
docker compose --env-file .env.cloud -f compose.cloud.yaml ps
docker compose --env-file .env.cloud -f compose.cloud.yaml logs --tail=100 caddy backend
```

Acesse `https://SEU_DOMINIO` e entre com o e-mail cadastrado. HTTP deve redirecionar para HTTPS. Não use `docker compose config` sem `--quiet` ao compartilhar a saída: a configuração resolvida pode conter senhas.

Em **Acesso do cliente**, o gestor verá o campo **Link do cliente** e o botão **Copiar link do cliente**. O formato é:

```text
https://SEU_DOMINIO/cliente/UUID_DA_EMPRESA
```

O UUID identifica a empresa, mas não é um segredo nem concede acesso. O link exige o login do cliente vinculado. Uma conta de outra empresa não abre esse formulário, e as permissões fiscais são verificadas novamente no servidor. Não há Magic Link ou token de autenticação nesta entrega.

Em outras hospedagens, configure `APP_PUBLIC_URL` com a origem HTTPS pública do sistema, sem caminho, query ou credenciais, e `APP_COOKIE_SECURE=true`. O frontend e a API precisam ser servidos pela mesma origem ou por um proxy compatível com os cookies e a proteção CSRF atuais.

## Dados existentes e continuidade

Este stack usa o projeto Compose `emissor-fiscal-cloud` e um volume próprio. Ele não copia o banco do computador nem reaproveita implicitamente o volume de desenvolvimento. Antes da publicação, decida entre uma instalação vazia ou uma restauração do PostgreSQL existente; confira os usuários, tenants e os A1 após restaurar. Consulte [backup e restauração](POSTGRESQL.md).

Os volumes `postgres_data`, `caddy_data` e `caddy_config` persistem dados e certificados. Não execute `down -v` para atualizar a aplicação. Proteja backups fora do servidor e guarde a chave mestra separadamente, em local seguro. Um volume persistente não substitui backup.

A sessão atual fica na memória do Java: reiniciar o backend encerra os logins. Este stack usa uma instância de backend. Antes de escalar para múltiplas instâncias ou adotar uma plataforma que reinicia instâncias sob demanda, adapte a persistência de sessões; não presuma que uma sessão de oito horas sobreviverá a essas mudanças.

## Firebase: o que pode ser gratuito

O frontend React compilado pode ser hospedado no Firebase Hosting dentro das cotas gratuitas do plano Spark. Isso não executa o Java nem hospeda o PostgreSQL. Sem backend online, o login e a emissão não funcionam apenas publicando a pasta `frontend/dist`.

Para integrar Firebase Hosting ao backend Java em Cloud Run, é necessário habilitar faturamento (plano Blaze). O Cloud Run tem uma franquia gratuita, mas excedentes e outros recursos podem gerar cobrança. O banco PostgreSQL deve ser contratado/hospedado separadamente; uma oferta de avaliação do Cloud SQL não representa gratuidade permanente.

A arquitetura deste projeto pode usar essa alternativa, mas `compose.cloud.yaml` é destinado a um servidor com Docker, não ao Firebase Hosting. A integração exigiria configuração específica de build/deploy, rewrite da API e persistência de sessão compatível com as instâncias do Cloud Run. Nada disso é publicado automaticamente por este arquivo.

Fontes oficiais: [Hosting com Cloud Run](https://firebase.google.com/docs/hosting/cloud-run), [planos Firebase](https://firebase.google.com/docs/projects/billing/firebase-pricing-plans), [cotas de Hosting](https://firebase.google.com/docs/hosting/usage-quotas-pricing), [preços do Cloud Run](https://cloud.google.com/run/pricing) e [avaliação do Cloud SQL](https://docs.cloud.google.com/sql/docs/postgres/free-trial-instance).

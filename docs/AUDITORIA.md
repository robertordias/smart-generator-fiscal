# Logs operacionais e auditoria

A migração Flyway `V9__Request_and_issuance_audit.sql` acrescenta a trilha de requisições e amplia a auditoria fiscal, em PostgreSQL e H2. Ela é aplicada ao reiniciar o backend atualizado. Os registros existentes são preservados.

## Requisições importantes

O filtro `RequestAuditFilter` registra as operações da API, incluindo login/logout, empresas, tomadores, usuários, importação, configurações fiscais, certificados A1, procurações, emissão, consulta, cancelamento e downloads/exportação XML. Saúde, catálogo de municípios, consultas frequentes de sessão e totalizadores do painel ficam fora da trilha para reduzir ruído.

Cada requisição auditada recebe um UUID gerado pelo servidor no cabeçalho `X-Request-ID`. Esse identificador aparece no log, no evento HTTP e nos eventos fiscais executados durante a requisição. Um identificador enviado pelo cliente não substitui o identificador do servidor.

Exemplo de formato do logger `fiscal.audit`:

```text
event=HTTP_REQUEST requestId=<uuid> actorRef=<hash> tenantId=<uuid> issuerId=<uuid> resourceId=<uuid> method=POST route=/api/nfse/notes/{id}/transmit status=200 durationMs=250
event=NFSE_OPERATION requestId=<uuid> actorRef=<hash> tenantId=<uuid> documentId=<uuid> operation=ISSUE outcome=AUTHORIZED
```

O log operacional contém metadados permitidos: identificadores internos, referência pseudonimizada do usuário, método, template da rota, status, duração, operação e resultado fiscal. O template mantém os nomes dos parâmetros (`{id}`, `{cnpj}`); a URL concreta, query string, corpos, cabeçalhos de autenticação, senhas, arquivo A1, XML e respostas fiscais completas não são enviados ao logger de auditoria. O UUID do recurso criado é capturado no service quando a requisição de criação não tem um ID na URL.

A configuração padrão limita logs detalhados de Spring Web/JDBC/Security e inclui a correlação no padrão de logs. Configurações externas podem sobrescrever níveis; DEBUG/TRACE e registro de corpos/parâmetros devem ser considerados separadamente ao configurar a hospedagem.

## Auditoria persistente

### `security_audit`

Uma linha por requisição auditada:

- Data/hora do banco (`occurred_at`, com fuso), UUID do evento e `request_id`.
- Escritório/tenant, empresa vinculada ao usuário e UUID do recurso, quando disponíveis.
- ID persistente, identidade e perfil do usuário autenticado. Para tentativas sem identidade autenticada, esses campos ficam nulos.
- Método, template da rota, código HTTP, resultado HTTP e duração em milissegundos.

Identidades por e-mail são guardadas na base para identificar o responsável, enquanto os logs usam uma referência pseudonimizada. Não se guardam senhas ou o conteúdo da tentativa de login. O nome de usuário digitado em uma tentativa inválida não é tratado como identidade autenticada.

A persistência HTTP usa uma transação própria (`REQUIRES_NEW`), posterior ao processamento, para registrar também requisições rejeitadas ou cuja operação foi revertida. Se essa gravação falhar, o logger emite `AUDIT_WRITE_FAILED` com o identificador da requisição. Esse caso é uma lacuna explícita na trilha HTTP e não altera uma resposta já processada, como um logout.

`security_audit.outcome=SUCCESS` representa o resultado HTTP. Uma resposta HTTP 200 pode trazer uma emissão pendente ou rejeitada; a autorização fiscal é indicada pelo estado e pelos eventos da NFS-e.

### `nfse_document` e `nfse_audit`

O documento preserva quem criou a DPS e passa a identificar separadamente quem iniciou sua transmissão:

| Campo | Significado |
|---|---|
| `created_at`, `created_by` | Criação da DPS e usuário preparador |
| `first_transmitted_at`, `transmitted_by`, `transmitted_user_id` | Primeira tentativa de transmissão e seu responsável |
| `authorized_at` | Momento em que a autorização oficial foi confirmada e armazenada |

Cada evento de preparação, transmissão, resposta, consulta e cancelamento permanece em `nfse_audit`, com data/hora do banco. Os novos eventos incluem ID e perfil do ator, correlação, empresa, rascunho, ambiente, criação do documento, valor, competência, identidade/série/número DPS, ID do certificado e número oficial, quando disponíveis.

O responsável pela primeira transmissão é preservado nos reenvios. Cada tentativa posterior registra seu próprio ator no histórico. Uma consulta que confirma uma autorização também identifica o usuário que realizou a conciliação, sem substituir quem transmitiu originalmente.

Preparação, início de transmissão e início de cancelamento/reenvio gravam seus eventos na mesma transação local que altera o documento. A chamada externa só começa depois dessa etapa. Se a gravação inicial da auditoria falhar, a transação é revertida e o gateway fiscal não é chamado. Confirmações de autorização/cancelamento e seus eventos também são gravados na mesma transação. Logs de eventos fiscais transacionais são emitidos após o commit.

A transmissão externa não participa da transação do banco. Quando há falha ou resposta incerta, o documento mantém o tratamento de resultado pendente e conciliação, sem presumir autorização ou retransmitir automaticamente.

As colunas antigas `request_xml` e `response_payload` continuam na auditoria fiscal existente, dentro da base e do seu controle de acesso. Elas contêm evidências fiscais e não são incluídas no logger operacional nem no novo relatório HTTP. A aplicação acrescenta eventos; não oferece operação para editar ou apagar a trilha. Isso não impede alterações por administradores do banco ou constitui armazenamento imutável contra intervenção administrativa.

A migração preenche nos eventos antigos alguns metadados comprováveis a partir dos registros existentes. Horários/atores de transmissão não conhecidos e outros metadados históricos não disponíveis ficam nulos.

## Consultar a auditoria de uma nota

Com uma sessão autenticada:

```text
GET /api/nfse/notes/{id}/audit
```

A resposta `NfseAuditResponse` contém os responsáveis, datas, valor, competência, ambiente, situação, série/número e eventos tipados. O controller usa os DTOs de resposta; o service valida o tenant e a empresa antes de consultar a trilha. A leitura ocorre em transação de leitura com isolamento `REPEATABLE_READ`, mantendo a consistência entre cabeçalho e eventos. O relatório não contém certificado, senha, XML ou payload fiscal bruto.

O histórico já usado pela interface continua em `GET /api/nfse/notes/{id}/history`, com os campos anteriores e as mesmas restrições de acesso.

## Operação e testes

Execute `mvn clean verify`. Os testes cobrem correlação HTTP/eventos, identidade persistente dos usuários, criador diferente do emissor, reenvio sem substituir o primeiro responsável, isolamento entre tenants, privacidade dos logs, falha da trilha HTTP e bloqueio do gateway quando a auditoria obrigatória da transmissão ou cancelamento falha.

A transferência administrativa de H2 para PostgreSQL inclui `security_audit` e as novas colunas quando presentes na origem. Backups devem incluir as duas tabelas de auditoria e os documentos correspondentes. A política de acesso, backup e conservação desses registros deve ser configurada na hospedagem utilizada.

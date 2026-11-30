# Área simplificada do cliente

A entrega usa o login por e-mail cadastrado, com sessão absoluta de oito horas. O cliente acessa somente a empresa vinculada à conta e entra diretamente no formulário simplificado. Não há Magic Link nesta etapa. Após a hospedagem e a configuração de `APP_PUBLIC_URL`, o gestor pode copiar o link autenticado de cada empresa em **Acesso do cliente**. O identificador na URL não concede poderes nem substitui o login. Veja [hospedagem com HTTPS](HOSPEDAGEM.md).

## Configuração pelo contador

1. Cadastre a empresa e seus padrões fiscais em **Padrões fiscais**, com códigos, CNAE/NBS, descrição, alíquotas, retenções e vigência.
2. Configure enquadramento, série/numeração, A1 e procuração em **A1 e procurações**. O cadastro local não substitui a autorização oficial.
3. Abra **Acesso do cliente**, selecione a empresa e marque os modelos disponíveis. Defina o desdobramento municipal, município da prestação (vazio usa o prestador), CST de PIS/COFINS quando aplicável e a forma de informar os tributos aproximados.
4. Marque **Autorizar esta empresa a emitir pela área do cliente** e salve. A configuração começa desabilitada; não libera automaticamente outras empresas.
5. Cadastre nome, e-mail e senha inicial do cliente na mesma tela. O servidor atribui o perfil CLIENTE e o vínculo com a empresa; não aceita esses campos livres no cadastro. A senha é gravada como hash BCrypt. Combine um canal de entrega das credenciais; esta tela não envia mensagens.

O e-mail deve ser único; uma tentativa de cadastrar um endereço existente não transfere a conta de empresa ou escritório. A tela permite listar e criar os acessos dessa empresa, sem devolver hashes ou senhas. Edição de contas, recuperação e troca de senha continuam fora desta entrega.

## Experiência do cliente

- Seleciona um tomador salvo ou cadastra outro; o cadastro oferece consulta de CNPJ e preenchimento do endereço para revisão. CPF exige preenchimento manual. Não há consulta automática de dados pessoais por CPF.
- Informa competência, modelo, valor e complemento comercial opcional. Os impostos e códigos não são editáveis.
- Clica em **Revisar nota**. O backend resolve o padrão vigente pela competência, monta o documento, recalcula os valores e grava um snapshot.
- Confere a empresa, o ambiente, os valores e a descrição; clica em **Emitir nota**. O servidor assina com o A1 vinculado e transmite pelo conector nacional existente.
- Acompanha autorização/rejeição/resultado pendente. Após autorização, acessa XML, link oficial do DANFSe e compartilhamento assistido. O cliente não solicita cancelamento; essa operação continua com o contador.

A confirmação distingue homologação de produção. A aplicação não garante autorização em segundos: ela depende do serviço fiscal. Uma DPS preparada ou um resultado incerto não equivale a uma NFS-e autorizada.

## Proteção no backend

- O endpoint simplificado recebe somente competência, nome do modelo, versão da configuração, ID do tomador, valor e complemento. Campos fiscais adicionais são rejeitados pelo contrato JSON.
- O servidor obtém empresa e tenant da conta, seleciona o tomador vinculado, resolve os dados fiscais e constrói itens, bases e retenções. A descrição padrão é preservada com acréscimo identificado do complemento.
- O endpoint geral de rascunhos também proíbe que clientes sobrescrevam alíquotas ou retenções, mesmo enviando uma justificativa.
- Apenas rascunhos registrados pelo fluxo simplificado podem ser preparados e transmitidos pelo cliente. Um ID de rascunho/nota criado pelo fluxo geral não concede essa permissão.
- Preparação e transmissão verificam a autorização sob bloqueio do emitente. Alterar os modelos/autorização incrementa uma versão e invalida revisões anteriores ainda não transmitidas. O cliente deve criar nova revisão; a nota já enviada e o snapshot original não são reescritos.
- O contador pode suspender novas emissões. A consulta de documentos já emitidos permanece disponível para a empresa, respeitando os poderes e a validade da procuração.
- A1, configurações fiscais, procurações, cancelamento e exportação contábil seguem restritos ao gestor. Downloads e consultas permanecem isolados por tenant e emitente.

## Persistência e falhas

As tabelas `client_emission_settings` e `client_emission_draft` são criadas pela migração V8 em PostgreSQL e H2. Configurações e revisões ficam no banco, com versão e rastreamento do usuário criador. A chave de idempotência evita duplicar uma revisão por repetição da mesma requisição; a mesma chave com conteúdo diferente é rejeitada.

O navegador preserva o preenchimento e os identificadores de revisão/emissão por usuário, tenant e empresa. Ao reabrir uma emissão pendente, executa apenas consultas GET. Se a recuperação falhar, bloqueia outra emissão nesse formulário até recuperar a anterior. A transmissão ocorre somente por confirmação explícita; a consulta após falha usa a reconciliação existente. Quando uma retentativa é permitida, reaproveita a mesma DPS, sem reservar outra identidade.

A emissão atual utiliza a chamada síncrona da API nacional e a reconciliação manual existente. Fila persistente, consulta periódica automática, conectores municipais, PDF próprio, mensagens automáticas e contas a receber não fazem parte desta entrega.

## Endpoints

| Método | Caminho | Acesso |
|---|---|---|
| GET / PUT | `/api/issuers/{id}/client-access` | Gestor; configura modelos e autorização |
| GET / POST | `/api/issuers/{id}/client-access/users` | Gestor; lista/cria contas CLIENTE vinculadas |
| GET | `/api/client/setup?competence=AAAA-MM-DD` | Cliente; configuração projetada para sua empresa |
| POST | `/api/client/drafts` | Cliente; revisão protegida, exige Idempotency-Key |
| GET | `/api/client/drafts/{id}` | Cliente; recupera revisão do fluxo simplificado |
| POST | `/api/client/drafts/{id}/prepare` | Cliente; valida permissão e prepara a DPS |
| POST | `/api/nfse/notes/{id}/transmit` | Cliente autorizado para revisão protegida ou gestor |
| POST | `/api/nfse/notes/{id}/query` | Consulta autorizada no escopo da empresa |

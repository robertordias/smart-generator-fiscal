# Arquitetura do frontend React

O frontend foi reorganizado em camadas, com responsabilidades equivalentes ao MVC do backend e adaptadas ao ciclo declarativo do React. Views renderizam; controllers são hooks que coordenam estado e ações; models representam dados e comportamento local. Services cuidam do transporte. Não existem controllers imperativos que manipulam a árvore React.

## Estrutura

```text
frontend/src/
├── app/                  # Composição e entrada autenticada da aplicação
├── views/
│   ├── pages/            # Telas e formulários
│   ├── components/       # Componentes visuais compartilhados
│   └── layout/           # Workspace, menu e rotas com carregamento sob demanda
├── controllers/          # Hooks de tela, autenticação e consultas canceláveis
├── services/             # Casos de acesso à API por domínio e cliente HTTP
├── models/               # User, Session, Company, Recipient, FiscalNote, ResourceQuery, ApiError
│   └── forms/            # Fábricas de estado inicial e constantes dos formulários
├── dtos/
│   ├── requests/         # Contratos de entrada e seleção explícita de campos
│   └── responses/        # Contratos de resposta e mapeamento para models
├── domain/               # Cálculos fiscais e financeiros independentes de React
├── utils/                # Formatação, query strings, armazenamento e downloads
└── styles/               # Tema Material UI e estilos responsivos
```

## Fluxo das camadas

```mermaid
flowchart LR
    V[View React] --> C[Controller hook]
    C --> S[Service de domínio]
    S --> Q[DTO de requisição]
    S --> H[Cliente HTTP]
    H --> API[API Java]
    API --> R[DTO de resposta]
    R --> M[Model]
    M --> C
    C --> V
```

- **Views:** JSX, componentes MUI, navegação visual e ligação de eventos às ações do controller. Não conhecem URLs de endpoints nem executam `fetch`.
- **Controllers:** carregamento, estado do formulário, efeitos, validação de interação, idempotência, revisão e recuperação de emissões. Não importam componentes MUI nem páginas. Não renderizam JSX.
- **Services:** `CompanyService`, `RecipientService`, `FiscalSettingsService`, `DraftService`, `NfseService`, `CredentialService`, `OfficeService`, `ClientAccessService`, `ClientEmissionService`, `MunicipalityService` e `AuthService`. Recebem o cliente HTTP por construtor e podem ser testados sem navegador.
- **DTOs:** representam o contrato HTTP, separado do model usado na interface. Factories selecionam campos aceitos e preservam strings decimais e campos fiscais avançados já suportados. Os contratos JSDoc oferecem documentação e assistência no editor; não substituem validação do servidor.
- **Models:** fornecem comportamento local, como permissões apresentadas, prazo absoluto da sessão, busca de empresas e estado de uma nota. Os objetos principais são congelados para evitar alterações acidentais; não se promete congelamento profundo de todo snapshot fiscal.
- **Domain:** cálculos usam inteiros `BigInt` e strings decimais. Não depende de React, HTTP, MUI ou armazenamento.
- **Contexts:** distribuem autenticação, serviços autenticados e empresa ativa; a lógica correspondente fica nos controllers.

`BaseService` concentra a criação de consultas, e `createServices` faz a composição das dependências. Cada domínio conserva suas rotas e métodos explícitos; não há um serviço genérico que receba uma URL arbitrária da tela.

## Consultas e concorrência

Um método como `companies.listQuery()` devolve uma `ResourceQuery`: chave estável e função de leitura. `useResource` cancela a consulta anterior com `AbortController`, ignora resultados obsoletos e controla carregamento, erro e recarga. A chave determina quando recarregar, evitando que uma nova função criada durante o render cause um ciclo de requisições.

Mutations são métodos separados. Criar rascunho, emitir e cancelar não são executados por um efeito de carregamento e não recebem retry automático. O controller conserva a chave de idempotência e a referência da DPS até a reconciliação. As permissões e a situação fiscal continuam sendo verificadas no Java; getters do model não autorizam operações.

## Autenticação e segurança preservadas

O cliente HTTP mantém cookies de mesma origem, CSRF, tratamento de 401/403, respostas binárias, multipart e cancelamento de consultas. A sessão e as permissões são mapeadas explicitamente: tokens OAuth adicionais não são encaminhados ao model da UI nem gravados no navegador.

A mudança da empresa ativa continua passando pelo backend no modo OIDC. A navegação para configurações aguarda essa mudança, evitando abrir a empresa anterior enquanto a seleção ainda está pendente.

As chaves existentes do localStorage foram preservadas. Formulários em andamento continuam disponíveis após a reorganização, com a mesma retenção de 24 horas e preservação da referência de operações pendentes. O logout remove dados fiscais locais conhecidos sem apagar dados de outros aplicativos.

## Como acrescentar um recurso

1. Descreva os campos de requisição/resposta em `dtos` e faça o mapper quando necessário.
2. Implemente a operação no service do domínio. Para leitura reativa, forneça uma `ResourceQuery`.
3. Implemente um hook controller com estado e ações da funcionalidade.
4. Conecte a view ao hook. Mantenha detalhes HTTP fora do JSX.
5. Teste o contrato com transporte injetado e cubra o fluxo no navegador quando houver mudança de comportamento.

Evite criar subclasses apenas para espelhar as classes Java. No React, hooks e funções puras são preferidos para estado e composição; classes são usadas onde há uma entidade ou serviço com responsabilidade clara.

## Validação

```sh
cd frontend
npm ci
npm test
npm run build
npm run test:e2e
```

Os testes unitários usam `node:test`, sem bibliotecas adicionais. Cobrem contratos, precisão monetária, operações incertas, idempotência, CSRF/cookies, abort, multipart, permissões e fronteiras entre camadas. O pipeline executa essa suíte antes do build.

Playwright continua usando backend e banco isolados e operações fiscais simuladas. A suíte verifica login/logout, cadastros, importação/correção, modelos protegidos, valores da nota e recuperação sem transmissão automática. A reorganização não altera endpoints Java nem migrações.

As rotas usam `React.lazy` e `Suspense`. No build verificado, o JavaScript principal passou de aproximadamente 803 kB para 549 kB antes de gzip; as telas passam a ser baixadas conforme a navegação. O tamanho total continua sujeito às dependências e aos recursos usados.

Validação desta reorganização: 25 testes unitários, build de produção e 20 cenários Playwright. O backend Java e os contratos de endpoints permanecem sem alterações.

# Testes do backend

O projeto usa **JUnit Jupiter (JUnit 5)** para executar testes e **Mockito** para simular dependências nos testes unitários. Ambos já são fornecidos por `spring-boot-starter-test`.

## Executar separadamente

Na raiz do projeto, com Java 21+ e Maven:

```sh
# Unitários, sem Spring Boot, banco ou comunicação fiscal externa
mvn -Punit test

# Integração, com Spring Boot e banco H2 de teste por padrão
mvn -Pintegration test

# Todas as categorias, seguidas da geração do JAR
mvn clean verify

# Uma classe unitária específica
mvn -Punit -Dtest=DraftServiceTest test
```

O Surefire seleciona categorias pelas tags JUnit `unit` e `integration`. Sem perfil, executa ambas. Os relatórios ficam em `target/surefire-reports/`. O perfil seleciona testes; ele não muda o ambiente de emissão da aplicação.

## Organização e responsabilidades

```text
src/test/java/br/com/fiscal/
├── unit/
│   ├── service/
│   │   ├── AuthServiceTest.java
│   │   ├── UserServiceTest.java
│   │   ├── IssuerServiceTest.java
│   │   ├── FiscalDefaultsServiceTest.java
│   │   ├── DraftServiceTest.java
│   │   └── RecipientServiceTest.java
│   ├── controller/FiscalControllerTest.java
│   └── support/Fixtures.java
├── ArchitectureTest.java
├── DtoContractTest.java
├── ... outros testes de regras e validações
└── ... testes de integração existentes
```

Os testes de integração existentes conservam seus caminhos e recebem `@Tag("integration")`: `AuthApiTest`, `FiscalApiTest`, `IssuerCsvImportTest`, `NfseIntegrationTest` e `DatabaseTransferTest`. Os demais testes existentes de domínio, contratos, arquitetura, certificados e configuração recebem `@Tag("unit")`. Os novos testes com Mockito ficam no pacote `br.com.fiscal.unit`, separados por camada.

Os testes dos services usam `@ExtendWith(MockitoExtension.class)`, `@Mock` e, quando apropriado, `@InjectMocks`. Repositórios, colaboradores e autenticação são simulados; records e objetos de valor são reais. Mockito mantém a verificação estrita dos stubs. A configuração `mock-maker-subclass` dispensa anexar um agente à JVM; esses testes não simulam classes finais nem métodos estáticos.

Os testes do controller usam Mockito e `MockMvcBuilders.standaloneSetup`, com o tratamento de erros real e um principal autenticado de teste. Isso verifica binding HTTP, validação dos DTOs, conversão de respostas e códigos HTTP, sem carregar a aplicação Spring Boot. A autenticação por cookie, os filtros de segurança e as transações reais continuam cobertos pelos testes de integração.

## Regras cobertas pelos novos testes

- Login: normalização do e-mail, rotação da sessão somente após autenticação bem-sucedida e revogação da sessão indicada no logout.
- Usuários: ausência de usuário ativo, criação inicial com hash e preservação de contas existentes; limites da senha em caracteres e bytes UTF-8.
- Empresas: isolamento da empresa vinculada ao cliente e uso do tenant autenticado nas consultas.
- Padrões fiscais: criação/edição com versão, NBS preservado, conflito por versão desatualizada, competência e variante corretas, bloqueio do cliente.
- Rascunhos: preenchimento pelo padrão do emitente, snapshot preservado, idempotência, conflito por conteúdo diferente, justificativa de alteração e proteção dos impostos contra edição pelo cliente.
- Tomadores: CPF/CNPJ inválido, edição de cadastro compartilhado, vínculo repetido e bloqueio de vínculo sem autorização sobre o prestador.
- HTTP: resposta de criação, erro de validação por campo, conflito sem detalhes SQL e status de recurso não encontrado.

Mocks não demonstram rollback, concorrência no banco ou aceitação pelo Fisco. Essas verificações pertencem às suítes de integração e à homologação fiscal. A suíte existente usa gateway fiscal de teste; nenhum desses comandos autoriza ou transmite notas reais por si só.

Para executar os testes de banco no PostgreSQL, consulte [PostgreSQL](POSTGRESQL.md). O teste de transferência é ignorado quando suas variáveis de ambiente específicas não estão configuradas. Os testes de navegador permanecem separados, em `frontend/tests/`, com execução descrita no [guia do frontend](../frontend/README.md).

## Auditoria e logs

`unit/security/RequestAuditFilterTest` verifica a correlação, limpeza do MDC, captura do recurso e exclusão de dados sensíveis dos logs. `unit/service/NfseAuditFailureTest` verifica rollback e ausência de chamadas externas quando não é possível gravar o início obrigatório da transmissão/cancelamento. Os testes de integração de autenticação e NFS-e validam a persistência da trilha, usuários, horários, reenvios, relatório e isolamento. Consulte [Auditoria](AUDITORIA.md).

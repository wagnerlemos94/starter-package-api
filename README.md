# Starter Package API

API REST de referência para autenticação, usuários, perfis, recursos e permissões. O projeto usa Java 21, Spring Boot 3.5, Spring Security, JWT, PostgreSQL, Flyway e a biblioteca `crud-core`.

Repositórios relacionados:

- API: https://github.com/wagnerlemos94/starter-package-api
- Aplicação web consumidora: https://github.com/wagnerlemos94/starter-package-app

## Visão geral

A API roda por padrão em `http://localhost:8085/api`.

O endpoint de login é público. Todos os endpoints de negócio exigem um JWT no cabeçalho `Authorization` e uma permissão compatível com a operação.

| Domínio | Caminho | Chave de autorização |
|---|---|---|
| Usuários | `/usuario` | `USUARIO` |
| Perfis | `/perfil` | `PERFIL` |
| Recursos | `/recurso` | `RECURSO` |
| Permissões | `/permissao` | `PERMISSOES` |

Cada chave é combinada com uma operação: `VIEW`, `CREATE`, `UPDATE` ou `DELETE`. Por exemplo, listar usuários exige `USUARIO:VIEW`.

## Requisitos

- Java 21
- PostgreSQL
- Maven, ou o Maven Wrapper incluído
- Credenciais do GitHub Packages com acesso a `br.com.digidata:crud-core:2.0.0`

Configure as credenciais usadas por `settings.xml`:

```powershell
$env:GITHUB_USERNAME = "seu-usuario"
$env:GITHUB_TOKEN = "seu-token"
```

## Configuração

Use `.env.example` para o perfil `dev` e `.env.production.example` como referência para `prod`. O Spring Boot recebe as variáveis do processo. Configure-as na IDE, no serviço de hospedagem ou com `docker run --env-file` e o arquivo preenchido. Copiar um arquivo para a pasta da API, por si só, não carrega as variáveis. Defina explicitamente o perfil e use um banco separado em cada ambiente. Em produção, mantenha o Swagger desabilitado e restrinja CORS às origens da aplicação.

| Variável | Obrigatória | Descrição | Exemplo |
|---|---:|---|---|
| `DB_URL` | Sim | Host, porta e banco PostgreSQL, sem o prefixo JDBC | `localhost:5432/starter_package` |
| `DB_USER` | Sim | Usuário do banco | `postgres` |
| `DB_PASS` | Sim | Senha do banco | `postgres` |
| `FLYWAY_USER` | No perfil `prod` | Usuário exclusivo para DDL/migrations | `starter_package_migrator` |
| `FLYWAY_PASSWORD` | No perfil `prod` | Senha do usuário de migrations | Configurar como segredo |
| `DB_SCHEMA` | Não | Schema próprio da aplicação; padrão `starter_package` | `starter_package` |
| `FLYWAY` | Sim | Ativa as migrations | `true` |
| `JWT_SECRET` | Sim | Segredo HMAC forte, com pelo menos 32 bytes | `uma-chave-longa-com-32-bytes-ou-mais` |
| `JWT_EXPIRATION` | Não | Expiração configurada em milissegundos; padrão `86400000` | `86400000` |
| `CORS_ALLOWED_ORIGINS` | Não | Origens autorizadas, separadas por vírgula | `http://localhost:3000,https://app.exemplo.com` |

O valor de `JWT_EXPIRATION` controla a validade efetiva do claim `exp` do JWT e também é retornado no login.

No perfil `prod`, `application-prod.yml` exige credenciais próprias de migrations. Configure `FLYWAY_USER` e `FLYWAY_PASSWORD` no ambiente de execução, inclusive ao usar a imagem Docker (perfil padrão `prod`). Em desenvolvimento, o Flyway continua usando `DB_USER`/`DB_PASS`. Caso uma pipeline aplique migrations e a API inicie com `FLYWAY=false`, não é necessário fornecer credenciais de migrations ao processo da API.

O migrator deve poder criar o schema e suas tabelas. Provisione o usuário de runtime com `USAGE` no schema e as permissões necessárias nas tabelas/sequências existentes e futuras, sem conceder DDL. Configure os privilégios padrão para a role que efetivamente cria os objetos. Se o banco já existe, confira proprietário, grants e histórico Flyway antes de separar as roles; esta alteração não aplica grants nem transfere dados automaticamente.

Exemplo para desenvolvimento no PowerShell:

```powershell
$env:DB_URL = "localhost:5432/starter_package"
$env:DB_USER = "postgres"
$env:DB_PASS = "postgres"
$env:FLYWAY = "true"
$env:JWT_SECRET = "substitua-por-uma-chave-segura-de-32-bytes"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:3000,http://localhost:5173"
.\mvnw.cmd spring-boot:run --settings settings.xml
```

Informe em `CORS_ALLOWED_ORIGINS` somente as origens confiáveis que acessarão a API pelo navegador. Separe múltiplas origens por vírgula e não inclua caminhos, por exemplo: `https://app.exemplo.com`, e não `https://app.exemplo.com/login`.

As migrations criam o esquema, o perfil administrador, os quatro recursos e as permissões CRUD. Por padrão, o starter não cria usuário inicial nem fornece senha padrão.

### Schema próprio

O schema padrão é `starter_package`. Configure `DB_SCHEMA` para outro nome (prefira letras minúsculas, números e sublinhado). Hikari, Hibernate e Flyway usam esse mesmo nome; o Flyway cria o schema e mantém `flyway_schema_history` nele quando `FLYWAY=true`. O usuário do banco precisa de permissão para criar o schema, ou um administrador deve criá-lo previamente com o usuário da aplicação como proprietário. Com Flyway desativado, o schema e suas tabelas precisam estar provisionados.

Schemas novos usam `db/project-migration/V1__inicializar_schema_projeto.sql`, que contém tabelas, relacionamentos, permissões e o recurso DASHBOARD. Adicione as próximas migrations nesse diretório, a partir de V2. As migrations antigas em `db/migration` são preservadas como referência de instalações anteriores e não são executadas na configuração atual.

Se já existem dados em `public`, esta configuração não os transfere: o novo schema começa vazio de usuários. Antes de atualizar uma instalação existente, faça backup e planeje a transferência das tabelas e dos dados, verificando o histórico Flyway. O histórico V1–V8 antigo não corresponde à nova V1 consolidada; não copie `flyway_schema_history` nem use `repair`/baseline automático para contornar essa diferença. Não inicie a aplicação sobre dados transferidos sem reconciliar e testar as migrations desse ambiente.

### Primeiro administrador

Defina `ADMIN_BOOTSTRAP_ENABLED=true`, `ADMIN_CPF` (11 dígitos, com ou sem máscara) e `ADMIN_SENHA` (mínimo de 8 caracteres, máximo de 72 bytes em UTF-8). `ADMIN_NOME` é opcional e assume `Administrador`. Use dados próprios apenas no ambiente do servidor. Nunca envie essas variáveis ao aplicativo mobile ou ao navegador.

A criação é desativada por padrão. O processo bloqueia gravações na tabela `usuario` durante a verificação e só insere a primeira conta se a tabela estiver vazia, inclusive sem usuários inativos. O perfil `ADMIN` precisa estar ativo. A senha é gravada com BCrypt. Se já existir uma conta, as credenciais são ignoradas. Para uma tabela vazia, configuração inválida ou perfil indisponível interrompem a operação.

Configure as variáveis no processo Java (por exemplo, na configuração de execução da IDE). O Spring Boot não carrega o arquivo `.env` automaticamente. Inicie a API com as migrations aplicadas ou com `FLYWAY=true` para aplicá-las na inicialização. A criação ocorre na inicialização do servidor, dentro de uma transação no schema configurado. Após confirmar o login, retire as variáveis `ADMIN_*` e reinicie a API.

## Autenticação

### Sessões renováveis

As rotas abaixo recebem JSON e são relativas à base da API. Use HTTPS e nunca registre os tokens nos logs.

- `POST /auth/login` recebe `cpf` e `password`. Retorna `token`, `username`, `nome`, `resource`, `expiresInToken` em milissegundos e `refreshToken`. O contrato é o mesmo para web e mobile.
- `POST /auth/refresh` recebe apenas `refreshToken`, sem cabeçalho Bearer. Retorna `token`, `username`, `expiresInToken` e `refreshToken` e substitui as duas credenciais em uma única atualização. A reutilização da credencial anterior retorna 401.
- `POST /auth/logout` recebe `refreshToken` e responde 204, inclusive quando a sessão já foi removida. A revogação vale para a sessão daquele aparelho.

O banco mantém o hash SHA-256 do token de renovação aleatório, a identificação da sessão e da conta e o vencimento absoluto de 30 dias. O servidor consulta a sessão ao validar o JWT. A renovação exige usuário e perfil ativos. Um novo login limpa os registros vencidos.

Aplique a migration Flyway `V2__mobile_session.sql` antes de usar o login compartilhado. Em produção, confira se o usuário da aplicação tem acesso à nova tabela.

### Login

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{
  "cpf": "00000000000",
  "password": "sua-senha"
}
```

Resposta `200 OK`:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "<token de renovação>",
  "expiresInToken": 86400000,
  "nome": "Nome do usuário",
  "username": "00000000000",
  "resource": {
    "USUARIO": ["VIEW", "CREATE", "UPDATE", "DELETE"],
    "PERFIL": ["VIEW"]
  }
}
```

`expiresInToken` informa, em milissegundos, o mesmo período configurado em `JWT_EXPIRATION`. A data absoluta de expiração também está no claim `exp` do JWT.

Credenciais inválidas retornam `401 Unauthorized`:

```json
{
  "timestamp": "2026-08-31T12:00:00",
  "status": 401,
  "error": "UNAUTHORIZED",
  "message": "Usuário ou senha inválidos.",
  "path": "/api/auth/login",
  "details": []
}
```

### Usar o token

Envie o token em todas as rotas protegidas:

```http
Authorization: Bearer <token>
```

```bash
curl http://localhost:8085/api/usuario \
  -H "Authorization: Bearer SEU_TOKEN"
```

### Obter o usuário autenticado

Services e outros componentes podem receber `UsuarioAutenticado` por injeção de dependência. O componente não armazena estado; ele consulta o `SecurityContext` da requisição atual.

```java
@Service
@RequiredArgsConstructor
public class PedidoService {

    private final UsuarioAutenticado usuarioAutenticado;

    public void criarPedido() {
        UUID usuarioId = usuarioAutenticado.getId();
        Usuario usuario = usuarioAutenticado.get();
    }
}
```

Os métodos disponíveis são `get()`, `getId()` e `getCpf()`. Quando não existir um `Usuario` autenticado, o componente lança `AccessDeniedException`.

Os relacionamentos JPA são carregados sob demanda (`LAZY`) para evitar que consultas simples tragam automaticamente todo o grafo de perfil, recursos e permissões. O Open Session in View está desativado; os services inicializam dentro de transações somente os relacionamentos necessários para autenticação e conversão dos DTOs.

## Contrato CRUD

Os quatro recursos seguem o mesmo conjunto de rotas, fornecido por `crud-core`:

| Método | Caminho | Ação | Permissão | Resposta esperada |
|---|---|---|---|---|
| `GET` | `/{recurso}` | Lista registros | `VIEW` | `200` com página de registros |
| `GET` | `/{recurso}/{id}` | Busca por UUID | `VIEW` | `200` com objeto |
| `POST` | `/{recurso}` | Cria registro | `CREATE` | Objeto criado |
| `PUT` | `/{recurso}/{id}` | Atualiza registro | `UPDATE` | Objeto atualizado |
| `DELETE` | `/{recurso}/{id}` | Exclui registro | `DELETE` | Corpo vazio ou resposta da biblioteca |

`{id}` é sempre um UUID. Um registro inexistente produz `404`; falta de permissão produz `403`.

## Paginação das listagens

As consultas `GET /usuario`, `/perfil`, `/recurso` e `/permissao` retornam `PageResponse`, fornecido por `crud-core` 2.0.0. A página começa em zero; envie `page` e `size` na query string:

```http
GET /api/usuario?page=0&size=20
Authorization: Bearer <token>
```

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0
}
```

`content` contém os DTOs da página; `totalElements` e `totalPages` descrevem a consulta completa. O tamanho máximo aceito pela biblioteca é 100 registros. A listagem verifica a permissão `VIEW` em `BaseCrudController.list(Pageable)` antes de consultar os dados. Os services de usuários e perfis inicializam os relacionamentos necessários dentro da transação para converter os DTOs.

## Usuários

Base: `/api/usuario`

Payload de criação e atualização:

```json
{
  "cpf": "00000000000",
  "nome": "Maria da Silva",
  "perfilId": "a747e317-12b2-4e97-82ac-d583ea704141",
  "senha": "senha-segura",
  "ativo": true
}
```

Resposta:

```json
{
  "id": "9c95cb22-cc70-48ef-ad47-9fd68d635ad8",
  "cpf": "00000000000",
  "nome": "Maria da Silva",
  "ativo": true,
  "perfil": "ADMIN",
  "perfilId": "a747e317-12b2-4e97-82ac-d583ea704141"
}
```

Na criação, `senha` é obrigatório e deve possuir entre 8 e 72 caracteres. Na atualização, o campo pode ser omitido para manter a senha atual. A API armazena apenas o hash BCrypt e nunca devolve a senha na resposta.

A migration histórica `V7__renomear_colunas_usuario.sql` renomeia `name`, `password`, `active` e `profile_id` para `nome`, `senha`, `ativo` e `perfil_id`. Schemas novos já recebem esse contrato pela V1 de `db/project-migration`. O endpoint `/auth/login` continua recebendo `password`.

## Dashboard

`GET /api/dashboard` exige JWT válido e a permissão `DASHBOARD:VIEW`. Retorna uma lista de resumos de usuários e perfis com `nome`, `descricao`, `total`, `ativos` e `inativos`. As contagens representam o status dos cadastros, não logins recentes. Quando não há registros, os totais são zero.

A migration histórica V8 cadastra o recurso `DASHBOARD`; a V1 de schemas novos também o inclui. Vincule a permissão `VIEW` desse recurso aos perfis autorizados pela administração de perfis; depois faça login novamente para atualizar as permissões da sessão do frontend. As migrations não concedem essa permissão automaticamente.

## Edição da própria conta

`GET /api/usuario/me` consulta a conta autenticada e `PUT /api/usuario/me` atualiza seu nome e, opcionalmente, sua senha. Ambos exigem JWT válido, sem exigir permissões administrativas `USUARIO:VIEW` ou `USUARIO:UPDATE`. O ID da conta vem de `UsuarioAutenticado`, nunca do payload ou da URL.

```json
{
  "nome": "Maria da Silva",
  "senha": "nova-senha-segura",
  "senhaAtual": "senha-atual"
}
```

Para atualizar somente o nome, omita `senha` e `senhaAtual`. Para trocar a senha, informe uma nova senha entre 8 e 72 caracteres e a senha atual correta; senha atual inválida retorna `400`. A resposta usa o mesmo DTO de usuário, sem senhas.

CPF, perfil e status não são alteráveis por esses endpoints. A edição administrativa por UUID continua sujeita às permissões CRUD existentes.

## Perfis

Base: `/api/perfil`

`perfilRecurso` é um mapa em que a chave é o UUID do recurso e o valor é a lista de UUIDs das permissões concedidas.

Somente recursos com pelo menos uma permissão são vinculados ao perfil. Uma lista vazia ou nula de permissões não cria o vínculo; na atualização, remove um vínculo existente com aquele recurso. Vínculos vazios já gravados são removidos quando o perfil é salvo novamente.

Na criação e atualização, a API carrega recursos e permissões pelo banco antes de associá-los ao perfil. IDs inexistentes, recursos ou permissões inativos e valores duplicados são rejeitados. Uma lista ausente é tratada como vazia; na atualização isso remove as associações que não foram enviadas. A chave do perfil é definida na criação.

```json
{
  "nome": "GESTOR",
  "descricao": "Perfil de gestão",
  "ativo": true,
  "perfilRecurso": {
    "f66f9494-0f1d-460d-a29c-288b99a5ca44": [
      "948ee5dc-e134-44df-a0a6-cc5e02524e18",
      "bf29ea49-b5d5-4f10-8ce7-bd01aa32172b"
    ]
  }
}
```

Resposta resumida:

```json
{
  "id": "6bdb7d67-09cc-4ab3-9f50-307474a790f7",
  "nome": "GESTOR",
  "chave": "GESTOR",
  "descricao": "Perfil de gestão",
  "ativo": true,
  "perfilRecursoResponse": [
    {
      "id": "52e94585-ae4d-4593-b01e-a72efea7a34a",
      "recursoId": "f66f9494-0f1d-460d-a29c-288b99a5ca44",
      "recurso": "Usuario",
      "permissoes": [
        {
          "id": "948ee5dc-e134-44df-a0a6-cc5e02524e18",
          "nome": "Visualizar",
          "chave": "VIEW",
          "descricao": "Permite visualizar o recurso",
          "ativo": true
        }
      ]
    }
  ]
}
```

A chave do perfil é derivada de `nome.toUpperCase()`.

## Recursos

Base: `/api/recurso`

```json
{
  "nome": "Relatorio",
  "descricao": "Acesso aos relatórios",
  "ativo": true
}
```

```json
{
  "id": "fb21b3f8-025b-47a5-bec3-f125db31de76",
  "nome": "Relatorio",
  "chave": "RELATORIO",
  "descricao": "Acesso aos relatórios",
  "ativo": true
}
```

A chave do recurso é derivada de `nome.toUpperCase()`.

## Permissões

Base: `/api/permissao`

```json
{
  "nome": "Exportar",
  "chave": "EXPORT",
  "descricao": "Permite exportar dados",
  "ativo": true
}
```

```json
{
  "id": "6ecbf674-e97c-4102-8d96-c349dd5df03b",
  "nome": "Exportar",
  "chave": "EXPORT",
  "descricao": "Permite exportar dados",
  "ativo": true
}
```

O frontend atual usa apenas `GET /permissao` e `GET /permissao/{id}`, embora a API exponha o contrato CRUD completo.

## Erros

```json
{
  "timestamp": "2026-08-31T12:00:00",
  "status": 403,
  "error": "FORBIDDEN",
  "message": "Usuário não tem permissão para acessar essa funcinalidade.",
  "path": "/api/usuario",
  "details": ["Usuário não possui a permissão: USUARIO:VIEW"]
}
```

| Status | Situação |
|---:|---|
| `400` | Validação ou regra de negócio inválida |
| `401` | Login inválido ou token ausente, inválido ou expirado |
| `403` | Usuário autenticado sem a permissão necessária |
| `404` | Registro não encontrado |
| `500` | Erro não tratado |

## Integração com o frontend

No `starter-package-app`, configure:

```env
INTERNAL_API_URL=http://localhost:8085/api
```

O app mantém o JWT como `accessToken` na sessão do NextAuth e o envia como Bearer token, sem duplicá-lo no `localStorage`. O login converte o campo de formulário `senha` para `password`, como esperado pela API.

## Regras de arquitetura

O projeto usa ArchUnit para verificar automaticamente a separação entre controllers e services. As regras estão em `src/test/java/br/com/digidatasistemas/starterPackage/ArchitectureTest.java` e são executadas junto com os demais testes.

As seguintes regras são obrigatórias:

- Toda classe dentro de `service.implement` deve implementar pelo menos uma interface, própria do projeto ou fornecida por uma biblioteca.
- Controllers não podem depender diretamente de classes localizadas em `service.implement`; a injeção deve usar uma interface.

Além do teste, o perfil `dev` executa `ArchitectureStartupValidator` automaticamente durante a inicialização do Spring. O validador examina todas as classes nos pacotes de controller e implementação de service, mesmo que elas ainda não tenham uma anotação do Spring. Se alguma regra for violada, a aplicação encerra antes de ficar disponível, inclusive quando for iniciada diretamente pelo botão **Run** da IDE.

O perfil padrão da aplicação é `dev`. Em produção, defina explicitamente:

```env
SPRING_PROFILES_ACTIVE=prod
```

O validador de inicialização não é ativado no perfil `prod`; as mesmas regras continuam protegidas pelos testes do ArchUnit durante o build.

Exemplo permitido:

```java
public UsuarioController(IUsuarioService<Usuario> service) {
    this.service = service;
}
```

Exemplo bloqueado pelo ArchUnit:

```java
public UsuarioController(UsuarioService service) {
    this.service = service;
}
```

Execute apenas as verificações arquiteturais no PowerShell:

```powershell
.\mvnw.cmd -Dtest=ArchitectureTest test --settings settings.xml
```

No Git Bash ou Linux:

```bash
./mvnw -Dtest=ArchitectureTest test --settings settings.xml
```

Para executar todos os testes:

```powershell
.\mvnw.cmd test --settings settings.xml
```

O JaCoCo gera o relatório de cobertura em `target/site/jacoco/index.html`. Para executar os testes e também validar os limites mínimos de cobertura:

```powershell
.\mvnw.cmd verify --settings settings.xml
```

O build falha quando a cobertura total ficar abaixo de **85% das linhas** ou **75% dos branches**. Assim, novos códigos sem testes não reduzem silenciosamente a cobertura do projeto.

Para executar somente a suíte de integração da segurança e do contrato HTTP:

```powershell
.\mvnw.cmd -Dtest=SecurityApiIntegrationTest test --settings settings.xml
```

Essa suíte utiliza `MockMvc`, a configuração real do Spring Security e serviços simulados. Ela não acessa o PostgreSQL e define o perfil `test` apenas dentro do próprio teste.

O Maven precisa das variáveis `GITHUB_USERNAME` e `GITHUB_TOKEN` para baixar a dependência privada `crud-core` do GitHub Packages. Sem credenciais válidas, a compilação termina com `401 Unauthorized` antes de executar o ArchUnit.

## Docker

```bash
docker build \
  --secret id=github_username,env=GITHUB_USERNAME \
  --secret id=github_token,env=GITHUB_TOKEN \
  -t starter-package-api .
```

```bash
docker run --rm -p 8085:8085 \
  -e DB_URL=host.docker.internal:5432/starter_package \
  -e DB_USER=postgres \
  -e DB_PASS=postgres \
  -e FLYWAY=true \
  -e FLYWAY_USER \
  -e FLYWAY_PASSWORD \
  -e JWT_SECRET=uma-chave-longa-com-32-bytes-ou-mais \
  -e CORS_ALLOWED_ORIGINS=https://app.exemplo.com \
  starter-package-api
```

O Dockerfile executa `clean verify` (testes e cobertura) antes de gerar a imagem. BuildKit injeta as credenciais de GitHub Packages somente durante o build. A imagem final usa Java 21 JRE, usuário `app` sem privilégios e perfil `prod`. Configure as variáveis de banco, Flyway, JWT e CORS na execução; segredos e `.env` não são incluídos no contexto Docker.

## Padrões de desenvolvimento incorporados

Endpoints próprios usam `@PreAuthorize`; `/usuario/me` exige sessão válida sem permissão administrativa. Proxies de classe preservam esses endpoints e o CRUD herdado. O controller base resolve a classe original para consultar `@RecursoPermissao`.

JSON malformado e parâmetros com tipos inválidos retornam `400`; método HTTP não suportado retorna `405`; upload acima do limite multipart configurado retorna `413`. Essas respostas preservam `ErrorResponse`, incluindo `errorId`. A mensagem de upload não fixa um tamanho, pois o limite pertence à configuração de cada produto. Mensagens de validação e diagnóstico são centralizadas em `MessageConstants`.

Os services acessam seus repositórios e colaboram com outros domínios pelas interfaces de service. Para orientações sobre schemas, auditoria, arquivos, consultas e integrações externas, consulte [padrões reutilizáveis](../docs/padroes-reutilizaveis.md).

## Swagger e OpenAPI

Com a aplicação em execução, a documentação interativa fica disponível em:

- Swagger UI: http://localhost:8085/api/swagger-ui.html
- OpenAPI JSON: http://localhost:8085/api/v3/api-docs
- OpenAPI YAML: http://localhost:8085/api/v3/api-docs.yaml

Para testar endpoints protegidos no Swagger UI:

1. Execute `POST /auth/login`.
2. Copie o valor de `token` da resposta.
3. Clique em **Authorize**.
4. Informe apenas o token; o Swagger adiciona o prefixo `Bearer` automaticamente.

O login e os arquivos da documentação são públicos. Os endpoints CRUD continuam protegidos pelo JWT e pelas permissões da aplicação.

## Contrato de erros

Todos os erros da API, inclusive falhas do filtro JWT, seguem o mesmo formato:

```json
{
  "timestamp": "2026-09-05T12:00:00",
  "status": 400,
  "error": "BAD_REQUEST",
  "message": "Dados inválidos.",
  "path": "/api/usuario",
  "errorId": "b38c67d3-1ae1-4765-a1e3-401ef177dcea",
  "errors": [
    { "field": "cpf", "message": "CPF deve conter exatamente 11 números" }
  ]
}
```

Erros de validação retornam `400`, recursos não encontrados `404`, duplicidades e violações de integridade `409`, falhas de autenticação `401` e autorização `403`. Em erros internos, detalhes técnicos ficam somente no log e podem ser localizados pelo `errorId`.

### Health check

O Spring Boot Actuator disponibiliza o health check público em:

```http
GET /api/actuator/health
```

Quando a aplicação estiver saudável, a resposta será:

```json
{
  "status": "UP"
}
```

Somente o endpoint `health` é exposto e seus detalhes internos não são enviados na resposta.

## Observações para produção

- Use a configuração temporária de primeiro administrador em um banco vazio e remova as variáveis depois do acesso.
- Injete segredos JWT pelo ambiente ou por um cofre de segredos.
- Configure `CORS_ALLOWED_ORIGINS` somente com os domínios confiáveis de cada ambiente.
- Mantenha `ADMIN_BOOTSTRAP_ENABLED` desativado após a criação do primeiro administrador.
- Adicione testes de integração para autenticação, CRUD e autorização por recurso.

## Permissões da conta

O parâmetro opcional de `GET /usuario/me?permissions=true` inclui `resource`, um mapa de recursos e operações autorizadas pelo perfil ativo. Sem o parâmetro, a resposta permanece igual. O aplicativo consulta esse mapa no login, na restauração e na renovação. As permissões ficam apenas em memória.

O servidor continua validando o acesso a cada operação. Consultar a própria conta não exige `USUARIO:VIEW`. O painel exige `DASHBOARD:VIEW`.

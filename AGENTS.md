# Instruções do backend

## Arquitetura

- Stack: Java 21, Spring Boot 3.5, Spring Security, JWT, PostgreSQL, Flyway e `crud-core` 2.0.0. Confira as versões no `pom.xml` ao alterar dependências.
- Pacote base: `br.com.digidatasistemas.starterPackage`.
- Controllers recebem interfaces de service; não devem depender de classes em `service.implement`.
- Services anotados com `@Service` em `service.implement` implementam interfaces próprias ou da biblioteca. As regras são verificadas por ArchUnit e pelo validador de inicialização no perfil `dev`.
- Reutilize `BaseCrudController`, `CrudService` e os contratos de `crud-core`. Confira as assinaturas reais da biblioteca ao atualizar sua versão.
- DTOs de request/response ficam em `controller/dto`. Regras de negócio e normalização pertencem aos services.
- Cada service acessa os repositórios do seu domínio; para operações de outro domínio, dependa da interface do service responsável e evite ciclos.
- Novas migrations não devem fixar `public.` nas consultas. Não altere migrations já aplicadas para trocar de schema; planeje a migração dos dados e do histórico Flyway.
- O schema padrão é `starter_package`, configurável por `DB_SCHEMA`. Hikari, Hibernate e Flyway devem apontar para o mesmo schema. Migrations ativas ficam em `db/project-migration`; `db/migration` preserva o histórico antigo de instalações em `public`.
- No perfil `prod`, Flyway usa `FLYWAY_USER` e `FLYWAY_PASSWORD`; o usuário das requisições pode ter somente permissões de dados. Concessões no schema devem ser provisionadas para esse usuário antes de atender a aplicação.

## Resultados de consultas e transações

- Preserve o mapeamento atual do CRUD simples. Um service retornar dados de transferência não exige criar um segundo tipo idêntico.
- Em consultas compostas, use resultados internos imutáveis quando houver ganho concreto de reutilização, independência do HTTP ou encerramento da transação. Esses resultados não guardam entidades/proxies JPA nem dependem de DTOs HTTP.
- Materialize relacionamentos LAZY necessários dentro da transação. Assinatura de URLs, storage, SMTP e chamadas externas devem ocorrer após liberar a conexão quando o caso permitir; não reative OSIV.
- Relatórios preservam projeções/agregações no banco. Separe a representação HTTP sem carregar entidades completas ou estender a refatoração para módulos sem necessidade.

## Contratos e regras de negócio

- IDs dos recursos administrativos são UUIDs.
- A listagem é `list(Pageable)` no controller e `findAll(Pageable)` no service. Preserve a checagem `VIEW` antes da consulta.
- `PageResponse` contém `content`, `page`, `size`, `totalElements` e `totalPages`; a biblioteca limita o tamanho da página a 100.
- Relacionamentos são `LAZY`, com Open Session in View desativado. Inicialize dentro da transação somente os relacionamentos necessários à operação e aos DTOs.
- A resposta de usuário contém `perfil` como nome do perfil e `perfilId` como UUID. Não substitua esses campos por um objeto de perfil completo.
- A chave do perfil é gerada na criação e preservada quando seu nome é atualizado. Recursos e permissões também restringem os campos atualizáveis por `updatableProperties()`.
- Na associação de recursos e permissões a perfis, carregue as entidades pelo banco e preserve as validações de existência, atividade e duplicidade.
- Vincule ao perfil somente recursos com pelo menos uma permissão. Na atualização, uma lista vazia ou nula de permissões remove o vínculo existente com aquele recurso.
- Senhas são armazenadas com BCrypt e nunca retornadas. Na atualização de usuário, senha ausente mantém a senha atual.
- `GET/PUT /usuario/me` usam o ID de `UsuarioAutenticado` e permitem editar somente nome e senha, sem exigir permissões administrativas. Troca da própria senha exige validar a senha atual; preserve CPF, perfil e status.
- Preserve o contrato de erros de `ErrorResponse`, incluindo `errorId` e `errors` por campo. Exceções genéricas não devem expor informações internas.
- Confira o tipo antes de tratar uma exceção específica; não faça casts de `Exception` sem verificação.
- JSON malformado e parâmetros com tipos inválidos retornam `400`; métodos HTTP não suportados retornam `405`, sempre no contrato `ErrorResponse`.
- Upload acima do limite configurado retorna `413`, com mensagem genérica e `errorId`; não fixe o tamanho do limite na mensagem.
- Preserve JWT e autorização por recurso/operação: `USUARIO`, `PERFIL`, `RECURSO`, `PERMISSOES` e `VIEW`, `CREATE`, `UPDATE`, `DELETE`.

## Testes e execução

Execute os comandos a partir de `backend/`, com Java 21:

```powershell
.\mvnw.cmd test --settings settings.xml
.\mvnw.cmd clean verify --settings settings.xml
```

- Para alterações de código, use `clean verify` na validação final: recompila fontes e testes, executa a suíte e verifica cobertura.
- O JaCoCo exige pelo menos 85% das linhas e 75% dos branches. Não reduza os limites para contornar falhas.
- Nos testes paginados, use `PageRequest` e `PageImpl`; simule `repository.findAll(pageable)` e confira conteúdo, metadados e relacionamentos relevantes.
- Atualize expectativas quando o contrato mudar, preservando a cobertura de comportamento e os testes de segurança.
- Testes usam o perfil `test`, H2 ou mocks; não dependem de PostgreSQL de produção.
- `crud-core` é obtido pelo GitHub Packages. Use as credenciais de ambiente indicadas no README, sem exibi-las. Se o cache local estiver completo, `-o` permite rodar offline.
- Se o caminho do repositório Maven estiver incorreto, informe `-Dmaven.repo.local=<cache-local>` no comando; não altere configurações globais sem necessidade.

## Autorização dos controllers

- Endpoints próprios usam `@PreAuthorize`, com `hasAuthority`/`hasAnyAuthority` e as combinações AND/OR exigidas. Regras por parâmetro podem delegar a um bean de autorização na expressão.
- Preserve as checagens imperativas e `IAutorizacaoService` do `BaseCrudController`, necessárias à biblioteca CRUD. Regras de propriedade e filtragem continuam nos services.
- Endpoints públicos continuam públicos; os da própria conta usam `isAuthenticated()`.
- Preserve `@EnableMethodSecurity(proxyTargetClass = true)` para controllers que herdam interfaces CRUD. Ao ler anotações da classe, resolva a classe original do proxy.
- Teste autorização por anotação através do proxy Spring ou por integração HTTP. Instanciar um controller diretamente não executa `@PreAuthorize`.

## Mensagens do backend

- Centralize mensagens de erro, validação, autorização e diagnóstico em `constants/MessageConstants.java`, com prefixo `MSG_` e nomes que indiquem domínio/finalidade.
- Procure uma constante existente antes de criar outra. Preserve os textos e contratos ao centralizar; use `formatted(...)` ou os parâmetros de Bean Validation para valores variáveis.
- Controllers, services, handlers, segurança e DTOs referenciam as constantes. Rotas, nomes de campos, permissões, MIME e outros valores de protocolo permanecem nos seus contratos.

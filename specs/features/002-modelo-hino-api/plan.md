# Plano técnico — 002 Modelo de hino no banco e API com 404 padronizado

**Status:** Aprovado (Gerente aprovou também as decisões: coro como bloco explícito, remover Lombok, aparar o espaço inicial da linha do hino 467 e trocar innerHTML por textContent no script.js)

## Resumo da solução
Os hinos saem do `HashMap` e vão para o Postgres em duas tabelas: `hymn` (número, título) e `hymn_block` (blocos ordenados por `position`, tipo `VERSE`/`CHORUS`, linhas em `text[]`). A `V2` cria o schema e a `V3` grava os hinos 7 e 467. **Os blocos ficam guardados na ordem de exibição**: o coro aparece como bloco explícito cada vez que é cantado (DT-02), então a API devolve exatamente a sequência da tela e nenhum cliente precisa saber "repetir o refrão". O acesso ao banco usa `JdbcClient` (já vem no `spring-boot-starter-jdbc`, sem dependência nova). O domínio interno fica em inglês (`Hymn`, `HymnBlock`, `BlockType`); a API continua em português (`/hinos/{numero}`, `numero`, `titulo`, `blocos`, `ESTROFE`/`CORO`). Erros saem como `ProblemDetail` (RFC 9457) com mensagens em português, por um `@RestControllerAdvice`. O `script.js` estático recebe só o ajuste para ler `blocos`.

## Componentes afetados (com caminhos)
```
backend/
├── pom.xml                                                     (remove Lombok; DT-07)
└── src/
    ├── main/java/com/adbelem43/harpa/
    │   ├── model/Hino.java                                     (removido)
    │   ├── model/Hymn.java  HymnBlock.java  BlockType.java     (novos, records/enum)
    │   ├── repository/HinoRepository.java                      (removido: HashMap)
    │   ├── repository/HymnRepository.java                      (novo, JdbcClient)
    │   ├── service/HinoService.java                            (removido)
    │   ├── service/HymnService.java                            (novo)
    │   ├── service/HymnNotFoundException.java                  (novo)
    │   ├── service/InvalidHymnNumberException.java             (novo)
    │   ├── controller/HinoController.java                      (removido)
    │   ├── controller/HymnController.java                      (novo, rota /hinos)
    │   ├── controller/dto/HinoResponse.java  BlocoResponse.java  TipoBloco.java (novos)
    │   └── controller/ApiExceptionHandler.java                 (novo, @RestControllerAdvice)
    ├── main/resources/db/migration/V2__create_hymn_tables.sql  (novo)
    ├── main/resources/db/migration/V3__seed_hymns_7_467.sql    (novo)
    ├── main/resources/static/script.js                         (ajuste mínimo)
    └── test/java/com/adbelem43/harpa/
        ├── FlywayMigrationTests.java                           (passa a conferir V2 e V3)
        ├── HymnFixtures.java                                   (novo: conteúdo esperado de 7 e 467)
        ├── service/HymnServiceTests.java                       (novo, unitário)
        ├── controller/HymnControllerTests.java                 (novo, @WebMvcTest)
        ├── repository/HymnRepositoryTests.java                 (novo, Testcontainers)
        └── HymnApiIntegrationTests.java                        (novo, ponta a ponta)
CLAUDE.md                                                       (seção "Estado atual")
```
Sugestão ao backend: usar `git mv` de `HinoController/HinoService/HinoRepository` para os nomes novos antes de reescrever, para preservar o histórico (`git log --follow`).

## Modelo de dados (alto nível; o dba detalha)

### `V2__create_hymn_tables.sql`
**`hymn`**
| coluna | tipo | regra |
|---|---|---|
| `id` | `bigint generated always as identity` | PK |
| `number` | `integer not null` | `unique`; `check (number > 0)` |
| `title` | `text not null` | `check (btrim(title) <> '')` |

**`hymn_block`**
| coluna | tipo | regra |
|---|---|---|
| `id` | `bigint generated always as identity` | PK |
| `hymn_id` | `bigint not null` | FK → `hymn(id)` `on delete cascade` (o importador da 004 pode substituir os blocos de um hino) |
| `position` | `integer not null` | `check (position >= 1)`; `unique (hymn_id, position)` |
| `type` | `varchar(10) not null` | `check (type in ('VERSE','CHORUS'))` |
| `lines` | `text[] not null` | `check (cardinality(lines) >= 1)` e sem elemento nulo (`array_position(lines, null) is null`) |

- O `unique (hymn_id, position)` já cria o índice usado na leitura.
- **Regra da ordem:** `position` começa em 1 e é contígua (1..n) por hino; quem grava (seed, importador) garante a contiguidade; o banco garante unicidade e positividade. A leitura é sempre `order by position`. Lacunas não quebram a leitura.
- **Sem coro:** só blocos `VERSE`. **Vários coros diferentes:** cada bloco `CHORUS` tem suas próprias linhas; não existe "o refrão do hino" como coluna única. As duas situações cabem sem mudança de schema.
- `type` como `varchar` + `check` (e não enum do Postgres): mais simples de evoluir por migration e de mapear no JDBC.

### `V3__seed_hymns_7_467.sql`
- Separada da V2 para manter schema e dados em migrations distintas (DT-04).
- Insere os hinos 7 e 467 com o conteúdo exato do `HinoRepository` atual, **já expandido na ordem de exibição**: `VERSE 1, CHORUS, VERSE 2, CHORUS, VERSE 3, CHORUS, VERSE 4, CHORUS` (8 blocos por hino, posições 1..8), igual à sequência que o `script.js` monta hoje.
- Os blocos se ligam ao hino por `(select id from hymn where number = 7)`, sem depender do valor do identity.
- Arquivo em UTF-8 (acentos). Nenhuma linha atual tem aspas simples.
- A última linha do coro do 467 hoje é `" Pois com Ele, seguro serás"` (espaço no início). O seed grava **sem** o espaço (DT-06): na tela não muda nada, porque o HTML já descarta espaço no início.

## Contratos de API

### `GET /hinos/{numero}`
Sem autenticação. Único endpoint da feature (sem listagem, cadastro ou edição).

**200** `application/json`, com os blocos na ordem de exibição:
```json
{
  "numero": 7,
  "titulo": "Cristo Cura Sim!",
  "blocos": [
    { "tipo": "ESTROFE", "linhas": ["Contra os males deste mundo", "Deus nos vale só", "Não há mal que Deus não cure", "Pois de nós tem dó"] },
    { "tipo": "CORO",    "linhas": ["Cristo cura, sim", "Cristo cura, sim", "Seu amor por nós é imenso", "Ele cura, sim!"] },
    { "tipo": "ESTROFE", "linhas": ["Derramou seu sangue puro", "..."] },
    { "tipo": "CORO",    "linhas": ["Cristo cura, sim", "..."] }
  ]
}
```
Mapeamento: `VERSE` → `"ESTROFE"`, `CHORUS` → `"CORO"`. Hino sem blocos devolve `"blocos": []` (não ocorre no seed).

**Erros** `application/problem+json` (`ProblemDetail`), `type` = `about:blank`, `instance` = caminho da requisição:

| Caso | status | title | detail |
|---|---|---|---|
| Hino inexistente (`/hinos/9999`) | 404 | `Hino não encontrado` | `Não existe hino com o número 9999.` |
| Zero ou negativo (`/hinos/0`, `/hinos/-1`) | 400 | `Número de hino inválido` | `O número do hino deve ser um inteiro positivo. Recebido: 0.` |
| Não numérico ou fora do `int` (`/hinos/abc`, `/hinos/7.5`, `/hinos/99999999999`) | 400 | `Número de hino inválido` | `O número do hino deve ser um inteiro positivo. Recebido: abc.` |
| Erro inesperado (qualquer outra exceção) | 500 | `Erro interno` | `Ocorreu um erro inesperado. Tente novamente.` (sem stack nem mensagem interna; o log registra a exceção) |

Exemplo:
```json
{ "type": "about:blank", "title": "Hino não encontrado", "status": 404, "detail": "Não existe hino com o número 9999.", "instance": "/hinos/9999" }
```

## Back-end

- **Domínio (`model`)**: `record Hymn(int number, String title, List<HymnBlock> blocks)`, `record HymnBlock(BlockType type, List<String> lines)`, `enum BlockType { VERSE, CHORUS }`. Listas imutáveis (`List.copyOf`). Sem Lombok.
- **`HymnRepository`** (`@Repository`, `JdbcClient` por construtor): `Optional<Hymn> findByNumber(int number)`. Uma consulta `hymn left join hymn_block ... where h.number = :number order by b.position`; linhas via `ResultSet.getArray("lines")` → `String[]` → `List<String>`. Nenhum hino → `Optional.empty()`. Só leitura nesta feature (gravação é da 004).
- **`HymnService`** (`@Service`): `Hymn findByNumber(int number)`. Regra: `number <= 0` → `InvalidHymnNumberException` (sem ir ao banco); não encontrado → `HymnNotFoundException(number)`. Validação no serviço, não por Bean Validation (DT-05).
- **Exceções de domínio**: `HymnNotFoundException` e `InvalidHymnNumberException`, ambas `extends RuntimeException`, guardam o número/valor recebido. Nenhuma `RuntimeException` genérica é lançada no fluxo.
- **`HymnController`** (`@RestController @RequestMapping("/hinos")`): `@GetMapping("/{numero}") HinoResponse buscar(@PathVariable("numero") int numero)` → serviço → mapeia para o DTO.
- **DTOs da API (`controller/dto`)**: `record HinoResponse(int numero, String titulo, List<BlocoResponse> blocos)`, `record BlocoResponse(TipoBloco tipo, List<String> linhas)`, `enum TipoBloco { ESTROFE, CORO }` com `from(BlockType)`. O domínio não conhece o JSON.
- **`ApiExceptionHandler`** (`@RestControllerAdvice`, **sem** estender `ResponseEntityExceptionHandler`, para não herdar mensagens em inglês; DT-08): handlers para `HymnNotFoundException` (404), `InvalidHymnNumberException` (400), `MethodArgumentTypeMismatchException` (400, mesma mensagem, usando o valor recebido) e `Exception` (500 genérico + `log.error`). Cada um devolve `ProblemDetail.forStatusAndDetail(...)` com `setTitle(...)`; o Spring preenche `instance` e o `Content-Type: application/problem+json` (o teste confere os dois).
- **Removidos**: `Hino.java` (com o `@Getter` duplicado), `HinoRepository` (HashMap), `HinoService` (RuntimeException), `HinoController`. Lombok sai do `pom.xml` (dependência, `exclude` do plugin do Boot e os `annotationProcessorPaths`), pois nada mais o usa (DT-07).
- `application.properties`: sem mudança.

## Front-end (estático, provisório até a 003)
Ajuste mínimo em `backend/src/main/resources/static/script.js`; tela, CSS e HTML iguais:
- `montarSequencia(hino)`: mantém o slide de título e depois percorre `hino.blocos` na ordem: `CORO` → `{ tipo: "refrao", linhas }`, `ESTROFE` → `{ tipo: "estrofe", linhas }`. **Não repete mais o refrão** (a repetição já vem nos dados).
- `getTotalEstrofes()`: conta os blocos `ESTROFE` em vez de `hino.estrofes.length`. O contador `1/4` continua igual.
- Erro (400 ou 404): continua o `alert("Hino não encontrado")` atual (sem mudança).
- Estados: não há carregando/vazio novos; o comportamento visível é idêntico.
- Ver pergunta 1 sobre o `innerHTML` (princípio 4 da constituição).

## Decisões técnicas
- **DT-01: linhas em `text[]` na própria `hymn_block`** — as linhas são sempre lidas juntas e já ordenadas pelo array; leitura de um hino é uma consulta simples, sem tabela extra nem coluna de ordem por linha; o `check` garante pelo menos uma linha. Descartadas: tabela `hymn_block_line` (um join e ~25 mil linhas a mais na 004 sem ganho, pois nunca se consulta uma linha isolada); texto único com `\n` (separador ambíguo, quebra com espaços e precisa de split em todo cliente). Busca por letra (se um dia existir) funciona com `array_to_string`.
- **DT-02: coro guardado como bloco explícito na ordem de exibição (não é regra de projeção)** — cada vez que o coro é cantado ele é uma linha em `hymn_block`. Motivos: (a) a API devolve a sequência exata da tela e o React da 003 só percorre os blocos, sem regra de repetição; (b) hinos irregulares (coro antes da 1ª estrofe, coro que não se repete na última, coros diferentes por estrofe) cabem sem exceção no código; (c) o seed reproduz a tela atual exatamente. Custo: o texto do coro se repete no banco (irrelevante em 640 hinos; não há edição pela API). **Impacto na 004:** o importador recebe a fonte (que costuma imprimir o coro uma vez) e é ele quem **expande** para a ordem de exibição, com a regra "coro depois de cada estrofe" e as exceções da fonte, validando antes de gravar; a regra fica num só lugar, no importador, testada. **Impacto na 003:** o React mostra os blocos na ordem; a função pura de montar slides só cuida de título, divisão em telas e contador. Descartada: coro guardado uma vez + regra de projeção no cliente (cada cliente teria que reimplementar a regra, e hinos irregulares precisariam de flags).
- **DT-03: `JdbcClient`** (Spring Framework 7, já no `spring-boot-starter-jdbc`) — uma consulta de leitura com join; não justifica dependência nova. Descartados: Spring Data JDBC (agregado `Hymn` com `@MappedCollection` funcionaria, mas `text[]` exige conversor próprio e traz mais mágica que o necessário) e JPA (pesado para um endpoint de leitura).
- **DT-04: seed em `V3`, separada da `V2`** — schema e dados em migrations diferentes; se o seed precisar de correção, vem numa `V4` sem tocar no DDL. Na 004, o importador faz upsert por `number` e substitui os blocos, então os hinos 7 e 467 do seed são sobrescritos sem duplicar.
- **DT-05: validação do número no serviço, sem `spring-boot-starter-validation`** — é regra de negócio testável sem Spring e evita dependência nova para um único parâmetro; o tipo (não numérico/overflow) é tratado pela `MethodArgumentTypeMismatchException` no advice. Descartado: `@Positive` no `@PathVariable` (exige o starter e gera `HandlerMethodValidationException` com mensagens a reescrever).
- **DT-06: trim da linha `" Pois com Ele, seguro serás"` no seed** — o espaço inicial é sujeira do dado atual e o HTML já o ignora; a tela fica idêntica. Descartado: gravar com espaço (levaria sujeira para o banco e para o React).
- **DT-07: domínio em `record` e remoção do Lombok** — records eliminam getters à mão e `@Getter`; sem outro uso, o Lombok sai do `pom.xml` (menos processador de anotação no build). Descartado: manter Lombok só com `@Getter` (resolve a duplicação, mas mantém uma dependência sem uso real).
- **DT-08: `@RestControllerAdvice` próprio, sem `ResponseEntityExceptionHandler` e sem `spring.mvc.problemdetails.enabled`** — controla título/mensagem em português e evita disputa entre handlers. Erros do próprio framework fora do escopo (ex.: `405`, `/hinos/` vazio) continuam no formato padrão do Boot; não fazem parte dos CAs.
- **DT-09: nomenclatura** (decisão 2 do Gerente) — tabelas, colunas, classes de domínio, serviço e repositório em inglês; URL, campos JSON, valores `ESTROFE`/`CORO` e DTOs (`HinoResponse`, `BlocoResponse`, `TipoBloco`) em português, porque são o contrato.

## Riscos e impactos
- **Contrato muda** (`estrofes`/`refrao` → `blocos`): o front estático quebra se o backend for para a `dev` sem o ajuste do `script.js`. Mitigação: FRONT-01 logo depois de BACK-02 e o devops só entrega com as duas tarefas feitas.
- **Seed divergente da tela atual** (erro de digitação ao copiar 2 hinos para SQL): mitigado pelo `HymnFixtures` copiado do `HinoRepository` atual **antes** de removê-lo, e pelo teste que compara o hino lido do banco com a sequência esperada, bloco a bloco.
- **Leitura de `text[]` no JDBC**: `getArray` precisa de conversão para `String[]`; coberto pelo teste de repositório com Testcontainers.
- **Spring Boot 4 / Spring 7**: anotações de teste mudaram de pacote (ex.: `@WebMvcTest`, `@AutoConfigureMockMvc`, `@MockitoBean`); o backend confere os pacotes no `spring-boot-starter-webmvc-test` antes de escrever os testes.
- **Volume de dev já existente**: V2 e V3 aplicam por cima da V1 sem perda; nada a recriar.
- **Remoção do Lombok**: se algo ainda usar Lombok, o build quebra na hora (fácil de ver no `./mvnw test`).
- **Princípio 4 (sem `innerHTML`)**: o `script.js` atual viola; o risco real é baixo (dados vêm do seed), mas na 004 os dados virão de fonte externa. Ver pergunta 1.

## Divisão de tarefas e ordem
1. **DB-01** — `V2__create_hymn_tables.sql` (schema acima) e `V3__seed_hymns_7_467.sql` (7 e 467 em ordem de exibição, 8 blocos cada). Validar subindo contra Testcontainers (`FlywayMigrationTests` com V2 e V3 `success = true`).
2. **BACK-01** — `Hymn`, `HymnBlock`, `BlockType`, `HymnRepository` (JdbcClient), `HymnFixtures` (copiado do `HinoRepository` atual, já expandido) e `HymnRepositoryTests`. Ainda não remove o código antigo.
3. **BACK-02** — `HymnService` + exceções, `HymnController` + DTOs, `ApiExceptionHandler`; remove `Hino*`, o HashMap e o Lombok; `HymnServiceTests`, `HymnControllerTests`, `HymnApiIntegrationTests`. `./mvnw test` verde.
4. **FRONT-01** — ajuste mínimo do `script.js` (ler `blocos`; contador por `ESTROFE`). Validação manual com o app no ar (`.\dev -NoBrowser`, abrir hinos 7 e 467) ou pelo QA.
5. **QA-01** — CAs na prática (tabela abaixo): tela 7 e 467 slide a slide contra a sequência esperada; `curl` de 7, 467, 9999, abc, 0, -1 (status, `Content-Type` e corpo); `flyway_schema_history` com 1, 2, 3; `.\dev-stop` + `.\dev` mantém os dados; `./mvnw test` com o banco de dev parado; `git grep` sem `HashMap`/`RuntimeException(` no fluxo.
6. **DEVOPS-01** — `CLAUDE.md`, seção "Estado atual": hinos no banco (V2 schema, V3 seed 7 e 467). Comandos não mudam.

Dependências: 1 → 2 → 3 → 4 → 5 → 6. FRONT-01 pode ser feito em paralelo a BACK-02, mas só é commitado depois dele.

## Estratégia de testes
| Teste | Tipo | Casos |
|---|---|---|
| `HymnServiceTests` | unitário (Mockito, sem Spring) | encontrado → devolve; não encontrado → `HymnNotFoundException`; `0` e `-1` → `InvalidHymnNumberException` sem chamar o repositório |
| `HymnControllerTests` | `@WebMvcTest` + serviço mockado | 200 com `numero`, `titulo`, `blocos[].tipo` (`ESTROFE`/`CORO`) e `linhas` na ordem; 404; 400 para `abc`, `0`, `-1`, `7.5`, `99999999999`; todos os erros com `application/problem+json`, `status`, `title`, `detail` em português e `instance`; exceção inesperada → 500 genérico sem detalhe interno |
| `HymnRepositoryTests` | Testcontainers (`@SpringBootTest` + `TestcontainersConfiguration`, `@Transactional` com rollback) | hino 7 e 467 do seed iguais ao `HymnFixtures` (8 blocos, tipos, linhas e ordem); número inexistente → vazio; **hino sem coro** (inserido no teste, ex.: nº 90001, só `VERSE`) e **hino com dois coros diferentes** (nº 90002, `VERSE, CHORUS A, VERSE, CHORUS B`) lidos na ordem certa; blocos inseridos fora de ordem de `id` voltam ordenados por `position` |
| `FlywayMigrationTests` | Testcontainers | versões 1, 2 e 3 com `success = true` |
| `HymnApiIntegrationTests` | Testcontainers, contexto completo + MockMvc | `GET /hinos/7` (200, 8 blocos alternando), `/hinos/9999` (404), `/hinos/abc` (400) contra o banco real com migrations |

Saída dos testes em `.dev/test.log` (padrão do projeto). Cada agente roda só os testes da sua tarefa; o scrum-master roda a bateria completa no fim.

## Rastreabilidade
| CA | Onde é atendido | Como será testado |
|---|---|---|
| Tela mostra 7 e 467 idênticos (estrofes, coro, ordem) | DB-01 (V3 em ordem de exibição, DT-02/DT-06), FRONT-01 | `HymnRepositoryTests` contra `HymnFixtures`; QA-01 percorre a tela slide a slide (título, E1, coro, E2, coro, ..., contador 1/4..4/4) |
| `GET /hinos/7` e `/467` → 200 com blocos na ordem | BACK-01, BACK-02 | `HymnControllerTests`, `HymnApiIntegrationTests`; QA-01 com `curl` |
| `/hinos/9999` → 404; `/abc` e `/0` → 400, mesmo formato | BACK-02 (`HymnService`, `ApiExceptionHandler`) | `HymnServiceTests`, `HymnControllerTests`, `HymnApiIntegrationTests`; QA-01 com `curl` conferindo `Content-Type` e corpo |
| Hino sem coro e com mais de um coro guardados e devolvidos | DB-01 (schema), BACK-01 | `HymnRepositoryTests` (nº 90001 e 90002 inseridos no teste) |
| Sem `HashMap` de hinos nem `RuntimeException` genérica | BACK-02 | Revisão do architect; QA-01 com `git grep` |
| V2 e seed no `flyway_schema_history`; dados persistem após `dev-stop`/`dev` | DB-01 | `FlywayMigrationTests`; QA-01 via `docker compose exec db psql` antes e depois de `.\dev-stop` + `.\dev` |
| `./mvnw test` passa com o banco de dev parado | BACK-01, BACK-02 (Testcontainers) | Bateria completa do scrum-master com `.\dev-stop` antes |

## Perguntas para o po
1. **`innerHTML` no `script.js` (princípio 4 da constituição):** o front estático monta as linhas e o título com `innerHTML`. A spec pede "ajuste mínimo". Trocar por `textContent`/`createElement` são duas funções e não muda a tela. Recomendação: incluir no FRONT-01, já que o arquivo será mexido e o princípio é da constituição; se o Gerente preferir não ampliar, fica registrado como ressalva até a 003 descartar o arquivo.
2. **Confirmar DT-02 (coro explícito na ordem de exibição):** é a decisão que mais pesa na 004 (o importador expande o coro). Não contradiz a spec, mas vale o Gerente saber ao aprovar o plano.

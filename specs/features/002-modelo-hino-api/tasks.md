# Tarefas — 002 Modelo de hino no banco e API com 404 padronizado

Base: 669be81

Ordem: T01 → T02 → T03 → T04 → T05 → T06. T04 só é commitada depois da T03. Entrega só com T03 e T04 feitas.

- [x] T01 [DB] `V2__create_hymn_tables.sql` (hymn, hymn_block conforme o plano) e `V3__seed_hymns_7_467.sql` (hinos 7 e 467, 8 blocos cada, ordem de exibição, sem o espaço inicial da última linha do coro do 467); `FlywayMigrationTests` confere V1, V2 e V3 com success | Arquivos: backend/src/main/resources/db/migration/V2__*.sql, V3__*.sql, backend/src/test/java/com/adbelem43/harpa/FlywayMigrationTests.java | Pronto quando: migrations aplicam no Testcontainers e o teste passa | Atende: CA-06, CA-01
- [x] T02 [BACK] `Hymn`, `HymnBlock`, `BlockType`, `HymnRepository` (JdbcClient), `HymnFixtures` (copiado do `HinoRepository` atual antes de remover) e `HymnRepositoryTests` (7 e 467, inexistente, sem coro nº 90001, dois coros nº 90002, ordem por position) | Arquivos: backend/src/main/java/.../model, repository; backend/src/test/... | Pronto quando: `HymnRepositoryTests` verde; código antigo ainda intocado | Atende: CA-01, CA-04
- [x] T03 [BACK] `HymnService` + exceções, `HymnController` + DTOs (`HinoResponse`, `BlocoResponse`, `TipoBloco`), `ApiExceptionHandler`; remove `Hino`, `HinoRepository`, `HinoService`, `HinoController` e o Lombok do pom; `HymnServiceTests`, `HymnControllerTests`, `HymnApiIntegrationTests` | Arquivos: backend/pom.xml, backend/src/main/java/..., backend/src/test/... | Pronto quando: `./mvnw test` verde | Atende: CA-02, CA-03, CA-05
- [x] T04 [FRONT] `script.js`: ler `blocos`, não repetir o refrão, contador por `ESTROFE`, trocar `innerHTML` por `textContent`/`createElement` | Arquivos: backend/src/main/resources/static/script.js | Pronto quando: tela dos hinos 7 e 467 igual à de antes (conferido com leitura do código e pelo QA) | Atende: CA-01
- [x] T05 [QA] Verificar os CAs na prática (curl, flyway_schema_history, git grep, sequência da tela) conforme o plano | Arquivos: specs/features/002-modelo-hino-api/ (relatório) | Pronto quando: cada CA aprovado ou defeito reportado | Atende: CA-01 a CA-07
- [x] T06 [INFRA] `CLAUDE.md`, seção "Estado atual": hinos no banco (V2 schema, V3 seed 7 e 467) | Arquivos: CLAUDE.md | Pronto quando: texto atualizado, comandos conferidos | Atende: requisito 8

# Tarefas — 001 Reorganizar projeto e ambiente local

Base: 01a3467

Ordem: DEVOPS-01 → DEVOPS-02 → DB-01 → BACK-01 → DEVOPS-03 → QA-01 → DEVOPS-04 (DEVOPS-02 e DB-01 podem ser paralelas, mas rodam em sequência por serem pequenas).

- [x] T01 [DEVOPS] DEVOPS-01: `git mv pom.xml mvnw mvnw.cmd .mvn src backend/` (commit só de movimentação), `frontend/README.md`, `.gitignore` e `.gitattributes` | Arquivos: backend/**, frontend/README.md, .gitignore, .gitattributes | Pronto quando: `cd backend; ./mvnw test` passa e `git log --follow backend/pom.xml` mostra histórico | Atende: CA histórico, CA tela
- [x] T02 [DEVOPS] DEVOPS-02: `docker-compose.yml` + `.env.example` | Arquivos: docker-compose.yml, .env.example | Pronto quando: `docker compose up -d --wait db` sem `.env` deixa o db `healthy` | Atende: CA `.env`, CA dev/stop
- [x] T03 [DB] DB-01: `V1__baseline.sql` (só comentário) | Arquivos: backend/src/main/resources/db/migration/V1__baseline.sql | Pronto quando: arquivo criado conforme plano | Atende: CA Flyway
- [x] T04 [BACK] BACK-01: dependências, `application.properties`, `TestcontainersConfiguration`, `contextLoads`, `FlywayMigrationTests` | Arquivos: backend/pom.xml, application.properties, testes | Pronto quando: `./mvnw test` passa (banco de dev parado) e o app sobe contra o banco do compose com V1 aplicada | Atende: CA Flyway, CA teste
- [x] T05 [DEVOPS] DEVOPS-03: `scripts/common.ps1`, `dev.ps1`, `dev-stop.ps1`, `dev-logs.ps1` e `dev.cmd`, `dev-stop.cmd`, `dev-logs.cmd` | Arquivos: scripts/*, *.cmd | Pronto quando: `.\dev -NoBrowser` sobe tudo, `.\dev-stop` para, porta ocupada gera aviso sem matar ninguém | Atende: CA dev/stop, CA porta
- [ ] T06 [QA] QA-01: validar todos os CAs na prática (tabela de rastreabilidade do plano) | Arquivos: relatório | Pronto quando: cada CA marcado aprovado/reprovado | Atende: todos
- [ ] T07 [DEVOPS] DEVOPS-04: atualizar `CLAUDE.md` com comandos testados | Arquivos: CLAUDE.md | Pronto quando: sem `[CONFIRMAR]` do que foi entregue; portas 8043/5443; nota senha x volume | Atende: requisito 8

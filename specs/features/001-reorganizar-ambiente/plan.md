# Plano técnico — 001 Reorganizar projeto e ambiente local

**Status:** Aprovado (padrão dos projetos compara-carros e scout; portas próprias 8043/5443; actuator fica para a feature 003, por decisão do Gerente)

## Resumo da solução
Mover o backend para `backend/` com `git mv` (commit só de movimentação), criar `frontend/` com README, subir um Postgres próprio do projeto via `docker-compose.yml` (`postgres:17`, com valores padrão que funcionam sem `.env`), ligar o backend ao banco (JDBC + Flyway com `V1` vazia), cobrir com teste de integração via Testcontainers e criar os scripts de ambiente **no padrão dos projetos irmãos**: a lógica fica em `scripts/*.ps1` + `scripts/common.ps1`, e a raiz tem só os atalhos `dev.cmd`, `dev-stop.cmd` e `dev-logs.cmd`. O backend sobe com `mvnw spring-boot:run`. Nenhum código de domínio, controller ou estático muda.

## Componentes afetados (com caminhos)
```
harpa43/
├── backend/                  # movido da raiz com git mv
│   ├── .mvn/  mvnw  mvnw.cmd  pom.xml                     (pom alterado)
│   └── src/
│       ├── main/resources/application.properties          (alterado)
│       ├── main/resources/db/migration/V1__baseline.sql   (novo)
│       ├── main/resources/static/                         (inalterado)
│       └── test/java/com/adbelem43/harpa/
│           ├── HarpaApplicationTests.java                 (importa a config do container)
│           ├── TestcontainersConfiguration.java           (novo)
│           └── FlywayMigrationTests.java                  (novo; DT-05)
├── frontend/README.md        (novo, curto)
├── scripts/common.ps1  dev.ps1  dev-stop.ps1  dev-logs.ps1   (novos)
├── dev.cmd  dev-stop.cmd  dev-logs.cmd                       (novos, atalhos)
├── docker-compose.yml  .env.example                          (novos; .env.example versionado)
├── .gitignore  .gitattributes  CLAUDE.md                     (alterados)
└── specs/
```
- **Movimentação:** `git mv pom.xml mvnw mvnw.cmd .mvn src backend/` num commit isolado, sem edição de conteúdo (DT-01). `target/` local é apagado.
- **`.gitignore`:** trocar `.mvn/wrapper/maven-wrapper.jar` (ancorado na raiz) por `backend/.mvn/wrapper/maven-wrapper.jar`; `target/`, `.env` e `.dev/` continuam ignorados; conferir que `.env.example` não é ignorado.
- **`.gitattributes`:** `/mvnw` → `/backend/mvnw text eol=lf`; adicionar `*.ps1 text eol=crlf` e `*.cmd text eol=crlf`.

## Modelo de dados (alto nível; o dba detalha)
- Banco `harpa`, schema `public`. `V1__baseline.sql`: só comentário (sem DDL). O Flyway cria `flyway_schema_history` e registra a V1. Nenhuma tabela de domínio (o schema de hinos nasce na 002).

## Contratos de API
Nenhum contrato novo ou alterado. `GET /hinos/{numero}` continua igual (dados em memória). Sem autenticação. Sem actuator nesta feature (ver DT-08 e pergunta 1).

## Configuração e infraestrutura

### `docker-compose.yml` (igual ao compara-carros)
- `name: harpa43`; serviço `db`, imagem `postgres:17`, sem `container_name` fixo.
- `environment`: `POSTGRES_DB: ${DB_NAME:-harpa}`, `POSTGRES_USER: ${DB_USER:-harpa}`, `POSTGRES_PASSWORD: ${DB_PASSWORD:-harpa}` — funciona sem `.env`.
- `ports`: `"127.0.0.1:${DB_PORT:-5443}:5432"` (só localhost). Porta 5443 no host por padrão (a interna do container continua 5432); override no `.env`. Portas próprias do projeto, convivem com os irmãos (DT-09).
- Volume nomeado `db-data` (vira `harpa43_db-data`) em `/var/lib/postgresql/data`.
- `healthcheck`: `pg_isready -U $$POSTGRES_USER -d $$POSTGRES_DB`, interval 2s, timeout 3s, retries 30.

### `.env.example` (versionado)
`DB_NAME=harpa`, `DB_USER=harpa`, `DB_PASSWORD=harpa`, `DB_PORT=5443`, `BACKEND_PORT=8043` (nomes iguais aos do compara-carros). O `.env` é opcional e fica fora do Git; agentes não o leem.

### `pom.xml` (Boot 4.0.5; mesmos artefatos dos irmãos)
- `spring-boot-starter-jdbc` (DT-03), `spring-boot-starter-flyway`, `org.flywaydb:flyway-database-postgresql` (runtime), `org.postgresql:postgresql` (runtime).
- Teste: `spring-boot-testcontainers`, `org.testcontainers:testcontainers-junit-jupiter`, `org.testcontainers:testcontainers-postgresql` — exatamente os nomes usados no compara-carros e no scout. Opcional: `spring-boot-starter-flyway-test`.
- Versões só pelo parent. Os irmãos estão no Boot 4.2.x; aqui fica 4.0.5 (Testcontainers 2.0.4, que já traz a correção para o Docker 29). Atualizar o Boot está fora do escopo.

### `application.properties`
```
spring.datasource.url=jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5443}/${DB_NAME:harpa}
spring.datasource.username=${DB_USER:harpa}
spring.datasource.password=${DB_PASSWORD:harpa}
server.port=${BACKEND_PORT:8043}
```
Os padrões são os mesmos do compose (só ambiente local, como nos irmãos). Nos testes, `@ServiceConnection` sobrescreve URL e credenciais.

## Front-end
Sem mudança: estáticos em `backend/src/main/resources/static`, servidos em `http://localhost:8043/`. Sem React ainda (o front React usará a 5143 a partir da 003), então o `.\dev` sobe só banco + backend. `frontend/README.md` explica que o React chega na 003.

## Scripts de ambiente (padrão dos irmãos)
**Atalhos na raiz** (`dev.cmd`, `dev-stop.cmd`, `dev-logs.cmd`): `@echo off` + `powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\<nome>.ps1" %*`. O Bypass vale só para essa chamada, então não é preciso mudar a política do usuário.

**`scripts/common.ps1`** (ASCII only): `Test-Port`, `Wait-Port`, `Import-DotEnv` (opcional; sem `.env` usa os padrões; nunca imprime valores), copiados da ideia do compara-carros, mais:
- `Get-PortOwner <porta>`: via `Get-NetTCPConnection -State Listen` + `Get-CimInstance Win32_Process`, devolve PID, nome e linha de comando do dono.
- `Test-OwnedByProject <processo>`: verdadeiro só se a linha de comando contém o caminho absoluto da raiz deste projeto.
- Para a porta do banco: se o dono for o Docker (`com.docker.backend`/`wslrelay`), usa `docker ps --filter publish=<porta>` para mostrar o nome do container e o projeto Compose (label `com.docker.compose.project`).

**`.\dev` (`scripts/dev.ps1`, parâmetro `-NoBrowser`):**
1. Cria `.dev/`, carrega o `.env` se existir, resolve `DB_PORT` (5443) e `BACKEND_PORT` (8043).
2. `docker info` falhou → "Docker não está rodando" e sai.
3. **Banco:** se o `db` deste projeto já está rodando (`docker compose ps -q db`), segue. Senão, se a `DB_PORT` estiver ocupada → mensagem clara com quem ocupa (container/projeto ou processo) e a dica "libere a porta ou mude DB_PORT no .env"; sai com erro **sem encerrar nada**. Senão, `docker compose up -d --wait --wait-timeout 60 db` (DT-06); falhou → `docker compose logs --tail 30 db` e sai.
4. **Backend:** se a `BACKEND_PORT` estiver ocupada: dono é `java` deste projeto (`Test-OwnedByProject`) → "já está rodando", pula; dono alheio → mensagem com PID/nome e sai com erro **sem encerrar nada**. Senão, `Start-Process cmd.exe "/c .\mvnw.cmd spring-boot:run > "<raiz>\.dev\backend.log" 2>&1"` em `backend/`, oculto, e grava `backend=<PID>` em `.dev/pids` (caminho absoluto do log na linha de comando, para o stop reconhecer o processo como nosso).
5. Espera a porta (até 180 s, `Wait-Port`) e depois `GET http://localhost:<porta>/` = 200 (até 60 s) (DT-08). Timeout → últimas 20 linhas do log e sai com erro (banco fica no ar).
6. Mostra: App `http://localhost:8043`, banco `localhost:5443`, `.\dev-logs` e `.\dev-stop`. Abre o navegador, salvo `-NoBrowser` (usado pelos agentes).

**`.\dev-stop` (`scripts/dev-stop.ps1`, parâmetro `-KeepDb`):**
1. Para cada PID de `.dev/pids`: só se o processo existir **e** a linha de comando contiver a raiz do projeto → `taskkill /PID <pid> /T /F` (árvore `cmd → mvnw → java`). Caso contrário, avisa "PID antigo/não é deste projeto" e ignora. Apaga `.dev/pids`.
2. Sobra na `BACKEND_PORT`: encerra só `java` cuja linha de comando aponta para este projeto; dono alheio → "porta ocupada por X, que não é deste projeto: mantido".
3. Sem `-KeepDb`: `docker compose stop db` (preserva container e volume). Nunca `down -v`.

**`.\dev-logs` (`scripts/dev-logs.ps1`):** padrão `Get-Content .dev\backend.log -Tail 50 -Wait`; `.\dev-logs db` → `docker compose logs -f --tail 100 db`. Sem log → "rode .\dev primeiro".

## Decisões técnicas
- **DT-01: commit de movimentação isolado** — garante rename detectado e `git log --follow`. Descartado: mover e editar junto.
- **DT-02: Testcontainers no teste de integração (aprovado pelo Gerente)** — `./mvnw test` independe do `.\dev`, do banco de dev e da porta 5443 (porta aleatória no host, escolhida pelo Testcontainers). `TestcontainersConfiguration` com `@Bean @ServiceConnection PostgreSQLContainer(DockerImageName.parse("postgres:17"))`, igual aos irmãos (pacote `org.testcontainers.postgresql`). Importada pelo `contextLoads` e pelo teste novo.
- **DT-03: `spring-boot-starter-jdbc`** — basta DataSource + Flyway + `JdbcTemplate`; a camada de persistência (os irmãos usam JPA) é decidida na 002. Descartado: já incluir JPA/Data JDBC sem uso.
- **DT-04 (revisão): backend sobe com `mvnw spring-boot:run`**, não `java -jar` — padrão dos irmãos, mantém o devtools e dispensa o build antes. O stop encerra a árvore pelo PID do `cmd` (`taskkill /T`), com checagem de linha de comando. Substitui a DT-04 anterior.
- **DT-05: `FlywayMigrationTests`** — sufixo `Tests` (Surefire, sem Failsafe). Consulta `flyway_schema_history` via `JdbcTemplate`: versão `1`, `success = true`.
- **DT-06: `docker compose up --wait`** — espera o healthcheck nativamente. Os irmãos fazem polling do `docker inspect`; o efeito é o mesmo, com menos código.
- **DT-07: `docker compose stop`** — preserva container e volume (CA do schema). Nunca `down -v`.
- **DT-08 (nova): espera do backend por porta + `GET /`** — o `/` (index estático) existe hoje e não depende de dados do banco (`/hinos/7` pode dar 404 entre a 002 e a 004). Os irmãos usam `/actuator/health`; incluir o actuator aqui seria um endpoint novo, fora da spec → pergunta 1.
- **DT-09 (revisão, decisão do Gerente): portas próprias por projeto** — harpa43 usa backend 8043, Postgres 5443 e, a partir da 003, front 5143, padrões no compose, `.env.example`, `application.properties` e scripts, configuráveis pelo `.env`. Os irmãos (compara-carros, scout) usam 8080/5432, então rodar todos ao mesmo tempo é o cenário normal; cada projeto tem o seu container e volume. Se a 8043 ou a 5443 estiver ocupada, o `.\dev` avisa quem ocupa (processo ou container/projeto) e sai, **sem encerrar nada**. Descartado: porta 5432 compartilhada, um projeto por vez.

## Riscos e impactos
- **8043/5443 ocupadas por outro processo** (improvável, portas próprias): o `.\dev` para com mensagem dizendo quem ocupa; o Gerente libera a porta ou muda o `.env`. O banco do compara-carros/scout na 5432 não interfere.
- **Testcontainers x Docker Desktop:** precisa do Docker ligado para `./mvnw test`; se não conectar, o QA registra e volta ao Gerente (fallback: banco `harpa_test` no compose, exige nova aprovação).
- **`contextLoads` quebra** quando o starter JDBC entrar sem DataSource: por isso o BACK-01 inclui a `TestcontainersConfiguration` junto.
- **Volume já criado:** mudar a senha no `.env` depois não altera o usuário do Postgres. Documentar no CLAUDE.md.
- **Primeira subida com `spring-boot:run`** compila e baixa dependências: o timeout de 180 s cobre; se estourar, o log mostra.
- Rodar o Maven a partir de `backend/` (IDE e comandos mudam).

## Divisão de tarefas e ordem
1. **DEVOPS-01** — `git mv` para `backend/`, `frontend/README.md`, `.gitignore`/`.gitattributes`. Validar `cd backend; ./mvnw test` e `git log --follow backend/pom.xml`. Commit só de movimentação.
2. **DEVOPS-02** — `docker-compose.yml` + `.env.example`. Validar `docker compose up -d --wait db` sem `.env` e `healthy`.
3. **DB-01** — `V1__baseline.sql`.
4. **BACK-01** — Dependências, `application.properties`, `TestcontainersConfiguration`, `contextLoads`, `FlywayMigrationTests`. Validar `./mvnw test` e subir contra o banco do compose (V1 aplicada).
5. **DEVOPS-03** — `scripts/common.ps1`, `dev.ps1`, `dev-stop.ps1`, `dev-logs.ps1` e os três `.cmd` da raiz.
6. **QA-01** — Validar os CAs na prática (tabela abaixo), incluindo 8043 e 5443 ocupadas por processo/container alheio e subida do harpa43 com o banco do compara-carros ou do scout ligado.
7. **DEVOPS-04** — `CLAUDE.md`: comandos testados (`.\dev`, `.\dev-stop [-KeepDb]`, `.\dev-logs [db]`, `cd backend; .\mvnw test`), sem `[CONFIRMAR]` do que foi entregue; portas padrão 8043/5443 (5143 na 003) configuráveis pelo `.env`; nota sobre senha x volume. A particularidade "8080 pode estar ocupada" sai.

Dependências: 1 → 2 → 3 → 4 → 5 → 6 → 7 (2 e 3 podem ser paralelas).

## Rastreabilidade
| CA | Onde é atendido | Como será testado |
|---|---|---|
| `.\dev` sobe banco, backend e front; `.\dev-stop` para e o schema persiste | DEVOPS-02, DEVOPS-03 (volume nomeado, `compose stop`) | QA-01: dev → stop → dev; consultar `flyway_schema_history` após religar |
| Tela mostra hinos 7 e 467 como antes | DEVOPS-01 (estáticos intactos), BACK-01 (domínio intocado) | QA-01: tela + `GET /hinos/7` e `/hinos/467` comparados com a resposta atual |
| Histórico do Flyway com V1 aplicada | DB-01, BACK-01 | `FlywayMigrationTests` + QA-01 via `docker compose exec db psql` |
| `./mvnw test` em `backend/` passa com o teste novo | BACK-01 | `cd backend; ./mvnw -q test > ../.dev/test.log 2>&1` (com o banco de dev parado, provando a independência) |
| `.env` fora do Git; `.env.example` dentro | DEVOPS-02, `.gitignore` | QA-01: `git ls-files` e `git check-ignore .env` |
| `git log --follow` mostra histórico | DEVOPS-01 (DT-01) | QA-01: `git log --follow` em `HinoController.java` |
| Porta ocupada → mensagem clara, ninguém encerrado | DEVOPS-03 (common.ps1, dev.ps1, dev-stop.ps1), DT-09 | QA-01: (a) processo qualquer (ex.: listener temporário) ocupando a 8043; (b) container qualquer publicando a 5443; rodar `.\dev` e `.\dev-stop`; conferir mensagem e que ambos seguem vivos. (c) Com o banco do compara-carros ou do scout ligado (5432), `.\dev` sobe o harpa43 normalmente e o outro banco segue no ar |

## Perguntas para o po
1. **Actuator (decisão do Gerente, amplia escopo):** os irmãos usam `spring-boot-starter-actuator` com só `health` exposto, e o script espera `/actuator/health`. Aqui o plano espera `GET /` (DT-08) para não criar endpoint novo. Incluir o actuator já nesta feature? Recomendação: incluir na 003, quando o `/` deixar de ser servido pelo backend; se o Gerente preferir agora, é um starter e uma linha de propriedade, sem outra mudança no plano.

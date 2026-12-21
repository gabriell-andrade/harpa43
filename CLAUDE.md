# Harpa 43

App para o operador projetar a letra dos hinos da Harpa Cristã nas TVs da igreja.

- Constituição (stack, arquitetura, princípios): [specs/00-constituicao.md](specs/00-constituicao.md)
- Visão do produto: [specs/01-visao-produto.md](specs/01-visao-produto.md)
- Lições aprendidas: [specs/licoes.md](specs/licoes.md)
- Features: `specs/features/NNN-nome/` (`spec.md`, `plan.md`, `tasks.md`)

O projeto usa a **squad SDD** descrita nas instruções globais do Gerente.

## Estado atual
Protótipo na raiz (Spring Boot + front estático). A feature 001 vai reorganizar em `backend/` e `frontend/` com Postgres, Flyway e Docker Compose. Os comandos abaixo valem para o estado atual e serão atualizados na 001.

## Comandos

Saída de testes em arquivo dentro de `.dev/` (pasta fora do Git), lendo só o resumo.

| O quê | Comando | Situação |
|---|---|---|
| Subir o backend (com front estático) | `./mvnw spring-boot:run` (porta 8080; `-Dspring-boot.run.arguments=--server.port=8081` para outra) | testado |
| Build | `./mvnw -q package -DskipTests` | [CONFIRMAR] |
| Testes backend | `./mvnw -q test > .dev/test.log 2>&1` | testado |
| Lint backend | — não configurado | [CONFIRMAR] |
| Subir banco | `docker compose up -d` | [CONFIRMAR] feature 001 |
| Migrations | automáticas (Flyway) ao subir o backend | [CONFIRMAR] feature 001 |
| Frontend: instalar, dev, build, testes, lint | `npm install`, `npm run dev`, `npm run build`, `npm test`, `npm run lint` | [CONFIRMAR] feature 003 |
| Ambiente local | `.\dev`, `.\dev-stop`, `.\dev-logs` | [CONFIRMAR] feature 001 |

Ferramentas na máquina: Java 21, Docker 29 e Node 26.

## Particularidades
- A porta 8080 pode estar ocupada por outro processo local; confira antes de subir.
- Segredos só no `.env` (fora do Git).

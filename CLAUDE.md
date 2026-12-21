# Harpa 43

App para o operador projetar a letra dos hinos da Harpa Cristã nas TVs da igreja.

- Constituição (stack, arquitetura, princípios): [specs/00-constituicao.md](specs/00-constituicao.md)
- Visão do produto: [specs/01-visao-produto.md](specs/01-visao-produto.md)
- Lições aprendidas: [specs/licoes.md](specs/licoes.md)
- Features: `specs/features/NNN-nome/` (`spec.md`, `plan.md`, `tasks.md`)

O projeto usa a **squad SDD** descrita nas instruções globais do Gerente.

## Estado atual
Backend (Spring Boot, Java 21) em `backend/`, com Postgres, Flyway e Docker Compose. O front estático é servido pelo backend; `frontend/` fica vazio até a feature 003.

Os hinos agora ficam no Postgres: a migration Flyway V2 cria as tabelas `hymn` e `hymn_block` e a V3 faz o seed dos hinos 7 e 467. A API `GET /hinos/{numero}` devolve o hino com seus blocos; erros saem em ProblemDetail (404 se não existe, 400 se o número é inválido). O Lombok foi removido do backend.

## Comandos

Saída de testes em arquivo dentro de `.dev/` (pasta fora do Git), lendo só o resumo. No Windows, invoque pelo PowerShell (`powershell -Command ".\dev"`); `cmd.exe /c` trava no shell dos agentes.

| O quê | Comando | Situação |
|---|---|---|
| Ambiente local: subir | `.\dev` (`-NoBrowser` para não abrir o navegador) | testado |
| Ambiente local: parar | `.\dev-stop` (`-KeepDb` mantém o banco no ar) | testado |
| Ambiente local: logs | `.\dev-logs` (backend) ou `.\dev-logs db` | testado |
| Subir só o banco | `docker compose up -d --wait db` | testado |
| Migrations | automáticas (Flyway) ao subir o backend | testado |
| Build backend | `cd backend; .\mvnw -q package -DskipTests` | testado |
| Testes backend | `cd backend; .\mvnw -q test > ..\.dev\test.log 2>&1` | testado |
| Lint backend | — não configurado | [CONFIRMAR] |
| Frontend: instalar, dev, build, testes, lint | `npm install`, `npm run dev`, `npm run build`, `npm test`, `npm run lint` | [CONFIRMAR] feature 003 |

Portas padrão: backend 8043, Postgres 5443, front 5143 (a partir da 003). Todas configuráveis pelo `.env` (modelo: `.env.example`). Logs em `.dev/`. Ferramentas na máquina: Java 21, Docker 29 e Node 26.

## Particularidades
- Testes de integração usam Testcontainers: o Docker precisa estar ligado.
- Mudar a senha no `.env` não altera o usuário de um volume do Postgres já criado; para a nova senha valer, é preciso recriar o volume (apaga os dados locais).
- Segredos só no `.env` (fora do Git).

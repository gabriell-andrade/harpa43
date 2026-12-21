# Harpa 43

App para o operador projetar a letra dos hinos da Harpa Cristã nas TVs da igreja.

- Constituição (stack, arquitetura, princípios): [specs/00-constituicao.md](specs/00-constituicao.md)
- Visão do produto: [specs/01-visao-produto.md](specs/01-visao-produto.md)
- Lições aprendidas: [specs/licoes.md](specs/licoes.md)
- Pendências e itens adiados (todos leem antes de começar; o po confere ao fechar cada feature): [specs/pendencias.md](specs/pendencias.md)
- Features: `specs/features/NNN-nome/` (`spec.md`, `plan.md`, `tasks.md`)

O projeto usa a **squad SDD** descrita nas instruções globais do Gerente.

## Estado atual
Backend (Spring Boot, Java 21) em `backend/`, com Postgres, Flyway e Docker Compose. Front React + TypeScript (Vite) em `frontend/`, tela única de projeção para o telão, em http://localhost:5143; ele fala com o backend pelo proxy do Vite (`/hinos` e `/actuator`). O backend não serve mais tela: `GET /` na 8043 retorna 404. O backend expõe só `/actuator/health`.

Os hinos agora ficam no Postgres: a migration Flyway V2 cria as tabelas `hymn` e `hymn_block` e a V3 faz o seed dos hinos 7 e 467. A API `GET /hinos/{numero}` devolve o hino com seus blocos; erros saem em ProblemDetail (404 se não existe, 400 se o número é inválido). O Lombok foi removido do backend.

## Comandos

Saída de testes em arquivo dentro de `.dev/` (pasta fora do Git), lendo só o resumo. No Windows, invoque pelo PowerShell (`powershell -Command ".\dev"`); `cmd.exe /c` trava no shell dos agentes.

| O quê | Comando | Situação |
|---|---|---|
| Ambiente local: subir | `.\dev` (`-NoBrowser` para não abrir o navegador) | testado |
| Ambiente local: parar | `.\dev-stop` (`-KeepDb` mantém o banco no ar) | testado |
| Ambiente local: logs | `.\dev-logs` (backend), `.\dev-logs front` ou `.\dev-logs db` | testado |
| Subir só o banco | `docker compose up -d --wait db` | testado |
| Migrations | automáticas (Flyway) ao subir o backend | testado |
| Build backend | `cd backend; .\mvnw -q package -DskipTests` | testado |
| Testes backend | `cd backend; .\mvnw -q test > ..\.dev\test.log 2>&1` | testado |
| Lint backend | — não configurado | [CONFIRMAR] |
| Frontend: instalar | `cd frontend; npm.cmd ci` | testado |
| Frontend: testes | `cd frontend; npm.cmd test` (é `vitest run`, termina sozinho) | testado |
| Frontend: lint | `cd frontend; npm.cmd run lint` | testado |
| Frontend: build | `cd frontend; npm.cmd run build` | testado |
| Frontend: servidor de desenvolvimento | só pelo `.\dev` (nunca `npm run dev` pelo terminal da sessão: não termina) | testado |

Portas padrão: backend 8043, Postgres 5443, front 5143. Todas configuráveis pelo `.env` (modelo: `.env.example`; o front usa 5143 mesmo sem a variável `FRONTEND_PORT`). Logs em `.dev/`. Ferramentas na máquina: Java 21, Docker 29 e Node 26.

## Particularidades
- Testes de integração usam Testcontainers: o Docker precisa estar ligado.
- O app precisa de Node (front) além de Java e Docker até existir uma feature de publicação; hoje não há build servido pelo backend.
- No front, a letra é sempre texto puro: o lint barra `innerHTML`, `dangerouslySetInnerHTML` e `console`.
- Mudar a senha no `.env` não altera o usuário de um volume do Postgres já criado; para a nova senha valer, é preciso recriar o volume (apaga os dados locais).
- Segredos só no `.env` (fora do Git).

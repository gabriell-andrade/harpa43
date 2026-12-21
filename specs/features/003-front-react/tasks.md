# Tarefas — 003 Front React/TypeScript

Base: 9422f44

Agentes:
- backend: a7403a35c2c2a8ebc
- frontend: add9efd5bcd3aa8bb
- devops: aa104b7d491f73de5

Ordem: (BACK-01 ∥ FRONT-01) → DEVOPS-01 → FRONT-02 → FRONT-03 → BACK-02 → QA-01 → DEVOPS-02.
Fora do escopo da squad: tabela de stack da constituição (o po atualiza no fim da feature).

- [x] T01 [BACK] BACK-01 Actuator só com health + `ActuatorAndRootTests` (parte do actuator) | Arquivos: backend/pom.xml, backend/src/main/resources/application.properties, backend/src/test/java/com/adbelem43/harpa/ActuatorAndRootTests.java | Pronto quando: `./mvnw test` verde; /actuator/health 200 UP; /actuator, /info, /env, /beans 404 | Atende: CA actuator
- [x] T02 [FRONT] FRONT-01 Esqueleto do frontend (package.json+lock, vite/tsconfig/eslint, index.html, main.tsx, App mínimo, setup de teste, teste de fumaça, .gitignore) | Arquivos: frontend/*, .gitignore | Pronto quando: `npm ci`, `npm test`, `npm run lint`, `npm run build` passam | Atende: CA testes/lint/build, CA sem innerHTML (regra ESLint) (P)
- [x] T03 [INFRA] DEVOPS-01 (PENDENTE: linha FRONTEND_PORT=5143 no .env.example; leitura bloqueada pela permissao, o po/Gerente acrescenta) Scripts dev/dev-stop/dev-logs + .env.example com front 5143 | Arquivos: scripts/*.ps1, .env.example | Pronto quando: `.\dev -NoBrowser` duas vezes seguidas ok, `.\dev-logs front`, `.\dev-stop`, porta 5143 alheia não encerra nada | Atende: CA .\dev sobe tudo, CA dev-stop, CA porta ocupada
- [x] T04 [FRONT] FRONT-02 api/ (types, hymnApi), domain/slides, state/presentation, test/fixtures com testes | Arquivos: frontend/src/api, domain, state, test | Pronto quando: testes do plano passam, lint e build verdes | Atende: CA testes de slides/contador, CA 9999/abc (camada)
- [x] T05 [FRONT] FRONT-03 lib/, hooks, ProjectionScreen, ControlBar, styles.css, App final e App.test | Arquivos: frontend/src/** | Pronto quando: `npm test`, `lint`, `build` verdes; fluxos 1 a 10 do plano cobertos | Atende: CA Enter/navegação, CA fonte, CA 9999/abc, CA sem innerHTML
- [x] T06 [BACK] BACK-02 Remover estático do backend e completar `ActuatorAndRootTests` (/, /index.html, /script.js 404) | Arquivos: backend/src/main/resources/static/*, ActuatorAndRootTests.java | Pronto quando: `./mvnw test` verde; static vazio no git | Atende: CA estáticos removidos
- [x] T07 [QA] QA-01 CAs na prática + roteiro visual para o Gerente | Arquivos: .dev/ (logs), roteiro no relatório | Pronto quando: todos os CAs do plano verificados | Atende: todos
- [x] T09 [FRONT] Ajuste pós-Portão 3: mensagem de erro de busca centralizada na barra, em contêiner próprio, sem deslocar campo e botão | Arquivos: frontend/src/components/ControlBar.tsx, frontend/src/styles.css, ControlBar.test.tsx | Pronto quando: test, lint e build verdes; mensagem no meio sem mover controles | Atende: Requisito 6
- [x] T08 [INFRA] DEVOPS-02 (feito pelo po: o devops recusou pedido vindo de outro agente) CLAUDE.md (estado atual e comandos do front testados) e frontend/README.md (SEM tocar specs/00-constituicao.md) | Arquivos: CLAUDE.md, frontend/README.md | Pronto quando: sem [CONFIRMAR] nos comandos do front | Atende: Requisito 11

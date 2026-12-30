# Backlog

Único arquivo de pendências do projeto. Todos os agentes leem antes de começar uma feature. Quando um item vira spec ou é resolvido, a linha sai daqui. Uma feature por vez: a próxima só começa depois que o Gerente aprovar (ou desfizer) a atual.

## Situação das features

| Feature | Situação |
|---|---|
| 000 revisão geral | feita (relatório do architect; sem pasta) |
| 001 reorganizar projeto e ambiente | aprovada |
| 002 modelo de hino no banco e API | aprovada |
| 003 front React/TypeScript | aprovada |
| 004 importar os 640 hinos | aprovada |
| 005 hinos longos divididos em partes | aprovada (2026-12-21) |
| 006 revisão das letras e do português | desfeita a pedido do Gerente (2026-12-30), trocada pela 007 |
| 007 trocar a fonte dos hinos | aprovada (2026-12-30). Fonte DanielLiberato |

## Ideias
- **Busca por título e lista de hinos** para o operador.
- **Telas separadas** de operador e de projeção; a arquitetura do front já foi preparada para isso.
- **Publicação na igreja:** como o app roda fora do ambiente de desenvolvimento (o backend não serve mais a tela; hoje o app precisa de Node, Java e Docker). Feature própria (origem: 003).
- **Autoria dos hinos:** hoje é removida do texto e não é gravada; poderia virar uma coluna nova e aparecer em algum lugar discreto (origem: 004).
- **Lista/ordem de hinos do culto** (futuro da visão do produto).
- **Controle remoto pelo celular** (futuro da visão do produto).
- **Edição de letras pelo app:** hoje fora do escopo da constituição. A fonte atual ainda tem erros de digitação (94 hinos com indício, segundo a spec da 007); o relatório só sinaliza por posição, não corrige (origem: 004/007).
- **Atualização da fonte dos hinos:** a fonte (DanielLiberato, commit e8ff5ca) pode publicar versões novas. Um comando compararia a versão nova com a atual, mostraria o que mudou por contagem e posição (sem copiar versos) e só então atualizaria `data/` e reimportaria. Hoje a atualização é manual.
- **Conferência em TV real:** os testes visuais de fonte e leitura à distância (features 003, 005 e 006) só se confirmam numa TV ou tela grande; combinar uma conferência na TV da igreja antes de usar em culto.

## Adiados e débitos técnicos
- [000] Causa desconhecida de o `.gitattributes` ter aparecido apagado uma vez (restaurado). Se acontecer de novo, investigar (devops) — origem: 000
- [001] Caso não testado: `.dev/pids` ausente com o java do projeto órfão; o `.\dev` pode recusar com "processo alheio", sem encerrar nada. Tratar se acontecer (devops) — origem: 001
- [001/003] Lint do backend não configurado (`[CONFIRMAR]` no `CLAUDE.md`). Feature própria ou junto de outra de backend (backend/devops) — origem: 001/003
- [003] Os testes de 404 do `ActuatorAndRootTests` conferem só o status, não o formato `ProblemDetail`. Próxima feature de backend, sem urgência (backend) — origem: architect
- [003] Confirmar no `.env` real que `BACKEND_PORT=8043`, `FRONTEND_PORT=5143` e `DB_PORT=5443`, antes do próximo `.\dev`: houve dúvida se `BACKEND_PORT` tinha ficado com 5143. O `.env.example` está certo (Gerente) — origem: Gerente
- [004] Limite 1..640 repetido em `HymnValidator`, `DanielLiberatoReader` e `StructureBaseline`. Próxima feature de backend (backend) — origem: architect
- [004] Registrar no plano que `HymnImportService` usa `TransactionTemplate` em vez de `@Transactional`. Próxima feature de backend (backend) — origem: architect
- [005] `ProjectionScreen.tsx` monta o texto do indicador de parte direto de `slide.part`, sem usar `partLabel`. Próxima feature de front (frontend) — origem: architect
- [007] As fixtures dos testes do front ainda têm letras reais de hinos. Próxima feature de front (frontend) — origem: 007
- [007] O log do servidor Postgres pode registrar uma linha de hino se uma gravação violar uma restrição. Próxima feature de backend, sem urgência (dba/backend) — origem: 007
- [007] Hino 32: os refrões parecem estar juntos em um bloco só (não verificado; o Gerente aprovou assim). Se incomodar, conferir se o segundo coro veio grudado em outro bloco, como no 403 (po/backend) — origem: Gerente, Portão 3
- [007] Sobras da 006 desfeita: `.dev/correcoes-006-rodada1.json` e o `git stash` "006: correcoes.json nao commitado". Podem ser descartados quando o Gerente quiser — origem: 007

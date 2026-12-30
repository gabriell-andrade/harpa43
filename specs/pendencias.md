# Pendências e itens adiados

Todos os agentes leem este arquivo antes de começar uma feature. O po confere e atualiza ao fechar cada feature (Portão 3) e antes de abrir a próxima: `git status` limpo, nada solto, e todo item adiado registrado aqui em vez de ficar só num relatório. Item resolvido vai para "Resolvidas" com a feature que o fechou.

## Em aberto

| Origem | Item | Quem resolve | Quando |
|---|---|---|---|
| 003 (architect) | Os testes de 404 do `ActuatorAndRootTests` conferem só o status, não o formato `ProblemDetail`. | backend | junto com a próxima feature de backend (sugestão, sem urgência) |
| 001/003 | Lint do backend não está configurado (`[CONFIRMAR]` no `CLAUDE.md`). | backend/devops | feature própria ou junto de outra de backend |
| 001 | Caso não testado: `.dev/pids` ausente com o java do projeto órfão; o `.\dev` pode recusar com "processo alheio" (sem encerrar nada). | devops | se acontecer, tratar |
| 003 | Publicação na igreja: como o app roda fora do ambiente de desenvolvimento (o backend não serve mais a tela; o app precisa de Node, Java e Docker). | po/tech-lead | feature própria |
| 004/007 | Erros de digitação das letras importadas: a fonte nova ainda tem erros (94 hinos com indício, segundo a spec da 007); o relatório só sinaliza por posição, não corrige. | po | feature futura de edição de letras |
| 004 | Autoria dos hinos é removida do texto e não é gravada. | po | feature futura (coluna nova) |
| 004 (architect) | Limpezas sem urgência: limite 1..640 repetido em `HymnValidator`, `DanielLiberatoReader` e `StructureBaseline`; registrar no plano que `HymnImportService` usa `TransactionTemplate` em vez de `@Transactional`. | backend | próxima feature de backend |
| 007 | As fixtures dos testes do front ainda têm letras reais de hinos (o front ficou fora do escopo da 007). | frontend | próxima feature de front |
| 007 | O log do servidor Postgres pode registrar uma linha de hino se uma gravação violar uma restrição (o app não registra o detalhe, mas o servidor do banco é quem escreve esse log). | dba/backend | próxima feature de backend (sem urgência) |
| 007 (Gerente, Portão 3) | Hino 32: os refrões parecem estar no texto, talvez juntos em um bloco só. O Gerente aprovou assim; não verificado. Se incomodar, conferir se o segundo coro veio grudado em outro bloco (como no 403). | po/backend | se o Gerente pedir |
| 007 | Sobras da 006 desfeita: `.dev/correcoes-006-rodada1.json` e o `git stash` "006: correcoes.json nao commitado". Podem ser descartados; a fonte nova os torna sem uso. | Gerente decide | quando quiser |
| 003 (Gerente) | Confirmar no `.env` real (que os agentes não leem) que `BACKEND_PORT=8043`, `FRONTEND_PORT=5143` e `DB_PORT=5443`: durante a 003 houve dúvida se `BACKEND_PORT` tinha ficado com 5143. O `.env.example` foi conferido e está certo. | Gerente | antes do próximo `.\dev` |
| 005 (architect) | `ProjectionScreen.tsx` monta o texto do indicador de parte direto de `slide.part`, sem usar `partLabel` (duas fontes para o mesmo texto). | frontend | próxima feature de front |
| 000 | Causa desconhecida do `.gitattributes` ter aparecido apagado uma vez (restaurado). Se acontecer de novo, investigar. | devops | observar |
| 003 | `FRONTEND_PORT` entrou no `.env.example`; o `.env` real é do Gerente e não é lido pelos agentes. | Gerente | feito |

## Resolvidas
- 003: T08 (`CLAUDE.md` e README do front) feita pelo po; `.env.example` com `FRONTEND_PORT=5143` commitado (2ff8000); ajuste da mensagem de erro centralizada (T09, 60f38c9).
- 007: revisão do relatório da fonte antiga (títulos duvidosos, linhas suspeitas e hinos com mais de um coro) deixou de valer com a troca da fonte.
- 007: cada importação que muda o banco grava uma cópia datada do relatório em `.dev/importacao/`, que não é sobrescrita.
- 007: cenário "banco parado" do `.\importar-hinos` executado pelo QA (T06).
- 007: DEF-01 da 004 (acentos na mensagem de falha capturada em arquivo) corrigido com `-Dstderr.encoding=UTF-8`, conferido com um arquivo inválido fictício.
- 007: das limpezas do importador, o parâmetro `level` sem uso e a nota TITULO no javadoc de `NormalizedHymn` não existem mais.

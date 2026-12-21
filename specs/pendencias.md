# Pendências e itens adiados

Todos os agentes leem este arquivo antes de começar uma feature. O po confere e atualiza ao fechar cada feature (Portão 3) e antes de abrir a próxima: `git status` limpo, nada solto, e todo item adiado registrado aqui em vez de ficar só num relatório. Item resolvido vai para "Resolvidas" com a feature que o fechou.

## Em aberto

| Origem | Item | Quem resolve | Quando |
|---|---|---|---|
| 003 (architect) | Os testes de 404 do `ActuatorAndRootTests` conferem só o status, não o formato `ProblemDetail`. | backend | junto com a próxima feature de backend (sugestão, sem urgência) |
| 001/003 | Lint do backend não está configurado (`[CONFIRMAR]` no `CLAUDE.md`). | backend/devops | feature própria ou junto de outra de backend |
| 001 | Caso não testado: `.dev/pids` ausente com o java do projeto órfão; o `.\dev` pode recusar com "processo alheio" (sem encerrar nada). | devops | se acontecer, tratar |
| 003 | Publicação na igreja: como o app roda fora do ambiente de desenvolvimento (o backend não serve mais a tela; o app precisa de Node, Java e Docker). | po/tech-lead | feature própria, depois da 006 |
| 004 | Erros de digitação das letras importadas (a fonte tem erros) só são sinalizados no relatório, não corrigidos. | po | feature futura de edição de letras |
| 004 | Autoria dos hinos é removida do texto e não é gravada. | po | feature futura (coluna nova) |
| 000 | Causa desconhecida do `.gitattributes` ter aparecido apagado uma vez (restaurado). Se acontecer de novo, investigar. | devops | observar |
| 003 | `FRONTEND_PORT` entrou no `.env.example`; o `.env` real é do Gerente e não é lido pelos agentes. | Gerente | feito |

## Resolvidas
- 003: T08 (`CLAUDE.md` e README do front) feita pelo po; `.env.example` com `FRONTEND_PORT=5143` commitado (2ff8000); ajuste da mensagem de erro centralizada (T09, 60f38c9).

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
| 004 (Gerente) | Revisar o relatório `.dev/importacao-hinos.md`: 35 títulos duvidosos, linhas suspeitas (letra solta 22, pontuação no início 15, aspas desbalanceadas 24, palavra colada 77, caractere estranho 66, bloco longo 2) e os hinos com mais de um coro (32, 50, 134, 173, 223, 290, 330, 525, 559). Erros reais das letras só se corrigem numa feature de edição (virou a feature 006, spec em Rascunho, a pedido do Gerente; o hino 638 longo virou a 005). | Gerente | features 005 e 006 |
| 004 (qa) | DEF-01 (baixo): acentos corrompidos na mensagem de falha do `.\importar-hinos` quando a saída é capturada em arquivo; provável efeito da captura, conferir em terminal interativo. | devops | próxima oportunidade |
| 004 (qa) | Cenário "banco parado" do `.\importar-hinos` não executado (validado só por revisão do script). O Gerente pode testar: `.\dev-stop` e depois `.\importar-hinos`. | Gerente/devops | Portão 3 da 004 |
| 004 | O relatório da 1ª importação (com "Atualizados": 7 e 467) foi sobrescrito pelas execuções seguintes sem mudança; o relatório deveria guardar o último que teve mudanças ou ter um arquivo por execução. | backend | próxima feature de backend |
| 004 (architect) | Limpezas sem urgência: parâmetro `level` sem uso em `ImportReportWriter`; javadoc de `NormalizedHymn` cita uma nota TITULO que não existe; limite 1..640 duplicado em dois lugares; registrar no plano que `HymnImportService` usa `TransactionTemplate` em vez de `@Transactional`. | backend | próxima feature de backend |
| 003 (Gerente) | Confirmar no `.env` real (que os agentes não leem) que `BACKEND_PORT=8043`, `FRONTEND_PORT=5143` e `DB_PORT=5443`: durante a 003 houve dúvida se `BACKEND_PORT` tinha ficado com 5143. O `.env.example` foi conferido e está certo. | Gerente | antes do próximo `.\dev` |
| 005 (architect) | `ProjectionScreen.tsx` monta o texto do indicador de parte direto de `slide.part`, sem usar `partLabel` (duas fontes para o mesmo texto). | frontend | próxima feature de front |
| 000 | Causa desconhecida do `.gitattributes` ter aparecido apagado uma vez (restaurado). Se acontecer de novo, investigar. | devops | observar |
| 003 | `FRONTEND_PORT` entrou no `.env.example`; o `.env` real é do Gerente e não é lido pelos agentes. | Gerente | feito |

## Resolvidas
- 003: T08 (`CLAUDE.md` e README do front) feita pelo po; `.env.example` com `FRONTEND_PORT=5143` commitado (2ff8000); ajuste da mensagem de erro centralizada (T09, 60f38c9).

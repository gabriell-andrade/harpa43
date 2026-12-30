# Entrega 007 — Trocar a fonte dos hinos

## O que foi entregue
Os 640 hinos passaram a vir da fonte DanielLiberato, em versão fixa guardada no projeto. Nenhum texto da fonte antiga sobrou no banco. O relatório da importação traz só números e posições. A tela de projeção e a API não mudaram.

Mudanças de estrutura: os hinos 32, 50, 134, 173, 290, 330, 525 e 559 ficaram com um coro só; o 403 ganhou a estrofe que estava dentro do coro. Um banco novo começa vazio até rodar `.\importar-hinos`.

## Critérios de aceite
- CA-01 ✅ 640 hinos importados, sem duplicar.
- CA-02 ✅ Importar de novo não muda nada.
- CA-03 ✅ Sem marcação, linha vazia, autoria ou número no título.
- CA-04 ✅ Nenhum texto antigo no banco.
- CA-05 ✅ Coro depois de cada estrofe.
- CA-06 ✅ Lista de mudanças de estrutura só com números.
- CA-07 ✅ Erro com mensagem em português e banco intacto.
- CA-08 ✅ Conferido e aprovado pelo Gerente (2026-12-30). Observação no hino 32: os refrões parecem estar juntos (ver `specs/pendencias.md`).

## Como testar
O app fica em http://localhost:5143. Digite o número do hino e passe pelas estrofes.
1. Confira os hinos 1, 7, 100, 300 e 640.
2. Confira o hino 32 (ficou com um coro só).
3. Confira o hino 403 (estrofe 2 separada do coro).
4. Confira os títulos dos hinos 227 e 293.
5. Se quiser, confira os outros que ficaram com um coro: 50, 134, 173, 290, 330, 525 e 559.

## Riscos e observações
- A fonte não declara licença (risco já aceito).
- A fonte ainda tem erros de texto; eles não foram revisados.
- O log do banco de dados pode registrar uma linha de hino se uma gravação falhar.
- Desfazer esta feature exige reimportar o texto antigo e tratar a mudança V4 do banco.
- `CLAUDE.md` atualizado pelo po com autorização do Gerente (T08).

## Lições registradas
- po: comparar fontes alternativas antes de propor correção manual.
- scrum-master: esperar os agentes em vez de devolver relatório parcial.
- devops: edição do `CLAUDE.md` depende de autorização direta do Gerente.

## Métricas
Fluxo: completo
Tarefas: 8 · Rodadas do qa: 1 · Defeitos achados pelo qa: 1
Rodadas do architect: 1 · Problemas apontados pelo architect: 2
Bloqueios devolvidos ao po: 0 · Ajustes pedidos pelo Gerente no Portão 3: 0

## Commits
Base: 9ae58e3 · commits `docs/feat/fix/test/chore(007)` na dev, de 41220ff a 86618cc

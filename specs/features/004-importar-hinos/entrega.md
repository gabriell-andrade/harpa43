# Entrega — Feature 004: Importar os 640 hinos de uma fonte externa

**Status:** Aprovada pelo Gerente (Portão 3). Do teste saíram dois pedidos novos: hinos longos divididos em partes (feature 005) e revisão das letras e do português (feature 006).

## O que mudou
- Os **640 hinos** da Harpa agora estão no banco, importados do arquivo `data/hinos-v3.json` (fonte Adonias1992, versão fixa no commit 9cca3c0, versionado no Git com `data/README.md` de origem).
- Importador no backend (pacote `importer/`, perfil `import`): lê a fonte, limpa o texto (HTML, espaços, linhas vazias), separa a **autoria** (ela não aparece mais na projeção), converte o título para formato normal, junta linhas soltas ao coro e **expande o coro** (estrofe, coro, estrofe, coro...). Grava tudo numa transação, por número do hino (idempotente).
- Comando `.\importar-hinos` (com o banco no ar): empacota o backend, importa e termina sozinho; não baixa nada.
- Relatório em `.dev/importacao-hinos.md` (fora do Git), com totais, títulos duvidosos, autoria removida, estrutura ajustada e linhas suspeitas.
- A importação real já foi feita **no seu banco** pelo devops: 640 lidos, 640 válidos, 0 ignorados, 0 faltando; `hymn` = 640 e `hymn_block` = 3896. As duas execuções seguintes deram "sem mudança" (nada duplicou). Os hinos 7 e 467 foram atualizados com a fonte.

## Como testar (http://localhost:5143; o app já está no ar)
1. Busque os hinos **1, 100, 300 e 640**: devem abrir e ler bem no telão.
2. **Hinos com mais de um coro:** 32, 50 e 559 (também 134, 173, 223, 290, 330 e 525). Confira a sequência: no 32, estrofe e coro 1 até a 4ª estrofe e, depois da 5ª, o coro 2; no 50, estrofe/coro 1 duas vezes e depois o coro 2; o 559 tem 3 coros.
3. **Hino 638:** tem blocos de 16 e 17 linhas; confira que a fonte reduz e tudo cabe.
4. **Hino 7** (título "Cristo Cura, Sim!", estrofe/coro até a 4ª) e **hino 13** (sem coro, só estrofes).
5. Abra `.dev/importacao-hinos.md` e revise: títulos duvidosos, autoria colada, estrutura ajustada e linhas suspeitas.
6. Opcional: `.\dev-stop` e depois `.\importar-hinos` para ver a mensagem de banco parado (cenário não executado pelo QA); suba de novo com `.\dev`.

## Verificação
- QA: critérios de aceite aprovados, menos a leitura na tela, que é sua. Conferido no banco: sem tags, sem linhas vazias, sem espaços sobrando, sem autoria restante; 208 hinos sem coro; hino 7 = 4 estrofes e 4 coros; hino 467 mantém a forma de hoje; hino 32 com 2 coros distintos.
- `./mvnw test` passou na bateria completa. Architect: aprovado com ressalvas (1 rodada); a ressalva de processo era a documentação, feita pelo po. Sugestões menores estão em `specs/pendencias.md`.

## Números do relatório (sem letras)
- Autoria removida: 498 em linha própria, 35 coladas no fim da letra, 2 em grupo próprio (hinos 32 e 525).
- Linhas suspeitas: letra solta 22, pontuação no início 15, aspas desbalanceadas 24, bloco longo 2 (hino 638), palavra colada 77, caractere estranho 66.
- Títulos duvidosos: 35. Grupos sem número fundidos ao coro: 7 linhas, nos hinos 50, 180, 223 e 559.

## Ressalvas conhecidas
- Os erros de digitação da fonte **não são corrigidos** (o relatório só aponta); eles aparecem no telão. A correção depende de uma feature de edição de letras.
- O relatório da 1ª importação (com o que foi atualizado) foi sobrescrito pelas execuções sem mudança; só um banco novo reproduz essa seção.
- Acentos podem sair corrompidos na mensagem de falha do `.\importar-hinos` quando a saída é capturada em arquivo (provável efeito da captura).
- O arquivo da fonte (sem licença) está num repositório público; risco aceito por você.

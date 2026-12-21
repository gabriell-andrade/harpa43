# Feature 005 — Hinos longos divididos em partes na projeção

**Status:** Aprovada (2026-12-21)
**Fluxo:** Completo (muda o comportamento da tela e tem regra de negócio testável)

## Objetivo
A letra é projetada em uma TV e é lida à distância: um slide com muitas linhas fica ruim de ler. Quando um bloco (estrofe ou coro) tem linhas demais, a projeção deve dividi-lo automaticamente em mais de um slide ("partes"), em vez de reduzir a fonte até ficar pequena ou deixar o texto vazar da tela.

## Contexto
- Pedido do Gerente no Portão 3 da feature 004 (item 3 do roteiro): o hino 638 tem blocos de 16 linhas (a medição do QA na 005 mostrou 16, 4, 16 e 4, e não 16 e 17 como no relatório da 004) e "quebra a página". Regra do Gerente: *a letra fica em uma TV, então não pode ter muitas linhas, senão fica ruim de ler.*
- Hoje o front (feature 003) mostra um slide por bloco e ajusta a fonte para caber (começa grande e reduz até um mínimo de 2vw). A lógica de montar os slides é uma função pura testada (`domain/slides.ts`), e o contador `X/N` conta só as estrofes (o coro não avança o contador).
- O relatório da 004 marcou como `BLOCO_LONGO` apenas o hino 638 (limite de 12 linhas), mas com um limite menor mais hinos serão afetados; a quantidade exata será medida (requisito 7).
- Constituição: projeção legível acima de tudo (princípio 2); a montagem dos slides é função pura testada (princípio 8). Backlog: item A.

## Requisitos
1. **Limite de linhas por slide.** Existe um único limite configurável de linhas por slide (valor definido: **8 linhas**). Um bloco com até esse número de linhas continua como hoje: um slide só, sem nenhuma mudança visível (os hinos 7 e 467 não podem mudar).
2. **Divisão em partes.** Um bloco com mais linhas que o limite é dividido em *n* partes, com *n = teto(linhas ÷ limite)*, distribuindo as linhas da forma mais uniforme possível (as partes maiores primeiro). Exemplos com limite 8: 9 linhas viram 5 + 4; 16 viram 8 + 8; 17 viram 6 + 6 + 5. Nenhuma parte fica com uma linha só, a menos que o bloco inteiro tenha uma linha.
3. **Onde acontece.** A divisão é feita na exibição (front), sem alterar o banco, a importação nem a API: a letra continua guardada como blocos inteiros. A função que divide é **pura** e testada.
4. **Navegação.** Espaço e seta direita avançam de parte em parte e depois para o próximo bloco; seta esquerda volta (da primeira parte de um bloco para a última parte do bloco anterior). Os limites (primeiro e último slide) continuam como hoje.
5. **Contador e indicador.** O contador `X/N` continua contando estrofes (todas as partes de uma estrofe mostram o mesmo número, e o coro não avança). Nos slides de um bloco dividido aparece também um indicador de parte (ex.: `1/2`), discreto, ao lado do contador no canto superior direito e no mesmo estilo dele.
6. **Fonte.** O ajuste de fonte continua valendo por slide (cada parte ajusta a fonte para caber); com menos linhas por slide, a fonte tende a ficar maior e mais legível. O comportamento de redimensionar e de tela cheia não muda.
7. **Medição do impacto.** O QA informa, por consulta ao banco e só com números (sem copiar letras), quantos blocos e quantos hinos passam de 6, 8 e 10 linhas, e a lista dos números dos hinos afetados pelo limite escolhido.
8. **Testes.** Testes automatizados da função de divisão (bloco menor que o limite, igual ao limite, 9, 16 e 17 linhas, limite configurável, bloco de uma linha, coro longo) e da montagem dos slides com partes (ordem, contador, navegação para frente e para trás, hino sem coro, hino com mais de um coro). Teste de tela do indicador de parte.
9. **Documentação.** `CLAUDE.md` e `specs/licoes.md` atualizados pelo po; o limite escolhido fica registrado na constituição.

## Critérios de aceite
- [ ] Os hinos 7 e 467 (e qualquer hino sem bloco acima do limite) aparecem exatamente como antes: mesmos slides, mesma ordem, mesmo contador, sem indicador de parte.
- [ ] O hino 638 aparece dividido em partes com o número de linhas esperado (nenhuma parte acima do limite) e cada parte cabe na tela com fonte confortável.
- [ ] Espaço e seta direita percorrem todas as partes em ordem; seta esquerda volta pelas mesmas partes; no primeiro e no último slide nada acontece.
- [ ] O contador `X/N` não avança entre partes da mesma estrofe e o coro não avança o contador (como hoje); o indicador de parte aparece só nos blocos divididos.
- [ ] A função de divisão tem testes passando para os casos do requisito 8 e `npm test`, `lint` e `build` passam.
- [ ] O relatório do QA lista a quantidade de blocos e hinos acima de 6, 8 e 10 linhas e os números dos hinos afetados pelo limite escolhido.
- [ ] O Gerente confere na TV (ou numa tela grande) o 638 e mais dois hinos da lista de afetados: a leitura à distância está boa e nenhum texto vaza.
- [ ] Banco, API e importador não foram alterados (`./mvnw test` continua passando sem mudanças no backend).

## Fora do escopo
- Dividir linhas muito largas (uma linha que não cabe na largura continua quebrando dentro do slide e é tratada pelo ajuste de fonte); se algum hino ainda não couber, vira item em `specs/pendencias.md`.
- Mudar o texto, a pontuação ou a ordem das letras (isso é da feature 006); mudar o banco, a API ou o importador.
- Escolher o limite por hino ou por TV; telas separadas de operador e projeção.

## Decisões do Gerente
1. **Limite de linhas por slide: 8 (opção A).** O valor é uma constante fácil de mudar; o QA mede quantos hinos 6, 8 e 10 linhas afetam, para o Gerente poder ajustar com números antes de aprovar o Portão 3.
2. **Indicador de parte (ex.: `1/2`): discreto, ao lado do contador no canto superior direito, no mesmo estilo do contador (opção A).**

## Perguntas em aberto
Nenhuma.

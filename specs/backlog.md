# Backlog e situação das features

Cada item vira uma feature (`specs/features/NNN-nome/`) quando o Gerente escolher a ordem e aprovar a spec. Uma feature por vez: a próxima só começa depois que o Gerente aprovar (ou desfizer) a atual.

## Situação das features

| Feature | Situação |
|---|---|
| 000 revisão geral | feita (relatório do architect; sem pasta) |
| 001 reorganizar projeto e ambiente | aprovada |
| 002 modelo de hino no banco e API | aprovada |
| 003 front React/TypeScript | aprovada |
| 004 importar os 640 hinos | aprovada |
| **005 hinos longos divididos em partes** | **spec em Rascunho** (Portão 1 aberto: 2 perguntas ao Gerente). Próxima na ordem. |
| **006 revisão das letras e do português** | **spec em Rascunho** (Portão 1 aberto: 3 perguntas ao Gerente). Depois da 005. |

Ordem definida pelo Gerente: **005 (A) e depois 006 (B)**. Para retomar: ler a spec da 005, levar ao Gerente as perguntas em aberto e, com as respostas e a aprovação explícita, chamar o tech-lead. A spec 006 só entra em plano depois da 005 aprovada.

## Itens que viraram spec

### 005 — Hinos longos que quebram a página (pedido no teste da 004, item 3)
- Regra do Gerente: a letra fica em uma TV, então não pode ter muitas linhas, senão fica ruim de ler. O hino 638 (blocos de 16 e 17 linhas) quebra a página.
- Spec: `specs/features/005-hinos-longos-em-partes/spec.md` (dividir blocos acima de um limite de linhas em partes, na exibição, com função pura testada).

### 006 — Revisão das letras e do português (pedido no teste da 004, item 5)
- Regra do Gerente: formas antigas de falar são aceitas; só erro de verdade é corrigido.
- Spec: `specs/features/006-revisao-das-letras/spec.md` (lista de revisão, lista de formas antigas aceitas, arquivo de correções aplicado pelo importador, revisão em rodadas aprovadas pelo Gerente).

## Ideias ainda sem spec
- **Busca por título e lista de hinos** para o operador.
- **Telas separadas** de operador e de projeção; a arquitetura do front já foi preparada para isso.
- **Publicação na igreja:** como o app roda fora do ambiente de desenvolvimento (o backend não serve mais a tela; o app precisa de Java, Node e Docker hoje).
- **Autoria dos hinos:** hoje removida do texto e não gravada; poderia virar uma coluna e aparecer em algum lugar discreto.
- **Futuro da visão do produto:** lista/ordem de hinos do culto; controle remoto pelo celular.
- **Edição de letras pelo app:** hoje fora do escopo da constituição (a 006 trabalha com arquivos).
- **Atualização da fonte dos hinos:** a fonte (Adonias1992, "canal de correções") pode publicar versões novas (hoje v3, commit 9cca3c0). Ideia: um comando que compara a versão nova com a atual, mostra o que mudou por contagem e posição (sem copiar versos) e só então atualiza `data/` e reimporta. Hoje a atualização é manual e fora do escopo (spec da 004).
- **Comparar com uma segunda fonte para validar as letras:** o repositório DanielLiberato (`harpa_crista_640_hinos.json`, avaliado na 004) traz o mesmo hinário em outro formato; comparar as duas fontes ajudaria a achar divergências e erros reais na revisão (apoio à 006). Sugestão do po, sem decisão do Gerente. A fonte victormonteyro2012-glitc (zip) não foi avaliada.
- **Conferência em TV real:** os testes visuais de fonte e leitura à distância (features 003, 005 e 006) só se confirmam numa TV ou tela grande; vale combinar uma conferência na TV da igreja antes de usar em culto.

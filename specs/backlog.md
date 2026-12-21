# Backlog — ideias para depois (ainda sem spec)

Cada item vira uma feature (`specs/features/NNN-nome/`) quando o Gerente escolher a ordem e aprovar a spec. Uma feature por vez. A numeração abaixo é só a sugestão do po; quem decide a ordem é o Gerente.

## Itens pedidos pelo Gerente

### A. Hinos longos que quebram a página (pedido no teste da 004, item 3)
- **Problema:** hino com bloco muito longo (o relatório da importação aponta o 638, com blocos de 16 e 17 linhas; pode haver outros com linhas muito largas) não cabe na tela. Hoje a fonte só diminui até um mínimo (2vw) e, no limite, o texto vaza ou fica pequeno demais para ler na TV.
- **Ideia:** quando o bloco não couber com uma fonte confortável, dividi-lo automaticamente em mais de um slide (por exemplo, "parte 1/2" e "parte 2/2"), em um ponto natural entre as linhas, mantendo a navegação por Espaço e setas e o contador das estrofes coerente. A divisão pode ficar no front (ao medir o texto) ou no importador (por número de linhas); definir no plano.
- **Perguntar ao Gerente na spec:** quais hinos ele viu quebrar (só o 638 ou outros?), qual o tamanho mínimo de fonte aceitável na TV da igreja e se prefere o indicador "parte 1/2" visível ou discreto.
- **Origem:** feedback do Gerente no Portão 3 da 004; relacionada à 003 (ajuste de fonte) e ao relatório da 004 (`BLOCO_LONGO`).

### B. Revisão das letras e do português (pedido no teste da 004, item 5)
- **Problema:** a fonte tem erros que aparecem no telão. O relatório de importação lista: 35 títulos duvidosos e linhas suspeitas (letra solta 22, pontuação no início 15, aspas desbalanceadas 24, palavra colada 77, caractere estranho 66, bloco longo 2); além disso pode haver erros de português que as regras do relatório não pegam.
- **Regra do Gerente:** certas formas antigas de falar são aceitas (a Harpa é de 1922). Não "corrigir" o que é linguagem de época (ex.: formas como "vós", "ide", "mui", ênclise e mesóclise, ortografia e vocabulário antigos); só erro de verdade (digitação, letra trocada, palavra colada, pontuação solta, caractere corrompido).
- **Ideias para o plano (a decidir pelo tech-lead):**
  - Gerar uma **lista de revisão** (hino, bloco, linha, motivo, sugestão), em vez de corrigir sozinho; o Gerente aprova ou rejeita item a item.
  - Manter uma lista de **formas antigas aceitas** (versionada no repositório) para o verificador não sinalizar de novo.
  - Aplicar as correções aprovadas por um **arquivo de correções** versionado (`data/`), aplicado pelo importador depois da normalização, para que reimportar a fonte não desfaça as correções; a fonte original permanece intacta.
  - Verificação ortográfica local (sem enviar as letras para serviços externos) e regras próprias para os padrões de erro da fonte.
- **Origem:** feedback do Gerente no Portão 3 da 004; absorve o item "revisar o relatório" de `specs/pendencias.md` e o "feature futura de edição de letras" (sem edição pelo app por ora).

## Roteiro original (ainda sem spec)
- **Busca por título e lista de hinos** para o operador (antes numerada como 005).
- **Telas separadas** de operador e de projeção (antes 006); a arquitetura do front já foi preparada para isso.
- **Publicação na igreja:** como o app roda fora do ambiente de desenvolvimento (o backend não serve mais a tela; o app precisa de Java, Node e Docker hoje).
- **Autoria dos hinos:** hoje removida do texto e não gravada; poderia virar uma coluna e aparecer em algum lugar discreto.
- **Futuro da visão do produto:** lista/ordem de hinos do culto; controle remoto pelo celular.

## Ordem sugerida pelo po
1. **A** (hinos longos): afeta direto a projeção, que é a prioridade número 1 da constituição.
2. **B** (revisão das letras): melhora a qualidade do que já está no telão.
3. Busca por título e lista; telas separadas; publicação.

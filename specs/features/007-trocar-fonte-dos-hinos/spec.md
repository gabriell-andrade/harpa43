# 007 — Trocar a fonte dos hinos

**Status:** Aprovada (2026-12-30)

## Contexto e problema
A fonte atual dos hinos (Adonias1992, `data/hinos-v3.json`, feature 004) tem muitos erros de digitação, como dígito no lugar de letra. Corrigir à mão pela revisão da feature 006 daria trabalho demais. Em 2026-12-30 o Gerente decidiu trocar para a fonte DanielLiberato (`harpa_crista_640_hinos.json`, repositório `DanielLiberato/Harpa-Crista-JSON-640-Hinos-Completa`).

Levantamento de 2026-12-30, só por contagens (não conferido no banco):

| Medida | Atual | Nova |
|---|---|---|
| Hinos com dígito no lugar de letra | 16 | 0 |
| Hinos com palavra que só aquela fonte tem (indício de erro) | 511 | 94 |
| Títulos todos em maiúsculas | 637 | 0 |
| Hinos / hinos vazios | 640 / 0 | 640 / 0 |

Não há API pública viva com os hinos: as fontes encontradas são arquivos estáticos.

Riscos aceitos ou conhecidos: a fonte nova não declara licença e não diz de qual site tirou o texto (mesmo risco de direitos autorais já registrado na constituição); ela ainda tem erros; e traz um coro só por hino.

## Objetivo
Projetar os 640 hinos com um texto bem escrito, sem o Gerente precisar revisar hino por hino.

## Usuários / atores
- Operador da projeção.
- Gerente do Time, que confere o resultado.

## Histórias de usuário
- HU-01: Como operador, quero que as letras venham bem escritas, para projetar sem erros visíveis para a igreja.
- HU-02: Como Gerente, quero saber o que mudou na estrutura dos hinos com a troca, para conferir só os casos que merecem atenção.

## Critérios de aceite
- CA-01 (HU-01): Dado o ambiente no ar, quando a importação roda, então os 640 hinos ficam com o texto da fonte nova, sem duplicar hinos nem blocos; o que não puder ser importado é listado pelo número, com o motivo.
- CA-02 (HU-01): Rodar a importação de novo não muda nada.
- CA-03 (HU-01): Nenhum hino projetado tem marcação de página (como `<br>`), linha vazia, linha de autoria ou número na frente do título.
- CA-04 (HU-01): Nenhum texto da fonte antiga sobra no banco.
- CA-05 (HU-01): Um hino com coro mostra estrofe, coro, estrofe, coro; um hino sem coro mostra só as estrofes.
- CA-06 (HU-02): A importação entrega uma lista, só com números de hino e contagens, dos hinos cuja estrutura mudou em relação à fonte antiga (quantidade de estrofes, presença ou quantidade de coros).
- CA-07 (HU-01): Arquivo inválido ou banco desligado: mensagem clara em português e banco intacto.
- CA-08 (HU-01): O Gerente confere na tela pelo menos os hinos 1, 7, 32, 100, 300 e 640.

## Regras de negócio
- RN-01: O arquivo da fonte nova fica versionado no projeto, em versão fixa, com registro de origem, data e ausência de licença. A importação não baixa nada.
- RN-02: O arquivo da fonte nunca é editado à mão.
- RN-03: O coro se repete depois de cada estrofe (regra atual).
- RN-04: A autoria não aparece na projeção.
- RN-05: A linguagem de época é mantida; a importação não corrige texto.
- RN-06: Ninguém copia ou imprime letras em listas, relatórios, testes ou mensagens de commit.

## Fora de escopo
- Revisar ou corrigir as letras da fonte nova.
- Gravar a autoria dos hinos.
- Atualização automática da fonte.
- Mudanças na tela de projeção.

## Decisões do Gerente (2026-12-30)
1. **Feature 006:** desfeita (commits revertidos) antes da execução da 007. A 007 parte do código sem a ferramenta de revisão.
2. **Hinos com mais de um coro:** aceitar a fonte nova, com um coro só, e listar esses hinos (CA-06) para o Gerente conferir na tela.
3. **Hino 403** (a fonte pôs a estrofe 2 dentro do coro): a importação separa a estrofe, sem mudar palavras.
4. **Arquivo da fonte antiga:** sai do projeto; fica só no histórico do Git.
5. **Banco novo:** começa sem hinos até rodar a importação (deixa de vir com os hinos 7 e 467).

## Dúvidas em aberto
Nenhuma.

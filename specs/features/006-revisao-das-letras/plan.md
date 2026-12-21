# Plano técnico — 006 Revisão das letras e do português

**Status:** Aprovado (2026-12-21)

## Resumo da solução
A revisão vira uma **camada de correções versionada**, aplicada pelo importador sobre a fonte, que continua intocada. O pipeline de hoje (limpeza → autoria → fusão de grupos → título → validação → suspeitos → expansão do coro) ganha um passo novo, **aplicar correções**, entre a fusão de grupos e a expansão do coro. Como nesse ponto o coro ainda é **um grupo só** (a expansão vem depois), uma correção num coro vale automaticamente para todas as cópias, e a detecção encontra o erro uma vez só (requisito 11).

Três arquivos novos em `data/`, versionados: `correcoes.json` (correções de trecho, títulos finais e achados aceitos como estão), `formas-antigas.txt` (palavras aceitas em todos os hinos) e o dicionário pt-BR em formato Hunspell (`data/dicionario/`), usado localmente para achar erros de ortografia.

Um comando novo, `.\revisar-letras`, roda o mesmo pipeline **direto dos arquivos** (fonte + correções, sem banco), lista os achados com trecho curto e posição, incorpora as decisões que o Gerente escreveu no lote anterior e gera o próximo lote, em Markdown, dentro de `.dev/revisao/`. Depois o Gerente roda `.\importar-hinos` para levar as correções ao banco. Os relatórios dos dois comandos guardam histórico com data e não são sobrescritos por execução sem mudança (lição da 004). Nenhum arquivo, relatório ou lote mostra linha inteira de hino: só o trecho curto em volta do problema.

Não muda: banco (sem migration), API, front.

## Componentes afetados (com caminhos)
```
data/
├── correcoes.json                (novo, versionado: começa vazio; recebe a rodada 1)
├── formas-antigas.txt            (novo, versionado: lista inicial)
├── dicionario/pt_BR.aff, pt_BR.dic, README.md   (novo, versionado: origem, commit, SHA-256, licença)
├── README.md                     (alterado: camada de correções, formas antigas, dicionário)
└── hinos-v3.json                 (NÃO muda: SHA-256 conferido pelo QA)

backend/pom.xml                   (alterado: + org.apache.lucene:lucene-analysis-common, Hunspell em Java puro)
backend/src/main/java/com/adbelem43/harpa/importer/
├── text/Excerpt.java                         (novo: trecho curto, diff de linha em trecho; função pura)
├── normalize/Suspect.java                    (alterado: + início e fim do trecho problemático na linha)
├── normalize/SuspectDetector.java            (alterado: devolve a posição do achado; regras e contagens iguais)
├── normalize/ChorusExpander.java             (alterado: + expandWithOrigin, bloco da tela → grupo de origem)
├── normalize/HymnNormalizer.java             (alterado: normalize(source, corrections); suspeitos antes e depois)
├── normalize/NormalizedHymn.java             (alterado: + suspectsBefore, appliedCorrections, ineffectiveCorrections; javadoc corrigido)
├── correction/Corrections.java               (novo: modelo do correcoes.json — titles, corrections, accepted)
├── correction/CorrectionsFile.java           (novo: leitura/escrita do JSON, validação, formatação estável)
├── correction/CorrectionApplier.java         (novo: aplica as correções de um hino nos grupos e no título; função pura)
├── correction/CorrectionOutcome.java         (novo: aplicada | sem efeito | ambígua | inválida, com motivo)
├── HymnImportService.java                    (alterado: recebe as correções; describeDifferences em trechos; limite 1..640 num lugar só)
├── ImportProperties.java                     (alterado: + corrections, + reportDir)
├── HymnImportRunner.java                     (alterado: lê correções antes de abrir a transação; histórico do relatório)
├── ImportReport.java / ImportReportWriter.java (alterados: seções "Correções" e "Antes e depois"; nenhum verso inteiro; remove parâmetro `level` sem uso)
├── report/ReportHistory.java                 (novo: grava relatório com data; não grava se igual ao último; atualiza o fixo só quando houve mudança)
└── review/
    ├── Finding.java, Category.java, Confidence.java   (novos)
    ├── FindingDetector.java                  (novo: achados a partir dos suspeitos + títulos duvidosos + ortografia)
    ├── SuggestionRules.java                  (novo: sugestão só nas categorias seguras; função pura)
    ├── spelling/Tokenizer.java               (novo: palavras de uma linha, com hífen e apóstrofo)
    ├── spelling/OldForms.java                (novo: leitura/escrita de formas-antigas.txt)
    ├── spelling/SpellingDictionary.java      (novo: interface "a palavra existe?")
    ├── spelling/HunspellDictionary.java      (novo: implementação com Lucene Hunspell)
    ├── spelling/SpellingChecker.java         (novo: palavras desconhecidas menos formas antigas)
    ├── ReviewState.java                      (novo: cruza achados com correções, aceitos e formas antigas)
    ├── LotWriter.java / LotParser.java       (novos: lote em Markdown, ida e volta)
    ├── DecisionIncorporator.java             (novo: decisões do lote → correcoes.json e formas-antigas.txt, tudo ou nada)
    ├── ReviewReportWriter.java               (novo: relatório por categoria, antes e depois)
    └── ReviewCli.java                        (novo: main sem Spring, códigos de saída 0/1/2)
backend/src/test/java/.../importer/...        (testes novos e alterados, ver "Testes")
backend/src/test/resources/importer/          (fixtures fictícias novas: hinos, correções, formas antigas, dicionário mínimo, lotes)

scripts/revisar-letras.ps1 + revisar-letras.cmd   (novos, padrão dos scripts atuais, ASCII)
scripts/importar-hinos.ps1                         (alterado: passa correções e pasta de relatórios; não apaga mais o relatório fixo)

CLAUDE.md, specs/00-constituicao.md               (DOC-01, antes do architect)
```

## Modelo de dados (alto nível)
**Banco: sem mudança.** Sem migration; o dba não participa. O texto corrigido entra em `hymn.title` e `hymn_block.lines` pelo importador, como hoje.

### Posição de um trecho
- `hino`: número do hino.
- `bloco`: posição do bloco **na ordem da fonte, antes da expansão do coro**, começando em 1. É a mesma numeração do relatório da 004. O coro tem uma posição só, por mais cópias que tenha na tela. O lote mostra também os blocos correspondentes na tela (ex.: `bloco 2 (coro; na tela: 2, 4, 6, 8)`).
- `linha`: posição da linha no bloco, começando em 1.

### `data/correcoes.json` (versionado; exemplo com palavras inventadas)
```json
{
  "versao": 1,
  "titulos": [
    { "hino": 9001, "de": "Título Formatado Hoje", "para": "Título Final", "motivo": "TITULO_DUVIDOSO: tem hífen", "lote": "2026-12-22-01" }
  ],
  "correcoes": [
    { "hino": 9001, "bloco": 2, "linha": 3, "de": "zumboLária", "para": "zumbo Lária", "ocorrencia": 1, "motivo": "PALAVRA_COLADA", "lote": "2026-12-22-01" }
  ],
  "aceitos": [
    { "hino": 9001, "bloco": 1, "linha": 1, "categoria": "ORTOGRAFIA", "trecho": "trolim", "lote": "2026-12-22-01" }
  ]
}
```
Regras:
- **Correção de trecho:** troca a `ocorrencia`-ésima ocorrência (padrão 1) de `de` na linha por `para`. Comparação exata (maiúsculas e acentos contam). Várias correções na mesma linha são aplicadas na ordem do arquivo, cada uma sobre o resultado da anterior.
- **Título:** `de` é o título como o `TitleFormatter` o deixa hoje; `para` é o título final. Se `de` não bate com o título atual, a correção fica sem efeito.
- **Resultado de cada correção:** `aplicada`; `sem efeito` (hino, bloco ou linha não existe, ou `de` não aparece na ocorrência pedida); `inválida` (a linha ficaria vazia, `para` traz quebra de linha, ou `de` é a linha inteira). Sem efeito e inválida **não são aplicadas** e saem nos relatórios com o motivo (requisito 5). Nenhuma derruba a importação.
- **Arquivo malformado** (JSON inválido, campo obrigatório faltando, número fora de 1..640): a importação falha **antes** de abrir a transação, com a mensagem do erro e nada gravado.
- **Quantidade de linhas não muda:** a correção mexe dentro da linha; não quebra nem junta linhas (DT-06). Assim as posições ficam estáveis entre a fonte, as correções e os achados.
- **Escrita estável:** quem grava o arquivo (o incorporador) ordena por hino, bloco e linha (mantendo a ordem relativa na mesma linha), com indentação de 2 espaços, UTF-8 sem BOM e `\n`, para o diff no Git ficar limpo.
- `aceitos` não muda a importação: só tira o achado da lista de revisão. Se a fonte mudar e o trecho não bater mais, o achado volta (comportamento esperado).

### `data/formas-antigas.txt` (versionado)
- Uma palavra por linha, comparação sem diferenciar maiúsculas (pt-BR) e **com** acentos; `#` inicia comentário (linha inteira ou no fim da linha); linhas vazias ignoradas.
- Lista inicial (backend escreve; só palavras, nenhum verso): pronomes e verbos de tratamento antigo (vós, vosso, vossa, ide, vinde, sede, credes...), "mui", formas com apóstrofo usadas no hinário (p'ra, p'lo, d'Ele...), terminações de mesóclise que o tokenizador separa por hífen (ei, ás, á, emos, eis, ão, ia, ias, íamos...), com comentário de origem.
- O incorporador acrescenta as decisões "forma antiga" numa seção `# acrescentadas na revisão`, em ordem alfabética, sem repetir e sem mexer nas linhas existentes.

### Dicionário (`data/dicionario/`)
Arquivos `.aff` e `.dic` pt-BR em formato Hunspell, de versão fixa, com `README.md` igual ao do `data/` (origem, commit, data, tamanho, SHA-256, licença). Ver DT-03 e a decisão pendente do Gerente.

### Arquivos de trabalho (em `.dev/`, fora do Git)
- `.dev/revisao/achados.md`: lista completa dos achados pendentes (hino, bloco, linha, trecho, categoria, confiança, sugestão). É regerada a cada execução, porque é uma lista e não um relatório.
- `.dev/revisao/lote-atual.md`: o lote para o Gerente preencher. Depois de incorporado, vai para `.dev/revisao/lotes/lote-<data>.md`.
- `.dev/revisao/relatorios/revisao-<data>.md` (histórico) e `.dev/revisao-letras.md` (o último relatório que teve mudança).
- `.dev/importacao/importacao-<data>.md` (histórico) e `.dev/importacao-hinos.md` (o último que teve mudança, mesmo caminho de hoje).

## Contratos de API
Nenhuma rota nova ou alterada. `GET /hinos/{numero}` passa a devolver o texto corrigido porque o banco o terá.

### Contrato da linha de comando (substitui a API nesta feature)
**`.\revisar-letras`** (`scripts/revisar-letras.ps1`, atalho `revisar-letras.cmd`; termina sozinho; não precisa de banco nem de Docker; precisa de Java 21; empacota o backend como o `.\importar-hinos`)

| Parâmetro | Padrão | O quê |
|---|---|---|
| `-Hinos` | 50 | quantos hinos entram no próximo lote |
| `-Confianca` | a mais alta que ainda tem pendência | `alta`, `media`, `baixa` ou `todas` |
| `-Categoria` | todas | filtra o lote por uma categoria (ex.: `TITULO_DUVIDOSO`) |
| `-SoIncorporar` | não | só incorpora o lote preenchido, sem gerar outro |

Passos de uma execução:
1. Lê a fonte, `correcoes.json`, `formas-antigas.txt` e o dicionário. Arquivo malformado → sai com 1 e não grava nada.
2. Se existe `lote-atual.md` com decisões preenchidas: valida **todas**. Havendo erro (código desconhecido, `C` sem correção, correção igual ao trecho), lista os erros com o ID do achado, sai com 1 e não grava nada; o lote fica como está para o Gerente consertar. Sem erro: grava `correcoes.json` e `formas-antigas.txt` juntos (escreve em arquivo temporário e troca no fim) e arquiva o lote. Decisão de um achado que não existe mais (a fonte ou as correções mudaram) é ignorada e listada como "decisão obsoleta".
3. Roda o pipeline com as correções e calcula os achados: brutos (sem nada aplicado), corrigidos, aceitos, formas antigas e pendentes.
4. Grava `achados.md`, o relatório (com a regra do histórico) e o novo `lote-atual.md` (se houver pendência no filtro).
5. Mostra no terminal o resumo por categoria e o lembrete: "rode .\importar-hinos para levar as correções ao banco".

Códigos de saída: 0 concluído; 1 falha (arquivo malformado, lote com erro, dicionário ausente); 2 parâmetro obrigatório ausente (chamada direta do Java).

**Formato do lote** (um bloco por achado, fácil de editar no VS Code):
```
### A-0007 · hino 9001 · bloco 2 (coro; na tela: 2, 4, 6) · linha 3 · PALAVRA_COLADA · alta
- trecho: «zumboLária»
- sugestão: «zumbo Lária»
- decisão:
- correção:
```
Decisões: `S` aceita a sugestão; `C` corrige com o texto de `correção` (substitui o trecho mostrado); `A` aceita como está; `F` aceita como forma antiga (só ortografia; vale para todos os hinos); vazio = pula, o achado volta no próximo lote. Título duvidoso aparece com o título da fonte e o título formatado atual; `S` mantém o formatado, `C` define o título final. O cabeçalho do lote explica os códigos. O ID e a posição no cabeçalho do achado são a chave da decisão; o Gerente não mexe neles.

**`.\importar-hinos`** (muda por dentro, a linha de comando é a mesma): passa `--harpa.import.corrections=data\correcoes.json` e `--harpa.import.report-dir=.dev`. Se `correcoes.json` não existir, importa sem correções e avisa no relatório. O resumo no terminal ganha "Correções aplicadas: N (títulos: M); sem efeito: K".

## Front-end
Sem mudança. O Gerente confere as correções pela tela atual (http://localhost:5143) no Portão 3.

## Categorias, confiança e sugestões
| Categoria | Origem | Confiança | Sugestão (só quando segura, decisão 2) |
|---|---|---|---|
| TITULO_DUVIDOSO | dúvidas do `TitleFormatter` (35 hoje) | alta | o título formatado atual |
| LETRA_SOLTA | regra da 004 | alta | junta a consoante à palavra seguinte com apóstrofo reto (`p ra` → `p'ra`), DT-08 |
| PONTUACAO_NO_INICIO | regra da 004 | alta | tira a pontuação do início; se a linha anterior do bloco não termina em pontuação, leva para o fim dela (duas correções, uma por linha) |
| ASPAS_DESBALANCEADAS | regra da 004 | alta | se o bloco tem uma única aspa, removê-la; senão "revisar" |
| PALAVRA_COLADA | regra da 004 | alta | espaço entre a minúscula e a maiúscula |
| CARACTERE_ESTRANHO | regra da 004 | alta | remover o caractere (e espaço duplo que sobrar); caractere de substituição `\uFFFD` → "revisar" |
| EXCLAMACAO_NA_PALAVRA | regra da 004 (`!` no lugar de letra) | alta | "revisar" |
| ORTOGRAFIA | palavra fora do dicionário e fora das formas antigas | média se começa com minúscula; baixa se começa com maiúscula no meio da linha (provável nome próprio) | "revisar" |

- As regras e contagens da 004 não mudam: o `SuspectDetector` só passa a informar **onde** na linha está o problema. Por isso a coluna "brutos" bate com o relatório da 004 nas categorias que já existiam (CA 1).
- BLOCO_LONGO, ESTROFE_SEM_NUMERO e POSSIVEL_AUTORIA continuam no relatório da importação, mas **não entram** na lista de revisão: são estrutura (a 005 já trata o bloco longo) e não ortografia ou tipografia; corrigi-los exigiria apagar ou mover linhas (DT-06). Ver perguntas.
- **Ortografia:** o tokenizador separa palavras por espaço e pontuação; partes de hífen (ênclise e mesóclise) são checadas uma a uma; formas com apóstrofo são checadas inteiras. Uma palavra é aceita se o dicionário a conhece como está ou em minúsculas, ou se está em `formas-antigas.txt`. Números e palavras de uma letra permitidas (a, e, o, à, é, ó) não são checados.
- **Coro:** detecção e correção acontecem nos grupos antes da expansão, então um erro de coro gera **um** achado e a correção muda todas as cópias. Hinos com mais de um coro têm grupos diferentes, tratados separadamente. Conferido na fonte (só contagem): 432 hinos com coro, até 6 grupos de coro por hino, **nenhum** hino com dois grupos de coro idênticos; o hino 7 tem um grupo de coro que vira 4 cópias.

## Trecho curto (regra para todas as saídas)
Função pura `Excerpt` usada em lotes, listas, relatórios e `correcoes.json`:
- parte das palavras tocadas pelo problema e acrescenta no máximo uma palavra de cada lado, até **3 palavras e 40 caracteres**;
- **nunca** devolve a linha inteira; se só cabe a linha inteira, corta o contexto e fica só a palavra do problema (uma palavra isolada não é verso);
- calcula a `ocorrencia` do trecho na linha, para a correção ser inequívoca.
- O relatório da importação passa a usar trechos nas seções que hoje mostram linhas inteiras: linhas suspeitas, diferenças dos atualizados (`bloco N, linha L: «antes» → «depois»`, com o trecho que mudou), autoria colada, fusão de coro (só a quantidade de linhas) e aspas soltas removidas.
- O texto da correção (`para`) é escolha do Gerente: o incorporador não o recusa, só avisa no terminal quando passa de 40 caracteres. O que nunca entra é `de` igual à linha inteira (validação).

## Relatório (requisito 7) e histórico
Os dois comandos usam `ReportHistory`:
1. Gera o texto do relatório; o cabeçalho tem data e hora.
2. Compara com o relatório mais recente do histórico **ignorando a linha de data**. Se é igual, não grava nada e avisa: "sem mudanças desde <arquivo>".
3. Se é diferente, grava `<pasta>/<nome>-<aaaaMMdd-HHmmss>.md`.
4. O arquivo fixo (`.dev/importacao-hinos.md` ou `.dev/revisao-letras.md`) só é atualizado quando a execução **teve mudança** (importação: hinos novos ou atualizados; revisão: decisões incorporadas ou contagens diferentes) ou quando ainda não existe. Uma importação sem mudança nunca apaga o relatório da que mudou (pendência da 004).
5. Falha também vai para o histórico, mas não substitui o fixo.

Conteúdo do relatório da revisão: tabela por categoria com **brutos (antes) | corrigidos | aceitos | formas antigas | pendentes (depois)**, correções aplicadas, sem efeito e inválidas (com posição e trecho), decisões incorporadas nesta execução, decisões obsoletas, e o lote gerado (quantos achados e hinos). O relatório da importação ganha a seção "Correções" (aplicadas, títulos aplicados, sem efeito e inválidas, com posição e trecho) e a tabela "Linhas suspeitas: antes e depois" por categoria.

O `importar-hinos.ps1` deixa de apagar o relatório fixo antes de rodar; para saber se o Java nem chegou a rodar, olha o código de saída e o log (`.dev/importar-hinos.log`), como já faz.

## Testes (requisito 9)
Tudo com dados **fictícios** (hinos de número 9001+, palavras inventadas, dicionário Hunspell mínimo de teste com poucas palavras inventadas). Nenhuma letra real em teste, fixture, relatório de agente ou mensagem de commit.
- **Funções puras:** `Excerpt` (contexto, limite de 3 palavras/40 caracteres, nunca linha inteira, ocorrência); `SuspectDetector` (posições; contagens dos testes atuais intactas); `ChorusExpander.expandWithOrigin`; `CorrectionApplier` (aplicada; sem efeito por posição inexistente e por `de` ausente; ocorrência 2; duas correções na mesma linha; inválida por linha vazia e por `de` = linha inteira; título aplicado e sem efeito; correção em coro muda todas as cópias de um hino com a estrutura do hino 7 — v c v v v → 4 cópias; hino com dois coros: corrigir um não muda o outro); `Tokenizer` (hífen, apóstrofo, pontuação, números); `SpellingChecker` (palavra da lista de formas antigas não é sinalizada; palavra inexistente fora da lista é sinalizada; minúscula/maiúscula); `SuggestionRules` (cada categoria, inclusive os casos "revisar"); `FindingDetector` (um achado por erro de coro); `ReviewState` (brutos, corrigidos, aceitos, formas antigas, pendentes); `LotWriter`/`LotParser` (ida e volta; cada código; erros de preenchimento); `DecisionIncorporator` (tudo ou nada, decisão obsoleta, ordem estável, forma antiga sem repetição e sem mexer nas linhas existentes); `ReportHistory` (não grava igual; fixo só com mudança; falha não substitui o fixo); `ImportReportWriter` (nenhuma seção mostra linha inteira de um hino fictício com linhas de 6 palavras).
- **Integração (Testcontainers):** importar com correções → banco com texto e título corrigidos; importar de novo → nada volta, mesmo total de hinos e blocos, "Atualizados: 0"; correção sem efeito aparece no relatório e não é aplicada; coro corrigido em todas as cópias no banco; `correcoes.json` malformado → falha antes de gravar, banco igual; erro no meio da gravação com correções → rollback (nada gravado); sem o arquivo de correções → importa como hoje.
- **Linha de comando:** `ReviewCli` com fixtures em pasta temporária: gera lote; com lote preenchido, incorpora e gera o próximo; lote com erro → saída 1 e arquivos intactos; parâmetro ausente → saída 2.
- **Arquivo real (QA, só números):** brutos por categoria do `.\revisar-letras` comparados com as contagens do relatório da importação e da spec; contagem de achados de ortografia por confiança; SHA-256 do `hinos-v3.json` igual ao do `data/README.md`; verificação automática de que nenhuma saída contém linha inteira (o próprio `ReviewCli` informa "trechos que cobrem linha inteira: 0"); `.\importar-hinos` duas vezes seguidas (a segunda sem mudança e sem sobrescrever o fixo); `.\dev` sobe normalmente.

## Ordem sugerida de execução
Fase A, mecanismo (time):
1. **DEVOPS-01** (depende da decisão do Gerente sobre o dicionário): baixar o dicionário pt-BR em versão fixa para `data/dicionario/`, com `README.md` (origem, commit, data, tamanho, SHA-256, licença).
2. **BACK-01**: `Excerpt`, posição no `SuspectDetector`, relatório da importação sem linhas inteiras, `describeDifferences` em trechos; limpezas da 004 (parâmetro `level`, javadoc de `NormalizedHymn`, limite 1..640 num lugar só, registrar `TransactionTemplate` na decisão técnica — ver DT-11). Testes.
3. **BACK-02**: modelo e leitura/validação do `correcoes.json`, `CorrectionApplier`, `expandWithOrigin`, `HymnNormalizer` com correções e suspeitos antes/depois. `data/correcoes.json` vazio (`titulos`, `correcoes` e `aceitos` vazios). Testes puros.
4. **BACK-03**: importador com correções (propriedade nova, seções do relatório, `ReportHistory`) e testes de integração.
5. **BACK-04**: dependência Lucene, `HunspellDictionary`, `Tokenizer`, `OldForms`, `SpellingChecker`, `data/formas-antigas.txt` inicial. Testes com dicionário fictício mínimo.
6. **BACK-05**: `FindingDetector`, `SuggestionRules`, `ReviewState`, lote (escrita, leitura, incorporação), relatório da revisão. Testes.
7. **BACK-06**: `ReviewCli` e teste.
8. **DEVOPS-02**: `revisar-letras.ps1` + `.cmd`; `importar-hinos.ps1` (correções, pasta de relatórios, não apaga mais o fixo); `data/README.md`. Testar os dois comandos rodando de verdade.
9. **QA-01**: validação no arquivo real (só números, lista acima) e bateria do backend.

**Pausa planejada (não é relatório parcial):** o scrum-master devolve ao po "mecanismo pronto, aguardando a rodada 1". O po conduz a rodada 1 com o Gerente: o Gerente roda `.\revisar-letras -Categoria TITULO_DUVIDOSO` e depois `.\revisar-letras -Confianca alta`, preenche `.dev/revisao/lote-atual.md`, roda de novo para incorporar, repete até não haver pendência de alta confiança, e roda `.\importar-hinos`.

Fase B, fechamento (time):

10. **QA-02**: confere a rodada 1 (só números): títulos duvidosos pendentes = 0 e 35 títulos aplicados no banco; pendentes de alta confiança = 0; correções sem efeito e inválidas = 0; reimportação sem mudança; nos hinos com coro corrigido, todas as cópias do coro iguais no banco (consulta de contagem de blocos de coro distintos por hino, sem selecionar `lines`); lista de números de hinos com correção para o roteiro do Portão 3 (pelo menos 5).
11. **Commit da rodada 1** (scrum-master): `data/correcoes.json` e `data/formas-antigas.txt`, mensagem `feat(006): rodada 1 de correções` sem nenhum trecho de letra.
12. **DOC-01** (devops em AVULSO, pedido diretamente pelo po, antes do architect; lição da 003): `CLAUDE.md` (tabela de comandos com `.\revisar-letras` e parâmetros; fluxo de decisão; "Estado atual": correções versionadas aplicadas pelo importador; relatórios com histórico em `.dev/importacao/` e `.dev/revisao/relatorios/`) e constituição (tabela de stack: dicionário Hunspell via Lucene; arquitetura: camada de correções aplicada antes da expansão do coro; posição `bloco` = ordem da fonte). `specs/licoes.md` e `specs/pendencias.md` ficam com o po no fechamento, como de costume.
13. **Revisão do architect.**

## Decisões técnicas
- **DT-01: correções aplicadas entre a fusão de grupos e a expansão do coro.** Motivo: nesse ponto o coro é um grupo só, então a correção vale para todas as cópias sem código extra e a detecção acha o erro uma vez (req. 11); a limpeza já rodou (req. 5: "depois da normalização"). Descartado: aplicar depois da expansão (exigiria achar e tratar as cópias à mão, com risco de corrigir só uma).
- **DT-02: posição = hino, bloco na ordem da fonte (antes da expansão), linha; mais `de` e `ocorrencia`.** Motivo: é a numeração do relatório da 004 e não depende da expansão; `de` + `ocorrencia` detecta quando a fonte mudou (correção sem efeito) e evita ambiguidade. O lote mostra também os blocos da tela. Descartado: posição pelo bloco da tela (o coro teria várias posições) e busca do trecho no hino inteiro (aplicaria no lugar errado em silêncio).
- **DT-03: ortografia com dicionário Hunspell pt-BR local, lido pela biblioteca Lucene (`lucene-analysis-common`, Java puro).** Motivo: verificação local (spec), sem serviço externo nem biblioteca nativa; o formato Hunspell é o padrão dos dicionários livres (o do LibreOffice/VERO, por exemplo). **Decisão do Gerente:** fonte e licença do dicionário (ver abaixo). Descartado: LanguageTool (pesado, traz gramática, que está fora do escopo) e lista de palavras sem flexões (falso alarme em toda conjugação).
- **DT-04: `.\revisar-letras` roda direto dos arquivos (fonte + correções), sem banco.** Motivo: usa exatamente o pipeline do importador, então os achados são os dos dados importados; não depende de Docker e mantém as posições antes da expansão (o banco só tem os blocos expandidos). Ver pergunta 3.
- **DT-05: `ReviewCli` é um `main` sem Spring, chamado pelo jar com `PropertiesLauncher` (`-Dloader.main=...`).** Motivo: o contexto Spring exige banco (Flyway, repositórios) e a revisão não precisa dele. **Alternativa se o launcher não funcionar no Boot 4.0.5:** perfil `review` do Spring com o banco no ar, como o `import` (o backend confirma na BACK-06 e registra).
- **DT-06: correção não muda a quantidade de linhas.** Motivo: posições estáveis entre fonte, correções e achados; conferido na fonte (só contagem): as 77 linhas com palavra colada têm mediana de 28 caracteres, igual à média geral (26), ou seja, quase todas são palavras coladas e não dois versos numa linha. Descartado nesta feature: quebrar e juntar linhas (se a rodada achar versos colados de verdade, vira pendência).
- **DT-07: lote em Markdown, um bloco por achado, com códigos S/C/A/F.** Motivo: decisão 1 do Gerente; Markdown edita bem no VS Code e não sofre com vírgulas e aspas como CSV, nem com `|` como tabela. Validação tudo ou nada: lote com erro não grava nada.
- **DT-08: sugestão de letra solta = juntar com apóstrofo reto (`p'ra`).** Motivo: é a forma dominante na própria fonte (contagem: `p'ra` 350, `pra` 24, `p’ra` 3, `p ra` 14). Descartado: sugerir `pra` (minoria) ou deixar sem sugestão (a decisão 2 lista letra solta como segura).
- **DT-09: relatórios com histórico datado + arquivo fixo só com mudança, comparando sem a data.** Motivo: lição da 004 (o fixo não pode ser sobrescrito por execução sem mudança) e o caminho de hoje (`.dev/importacao-hinos.md`) continua valendo. Descartado: só histórico (o Gerente teria de procurar o arquivo certo) e só o fixo (perde a primeira execução).
- **DT-10: nenhuma saída mostra linha inteira; trecho de até 3 palavras/40 caracteres.** Motivo: regra do `CLAUDE.md` e CA 9; vale também para o relatório da importação, que hoje mostra linhas inteiras. Descartado: manter o relatório da 004 como está (ele é um dos relatórios que a spec cobre).
- **DT-11: a importação continua com `TransactionTemplate` (não `@Transactional`).** Motivo: registra a pendência do architect da 004; as correções são lidas e validadas antes de abrir a transação, e a gravação continua numa transação só.
- **DT-12: confiança da ortografia por maiúscula/minúscula.** Motivo: palavra com maiúscula no meio da linha que o dicionário não conhece costuma ser nome próprio bíblico (baixa); com minúscula, é mais provável erro (média). Ortografia não entra na rodada 1 (req. 8), então isso só ordena as rodadas seguintes.

## Riscos e impactos
- **Volume de ortografia desconhecido:** o dicionário é moderno (pós-Acordo de 1990); grafias de época (acento diferencial, trema) e nomes bíblicos vão aparecer como achados. Mitigação: não entra na rodada 1; o QA-01 informa a contagem por confiança; cada "forma antiga" decidida vale para todos os hinos, então o volume cai rápido.
- **Tempo do Gerente na rodada 1:** 35 títulos + cerca de 200 achados de alta confiança (contagens da 004: 22 + 15 + 24 + 77 + 66, mais `!` na palavra). Mitigação: sugestão pronta na maioria (`S`), lotes por categoria, decisão vazia pula.
- **Pausa no meio da execução:** a rodada 1 depende do Gerente; a execução tem duas fases e uma pausa planejada (ver ordem).
- **Formato do relatório da importação muda** (trechos em vez de linhas inteiras): quem lia o relatório da 004 vê menos texto; a posição (hino, bloco, linha) continua lá.
- **`PropertiesLauncher` no Spring Boot 4:** se não funcionar, o `.\revisar-letras` passa a exigir o banco no ar (DT-05).
- **Dicionário no repositório:** alguns MB a mais no Git (o `.dic` pt-BR tem ordem de 4 a 5 MB) e uma licença nova a registrar (ver decisão).
- **Gerente digitando verso inteiro como correção:** possível; o comando avisa quando `para` passa de 40 caracteres, mas grava (a escolha é dele).
- **Mudança de código do normalizador no futuro** pode deslocar blocos e linhas; as correções afetadas aparecem como "sem efeito", nunca aplicadas no lugar errado.
- **Commits:** mensagens e diffs de `correcoes.json` só com trechos; o scrum-master não cita trechos nas mensagens.

## Rastreabilidade
| CA | Onde é atendido | Como será testado |
|---|---|---|
| 1. Lista com categorias e colunas; brutos batem com a 004 | `FindingDetector`, `SuspectDetector` (regras intactas), `LotWriter`, `achados.md`, `ReviewCli` | testes de `FindingDetector`/`LotWriter`; testes atuais do `SuspectDetector` intactos; QA-01 compara contagens no arquivo real |
| 2. Forma antiga não sinaliza; palavra inexistente sinaliza | `SpellingChecker`, `OldForms`, `formas-antigas.txt` | testes com dicionário e palavras fictícias |
| 3. Correção aplicada no banco; reimportar mantém; sem duplicar | `CorrectionApplier`, `HymnNormalizer`, `HymnImportService` | integração: importar, reimportar, contar hinos e blocos; QA-02 reimportação real |
| 4. 35 títulos com título final aplicado | `titulos` no `correcoes.json`, `CorrectionApplier`, lote de títulos | teste de título aplicado; QA-02 (pendentes = 0, títulos aplicados); Gerente na tela |
| 5. Correção sem efeito no relatório e não aplicada | `CorrectionOutcome`, seções "Correções" dos dois relatórios | testes puros e de integração |
| 6. Erro de coro uma vez na lista; correção em todas as cópias | DT-01, `FindingDetector`, `CorrectionApplier`, `expandWithOrigin` | teste com hino fictício na estrutura do hino 7 (4 cópias) e com dois coros; integração no banco; QA-02 por contagem |
| 7. `hinos-v3.json` idêntico | nada escreve na fonte; correções em arquivo próprio | QA-01 e QA-02: SHA-256 igual ao do `data/README.md` |
| 8. Antes e depois; não sobrescrito sem mudança | `ReviewReportWriter`, `ImportReportWriter`, `ReportHistory` | testes de `ReportHistory`; QA-01 roda cada comando duas vezes |
| 9. Nenhuma saída com versos inteiros | `Excerpt` (DT-10) em todas as saídas; validação de `de` | testes de `Excerpt` e dos relatórios; `ReviewCli` informa "trechos com linha inteira: 0"; architect revisa mensagens de commit |
| 10. Gerente confere 5 hinos corrigidos e os 35 títulos | dados no banco após a rodada 1 | QA-02 entrega a lista de números; roteiro do Portão 3 |
| 11. `mvnw test` passa; `.\dev` e `.\importar-hinos` funcionam | todo o backend; scripts | bateria completa (scrum-master); DEVOPS-02 e QA-01 rodam os comandos |

## Perguntas para o po
1. **Dicionário (decisão do Gerente):** proposta: dicionário pt-BR do projeto VERO (o do LibreOffice), em versão fixa, versionado em `data/dicionario/` com README de origem e licença (o VERO é distribuído sob LGPL/MPL; o devops confere e registra na DEVOPS-01). Aceita trazer esse arquivo (alguns MB) para o repositório público e a dependência Lucene no backend? Sem dicionário não há categoria ORTOGRAFIA.
2. **Pausa para a rodada 1 (decisão do Gerente):** a execução fica em duas fases; entre elas o Gerente preenche os lotes em `.dev/revisao/lote-atual.md` e roda `.\revisar-letras` e `.\importar-hinos`. De acordo?
3. **"A partir dos dados importados" (req. 1):** o plano lê a fonte + correções pelo mesmo pipeline do importador, sem consultar o banco (DT-04). O resultado é o mesmo que está no banco depois de `.\importar-hinos`. Confirma que isso atende a spec?
4. **Categorias da lista:** entra também `!` na palavra (EXCLAMACAO_NA_PALAVRA, citado no contexto da spec); ficam fora BLOCO_LONGO, ESTROFE_SEM_NUMERO e POSSIVEL_AUTORIA (estrutura, não grafia; continuam no relatório da importação). Confirma?
5. **Sem quebrar nem juntar linhas (DT-06):** se a rodada 1 encontrar dois versos colados numa linha só, a correção possível é só o espaço; quebrar a linha ficaria para depois (pendência). Confirma?
6. **Pendência da 003** (testes de 404 do `ActuatorAndRootTests` conferem só o status, não o `ProblemDetail`): é "próxima feature de backend". Não entrou no plano para não misturar assuntos; incluir como tarefa pequena?

# Plano técnico — 007 Trocar a fonte dos hinos

**Status:** Aprovado (2026-12-30)

**Decisões do Gerente no Portão 2:** separar a estrofe 2 do coro no hino 403, sem mudar palavras; tirar o arquivo da fonte antiga do projeto (fica no histórico do Git); aceitar que o banco novo comece vazio até rodar `.\importar-hinos`.

## Resumo da solução
O arquivo da fonte DanielLiberato entra em `data/`, em versão fixa, e o da fonte antiga sai. O importador da 004 é mantido (perfil `import`, transação única, só grava o que mudou) e recebe: um leitor novo para o formato, a remoção de qualquer hino que não veio da fonte nova, um relatório sem letras e a lista de mudanças de estrutura. Uma migration V4 apaga os hinos de exemplo (7 e 467) dos bancos novos. API e front não mudam.

### O que a fonte real tem
Medido pelo tech-lead em 30/12/2026 com script próprio, só contagens, posições e linhas mascaradas. O importador novo ainda não existe: os números "esperados" abaixo vêm da simulação e são conferidos na T06.

- Commit atual de `main`: `e8ff5ca2f9c9e7d9892c0c68f2ad45eea3273127` (04/11/2025). O arquivo baixado desse commit tem o mesmo SHA-256 da cópia analisada: `cf33d6921626458c6df8e2bf859bc747300ce56b1d687a9379028b643847728d`, 528.538 bytes, UTF-8 sem BOM, com CRLF. O GitHub não detecta licença.
- Raiz é um objeto com 641 chaves, sem repetição: `"-1"` (metadado) e `"1"` a `"640"`, sem falta. Todo hino tem `hino` (texto), `coro` (texto, vazio em 208) e `verses` (objeto com chaves numéricas).
- Título sempre no formato `N - Título`, com N igual à chave. Nenhum título todo em maiúsculas.
- A única tag é `<br>`. Nenhuma estrofe vazia e nenhuma linha vazia.
- **Autoria só em 3 hinos:** 15 e 33 (última linha começando com `Autor:`) e 293 (iniciais coladas no fim da **penúltima** linha; o extrator atual só olha a última).
- **Hino 403 com defeito de estrutura:** `verses` só tem as chaves 1 e 3; a estrofe 2 está dentro do campo `coro`, da linha 5 em diante, começando com o dígito 2 (ver DT-04).
- 5 hinos com coro de mais de 8 linhas (409, 418, 422, 559, 578); a divisão em partes da 005 já cobre.
- Caracteres isolados estranhos (`~` no 146, `&` no 380) e parênteses em alguns hinos ficam como estão (RN-05) e são sinalizados por posição.

### Comparação com o banco atual (esperado para o CA-06)
| Medida | Atual | Nova |
|---|---|---|
| Hinos / sem coro | 640 / 208 | 640 / 208 |
| Hinos com mais de um coro | 8 | 0 |
| Blocos gravados | 3.896 | 3.898 |

**9 hinos mudam de estrutura:** 32, 50, 134, 173, 290, 330, 525 (2 coros viram 1), 559 (3 viram 1) e 403 (2 estrofes viram 3). Nenhum hino ganhou ou perdeu o coro por inteiro. A semelhança da letra entre as fontes é de pelo menos 0,85 em todos os hinos (nenhum hino trocado de número). O título do 227 é bem diferente nas duas fontes: vale conferir na tela.

## Componentes afetados (com caminhos)
```
data/
├── harpa_crista_640_hinos.json      (novo, bytes intactos)
├── estrutura-fonte-anterior.csv     (novo, só números: numero;estrofes;coros)
├── hinos-v3.json                    (removido; continua no histórico do Git)
└── README.md                        (reescrito para a fonte nova)
.gitattributes                       (-text para o arquivo novo, no lugar do antigo)
scripts/importar-hinos.ps1           (arquivo padrão, mensagens, parâmetro da estrutura anterior)
backend/src/main/resources/db/migration/V4__remove_seed_hymns.sql   (novo)
backend/src/main/java/com/adbelem43/harpa/
├── importer/source/DanielLiberatoReader.java      (novo; sai AdoniasV3Reader)
├── importer/StructureBaseline.java                (novo: lê o CSV)
├── importer/StructureComparison.java              (novo: função pura)
├── importer/HymnImportService, HymnImportRunner, ImportProperties, ImportReport, ImportReportWriter
├── importer/normalize/HymnNormalizer, AuthorshipExtractor, SuspectDetector, HymnValidator, NormalizedHymn
├── importer/normalize/TitleFormatter, GroupMerger (removidos, com os testes)
└── repository/HymnWriteRepository                 (remoção dos hinos fora da lista)
backend/src/test/...                 (fixtures fictícias; testes que dependiam do seed)
specs/00-constituicao.md, specs/pendencias.md, CLAUDE.md
```
Front e API: nenhuma mudança.

## Modelo de dados (alto nível; o dba detalha)
Sem mudança de tabelas. **V4** apaga os hinos 7 e 467 somente se o banco não tiver nenhum outro hino, ou seja, só o seed da V3. A V3 não pode ser editada (o Flyway confere o checksum).

- Banco novo: V1 a V4 rodam juntas e o banco fica vazio até `.\importar-hinos`.
- Banco do Gerente (640 hinos): a V4 não apaga nada; quem troca o texto é a importação. Assim, uma importação que falhe deixa o banco intacto (CA-07), mesmo que ela seja a primeira a aplicar a V4.

## Contratos de API (método, rota, request, response em JSON, erros, permissões)
`GET /hinos/{numero}` não muda. Em banco novo, antes da importação, todo número devolve o 404 já existente (antes, 7 e 467 respondiam).

### Contrato do importador
Parâmetros: `harpa.import.file`, `harpa.import.report` e o novo `harpa.import.baseline` (CSV), todos obrigatórios. Códigos de saída mantidos: 0 concluída, 1 falha, 2 parâmetro ausente.

**Leitura (`DanielLiberatoReader`)**
- Ignora a chave `"-1"`. Chave repetida ou JSON malformado: falha com linha e coluna, sem trecho do conteúdo.
- Raiz que não é objeto, ou falta de qualquer número de 1 a 640: **arquivo inválido**, falha antes de abrir a transação.
- Tira do título o prefixo `N - ` quando N é a chave; prefixo ausente ou com outro número vira problema de leitura daquele hino.
- Monta os grupos na ordem estrofe 1, coro (se houver), estrofes seguintes em ordem numérica. O `ChorusExpander` atual gera estrofe, coro, estrofe, coro.

**Gravação (`HymnImportService`, uma transação)**
1. Grava novos e alterados (como hoje).
2. Remove do banco todo hino que não foi importado nesta execução, inclusive o rejeitado na validação. O relatório lista número e motivo.
3. Nenhum hino válido: falha, sem gravar nem remover.

**Relatório** (`.dev/importacao-hinos.md`), só números, contagens e posições:
- resumo (novos, atualizados, sem mudança, removidos, ignorados, totais);
- ignorados com motivo; removidos; números atualizados;
- **Estrutura diferente da fonte anterior:** hino, estrofes antes e depois, coros distintos antes e depois;
- autoria removida (números); estrofe recuperada de dentro de outro bloco (números); falha na numeração das estrofes (números);
- suspeitos por regra, com hino, bloco e linha, sem o texto.

Execução com sucesso que mudou algo também grava uma cópia com data e hora em `.dev/importacao/`, que não é sobrescrita (lição da 004).

## Front-end (telas, componentes, estados: carregando/vazio/erro/sucesso)
Sem mudanças.

## Decisões técnicas
- **DT-01: trocar o leitor e manter o importador** — o modelo neutro (`SourceHymn`) foi feito para isso — descartado: escrever outro importador.
- **DT-02: remover do banco o que não foi importado** (CA-04) — manter, como hoje, deixaria texto antigo se um hino fosse rejeitado. O hino rejeitado passa a dar 404 e aparece no relatório. A exigência dos 640 números no arquivo evita que um arquivo incompleto apague hinos — descartado: apagar tudo e reinserir (quebra o CA-02 e troca os ids).
- **DT-03: V4 condicional** (CA-04 e CA-07) — descartado: apagar 7 e 467 sempre (mexeria no banco do Gerente antes de uma importação que pode falhar); pôr o texto novo na migration (mais letras duplicadas no código).
- **DT-04: recuperar a estrofe embutida (hino 403)** — quando falta a estrofe N e exatamente uma linha de outro bloco começa com `N `, essa linha e as seguintes daquele bloco viram a estrofe N, sem o dígito. A regra só separa blocos, não corrige palavras (RN-05), e sai no relatório. Sem ela, a estrofe 2 seria projetada como parte do coro, com um "2" na tela. Se a falha de numeração não se encaixar na regra, o hino é importado como está e listado — descartado: editar o arquivo (RN-02) ou uma exceção fixa para o número 403.
- **DT-05: autoria** — o extrator passa a olhar também iniciais coladas na penúltima linha do último grupo. No arquivo inteiro só o 293 se encaixa — descartado: procurar em todas as linhas (risco de cortar letra).
- **DT-06: título como vem na fonte**, só sem o número (RN-05) — o `TitleFormatter` existia porque a fonte antiga era toda em maiúsculas. `GroupMerger` também sai: tratava grupos sem número, que esta fonte não tem.
- **DT-07: comparar com um CSV versionado de números, não com o banco nem com o arquivo antigo** (CA-06) — a lista sai igual em toda execução e em qualquer máquina. O CSV é gerado uma vez, por consulta ao banco atual, **antes** da primeira importação nova. Conferência: 640 linhas, 208 com zero coros, 8 com mais de um — descartado: comparar com o banco (a lista sumiria na segunda execução).
- **DT-08: remover `hinos-v3.json` e o `AdoniasV3Reader`** — não terão mais uso e evitam reimportar o texto antigo por engano. Voltar atrás é `git revert` da feature e nova importação — descartado: guardar os dois arquivos.
- **DT-09: relatório, terminal e log sem letras** (RN-06) — o relatório atual imprime versos, e nesta troca imprimiria quase o hinário inteiro. Falha de banco mostra mensagem genérica em português; o log guarda só a classe do erro e o SQLState, porque o detalhe do Postgres pode trazer o conteúdo da linha.
- **DT-10: testes com letras fictícias** — sem o seed, os testes de API e repositório inserem os próprios hinos. `HymnFixtures` perde as letras reais. As fixtures do front também têm letras reais, mas o front está fora do escopo: vai para `specs/pendencias.md`.

## Sequência sugerida (o scrum-master detalha)
| # | Tarefa | Quem | Depende |
|---|---|---|---|
| T01 | Gerar `estrutura-fonte-anterior.csv` do banco atual (só contagens) e conferir com a DT-07 | dba | — |
| T02 | V4 e fixtures fictícias; ajustar os testes que usavam o seed | dba + backend | — |
| T03 | Baixar o arquivo novo pela URL do commit, conferir o SHA-256, `.gitattributes`, `data/README.md` | devops | — |
| T04 | Leitor novo, autoria, estrofe embutida, título; remover as classes antigas | backend | T02 |
| T05 | Remoção dos não importados, comparação de estrutura, relatório sem letras e cópia datada; script e retirada do `hinos-v3.json` | backend + devops | T01, T03, T04 |
| T06 | Importação real duas vezes, banco novo, arquivo inválido e banco desligado | qa | T05 |
| T07 | Constituição e `pendencias.md` (devops); `CLAUDE.md` (po pede ao devops em AVULSO) | devops | T06, antes do architect |

T04 e T05 deixam a troca pela metade se separadas: `.\importar-hinos` só deve ser rodado depois da T05.

**Conteúdo da T07**
- `CLAUDE.md`: fonte, commit e arquivo novos; V4; banco novo vazio até importar; hinos fora da fonte são removidos; relatório sem letras e cópias em `.dev/importacao/`; comando de restauração com o nome novo; retirar a menção aos hinos 7 e 467 no setup do zero.
- Constituição: linha do importador na tabela de stack; regra do coro (a fonte atual tem um por hino); item do banco novo; risco aceito de direitos autorais com o arquivo novo.
- `data/README.md` (T03): repositório, commit, URL fixa, data do download, tamanho, SHA-256, formato, "nenhuma licença declarada", origem do CSV e como trocar de versão.
- `pendencias.md`: fechar os itens da fonte antiga, do relatório sobrescrito e das limpezas do importador que esta feature resolver; abrir o das fixtures do front.

## Riscos e impactos
- **Licença e direitos autorais:** o arquivo novo vai para um repositório público, sem licença declarada. Mesmo risco já aceito na 004; o texto antigo e o seed continuam no histórico do Git e na V3.
- **A fonte nova ainda tem erros** (94 hinos com indício, segundo a spec); a feature não os corrige.
- **8 hinos perdem o segundo coro** (decisão 2 do Gerente).
- **Banco novo fica vazio** até `.\importar-hinos`: esquecer esse passo passa a dar 404 em tudo.
- **Desfazer:** reverter os commits não devolve o texto antigo ao banco; é preciso reimportar. Em banco que já aplicou a V4, o Flyway pode acusar a migration ausente, e o devops precisa tratar isso no revert.

## Rastreabilidade
| CA | Onde é atendido | Como será testado |
|---|---|---|
| CA-01 | `DanielLiberatoReader`, `HymnImportService` | Integração com arquivo fictício de 640 hinos, com rejeitados listados; na T06, 640 hinos e 3.898 blocos |
| CA-02 | Comparação antes de gravar | Integração; na T06, segunda execução com 640 sem mudança e os mesmos ids |
| CA-03 | Leitor (título), `LineCleaner`, `AuthorshipExtractor`, DT-04 | Unitários; na T06, consultas de contagem com resultado zero para tags, linhas vazias, autoria e número no título; hinos 15, 33, 293 e 403 |
| CA-04 | Remoção na transação e V4 | Integração: banco com texto antigo, hino rejeitado e hino fora da fonte; migration em banco só com o seed e em banco com outros hinos |
| CA-05 | Ordem dos grupos e `ChorusExpander` | Unitários com e sem coro; na T06, contagem dos blocos fora do padrão igual a zero |
| CA-06 | `StructureBaseline`, `StructureComparison`, relatório | Unitários; teste de que nenhuma letra fictícia aparece no relatório; na T06, os 9 hinos previstos |
| CA-07 | Validação antes da transação, rollback, checagens do script | Integração: JSON inválido, raiz errada, número faltando, falha no meio da gravação; na T06, banco desligado de verdade (cenário pendente desde a 004) |
| CA-08 | Entrega na `dev` com a importação feita | Roteiro do Portão 3: 1, 7, 32, 100, 300, 640; sugeridos também 403, 227, 293 e os demais hinos com coro reduzido |

## Perguntas para o po
Nenhuma.

## Decisões que precisam do Gerente
1. **Hino 403 (DT-04):** separar a estrofe 2, que a fonte colocou dentro do coro. Recomendado: sim.
2. **Arquivo antigo (DT-08):** tirar do projeto, ficando só no histórico do Git. Recomendado: sim.
3. **Banco novo vazio até importar (DT-03):** consequência do CA-04. Recomendado: aceitar.

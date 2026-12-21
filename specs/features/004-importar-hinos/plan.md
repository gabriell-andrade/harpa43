# Plano técnico — 004 Importar os 640 hinos de uma fonte externa

**Status:** Aprovado (Gerente aprovou também DT-06: linhas soltas entre coros viram continuação do coro; e DT-07: com dois coros, o primeiro se repete até aparecer o segundo)

## Resumo da solução
O arquivo `hinos-v3.json` (Adonias1992) é baixado **uma vez** pelo devops, de uma URL fixada no commit, direto para `data/` pelo terminal (o conteúdo nunca passa pelo contexto de um agente), e é commitado com um `data/README.md` de origem. O importador é uma camada nova no backend (`com.adbelem43.harpa.importer`), separada em: **adaptador** da fonte (único que conhece `{n,title,groups}`), **funções puras** (limpeza, autoria, título, ajuste de grupos, expansão do coro, validação, linhas suspeitas), **serviço transacional** (grava tudo em uma transação, por número, e não reescreve hino que não mudou) e **relatório** (Markdown em `.dev/` + resumo no terminal). Ele roda pelo **mesmo jar do backend**, ativado pelo perfil `import`, sem servidor web, e termina sozinho com exit code. O comando `.\importar-hinos` confere os pré-requisitos, empacota o backend e roda o jar em primeiro plano. Não há migration nova: o schema da 002 já comporta tudo.

### O que a fonte real tem (medido pelo tech-lead em 21/12/2026, sem ler letras)
Consulta estrutural por script, só contagens e "formas" das linhas (letras trocadas por `A`/`a`):
- Commit atual de `main`: `9cca3c0f8383fbc88b4dfa93f7d8b8558267fa6c` (18/12/2026 20:53 UTC). Arquivo: 531.160 bytes, SHA-256 `8980c5a80e911d905822203b811118ccbb99170cdf1cfd024c6456b07e1f2e3a`, JSON minificado em UTF-8.
- Lista com **640 registros**, `n` inteiro de 1 a 640, sem repetição e sem falta. Chaves sempre `n`, `title`, `groups`; grupos sempre `type`, `num`, `lines` (lista). Tipos: 2.301 `v`, 447 `c`.
- **O coro aparece uma vez** (logo após a 1ª estrofe) e não se repete na fonte: hino 7 = `v1, c, v2, v3, v4`. Nenhum hino começa com coro.
- 208 hinos sem coro (ex.: 13). 9 hinos com mais de um coro: 32, 50, 134, 173, 223, 290, 330, 525, 559. 6 hinos terminam com coro: 50, 134, 173, 290, 330, 559.
- Nenhum `<br>`, nenhuma tag HTML, nenhuma linha vazia, nenhum espaço nas pontas. 1 linha com o artefato `"'` no fim (última linha do hino 7). Linha mais longa: 75 caracteres; 2 blocos com mais de 12 linhas (hino 638: 16 e 17).
- **Autoria:** 477 hinos têm a última linha só com iniciais (`H.M.W.`, `A.B.`, `A.B.C` sem ponto final, `A.B.C. .`, `A.B.C/D.E`); cerca de 45 têm as iniciais **coladas no fim** da última linha de letra (`... Senhor! J.Ab.`, `... de Deus. A.`). O hino 32 e o 525 têm a autoria num grupo `v` com `num: null` de uma linha só. Nenhuma linha de iniciais aparece fora do fim do hino. A palavra "Autor" aparece 5 vezes, **sempre dentro da letra** (sem dois-pontos), nunca como autoria.
- **Grupos `v` sem número que não são autoria:** 6 casos (hinos 50, 180, 223, 559), cada um com **uma linha** entre dois coros ou logo depois de um coro (padrão `c, v(null), c`): são continuação do coro, não estrofe (DT-06).
- Comparação com o seed: depois de expandir e tirar a autoria, 7 e 467 ficam com a mesma estrutura da V3 (7: V4 C4 V4 C4 V4 C4 V4 C4; 467: V5 C5 V6 C5 V6 C5 V5 C5). Título da fonte para o 7 vira "Cristo Cura, Sim!" (o seed tem "Cristo Cura Sim!"): diferença listada no relatório.
- Títulos: todos em MAIÚSCULAS, exceto 3 com uma letra minúscula no meio (49, 59, 259; provável `ç` minúsculo); 33 com hífen, apóstrofo, aspas, dois-pontos ou dígitos (ex.: 580 com "121"; 385 com um `0` que parece ser "Ó"); nenhum numeral romano.
- Suspeitas já visíveis: 14 linhas com "p ra", 15 linhas começando com pontuação, 81 linhas com aspas ímpares (muitas são citações que atravessam linhas, por isso a regra é por bloco).

## Componentes afetados (com caminhos)
```
data/
├── hinos-v3.json                         (novo, baixado pelo devops; versionado)
└── README.md                             (novo, origem do arquivo)
.gitattributes                            (+ data/hinos-v3.json -text: bytes intactos, hash confere)
importar-hinos.cmd                        (novo, atalho na raiz, igual aos irmãos)
scripts/importar-hinos.ps1                (novo)
backend/src/main/java/com/adbelem43/harpa/
├── importer/
│   ├── source/SourceHymn.java  SourceGroup.java  SourceGroupKind.java   (modelo neutro da fonte)
│   ├── source/HymnSourceReader.java                  (interface: ler um arquivo → List<SourceHymn>)
│   ├── source/AdoniasV3Reader.java                   (adaptador; único que conhece o formato)
│   ├── source/SourceReadException.java               (arquivo ausente/ilegível/JSON inválido)
│   ├── normalize/LineCleaner.java                    (puro)
│   ├── normalize/AuthorshipExtractor.java            (puro)
│   ├── normalize/TitleFormatter.java                 (puro)
│   ├── normalize/GroupMerger.java                    (puro)
│   ├── normalize/ChorusExpander.java                 (puro)
│   ├── normalize/HymnValidator.java                  (puro)
│   ├── normalize/SuspectDetector.java                (puro)
│   ├── normalize/HymnNormalizer.java                 (puro; orquestra as funções acima por hino)
│   ├── normalize/NormalizedHymn.java  Rejection.java  Note.java  (resultados com observações)
│   ├── HymnImportService.java                        (@Service; transação e comparação)
│   ├── ImportReport.java  ImportReportWriter.java    (relatório; writer puro → String Markdown)
│   ├── ImportProperties.java                         (@ConfigurationProperties harpa.import.*)
│   ├── ImportExit.java                               (encerra o processo; substituível em teste)
│   └── HymnImportRunner.java                         (ApplicationRunner, @Profile("import"))
└── repository/HymnWriteRepository.java               (novo; upsert do hino + troca dos blocos)
backend/src/main/resources/application-import.properties   (novo: sem web, sem banner, logs no arquivo)
backend/src/test/java/com/adbelem43/harpa/importer/...      (testes; ver Estratégia de testes)
backend/src/test/resources/importer/                        (arquivos FICTÍCIOS de teste)
```
Sem mudança: `HymnRepository`, `HymnService`, controller, DTOs, migrations, `docker-compose.yml`, `.\dev`/`.\dev-stop`/`.\dev-logs`, `frontend/`.

## Modelo de dados (alto nível)
**Sem migration.** O schema da V2 já atende: `hymn(number unique, title)` e `hymn_block(hymn_id, position, type, lines text[])` com `unique (hymn_id, position)` e `on delete cascade`. A V3 continua como está (migrations não se alteram); num banco novo, o seed entra e o importador sobrescreve 7 e 467.

**Gravação por hino** (no `HymnWriteRepository`, dentro da transação única do serviço):
1. `insert into hymn (number, title) values (:n, :t) on conflict (number) do update set title = excluded.title returning id`.
2. `delete from hymn_block where hymn_id = :id`.
3. Insert em lote dos blocos com `position` = 1..n na ordem de exibição (`lines` como `text[]` via `Connection.createArrayOf("text", ...)`).

Como o delete vem antes do insert, a `unique (hymn_id, position)` nunca colide e a contiguidade 1..n é garantida pelo próprio importador (regra da 002). O `id` do hino é preservado nas reexecuções (o `on conflict` não troca o `id`). Hinos que estão no banco e não vieram na fonte **não são apagados** (só listados). Não é preciso o dba: nenhuma DDL, e o SQL acima é simples; o architect revisa.

## Contratos de API
Nenhum endpoint novo ou alterado. `GET /hinos/{numero}` passa a responder 200 para 1..640.

### Contrato de linha de comando (interno)
`java -jar backend/target/harpa-0.0.1-SNAPSHOT.jar --spring.profiles.active=import --harpa.import.file=<caminho absoluto do JSON> --harpa.import.report=<caminho absoluto do .md>`
- Exit code: `0` = importação concluída (mesmo com ignorados e suspeitos); `1` = falha (arquivo ausente/ilegível, JSON inválido, erro de banco ou de gravação; nada gravado); `2` = parâmetro obrigatório ausente.
- Saída no terminal: só o resumo (ver Relatório) e, em falha, uma mensagem em português. Logs completos vão para `.dev/importar-hinos.log`.

## Back-end

### Como roda (DT-01)
- `HymnImportRunner implements ApplicationRunner`, anotado com `@Profile("import")`: **só existe como bean quando o perfil `import` está ativo**. O backend normal (`.\dev`, `spring-boot:run`, testes) nunca ativa esse perfil, então o runner não é criado.
- `application-import.properties`: `spring.main.web-application-type=none` (não abre a 8043, pode rodar com o backend do `.\dev` no ar), `spring.main.banner-mode=off`, `spring.main.log-startup-info=false`, `logging.threshold.console=WARN` (terminal limpo), `logging.file.name` vindo do script. Flyway continua ativo: se só o banco estiver no ar, o schema é criado antes da importação.
- O runner lê `ImportProperties` (`file`, `report`); faltou algum → mensagem e exit 2. Chama `HymnImportService`, grava o relatório, imprime o resumo e chama `ImportExit.exit(code)` (que faz `SpringApplication.exit(context, () -> code)` e `System.exit(code)`). Encerrar explicitamente garante que o processo termina mesmo que algum thread não seja daemon. Toda exceção é capturada no runner e vira mensagem em português + exit 1 (stack trace só no log).
- `HarpaApplication.main` **não muda**.

### Camadas
- **Modelo neutro da fonte (`importer/source`)**: `record SourceHymn(Integer number, String title, List<SourceGroup> groups, List<String> problems)`, `record SourceGroup(SourceGroupKind kind, Integer label, List<String> lines)`, `enum SourceGroupKind { VERSE, CHORUS }`. `problems` guarda falhas de leitura daquele registro (ex.: `type` desconhecido, `lines` que não é lista) para virar "ignorado" sem derrubar o resto.
- **`AdoniasV3Reader implements HymnSourceReader`**: lê o arquivo em UTF-8 com o Jackson do Boot 4 (Jackson 3, pacote `tools.jackson.databind`; usar `JsonNode`, tolerante a campos estranhos por registro). Mapeia `n`→`number`, `title`→`title`, `type "v"/"c"`→`VERSE/CHORUS`, `num`→`label`, `lines`→`lines`. Raiz que não é lista, JSON inválido, arquivo ausente ou ilegível → `SourceReadException` com mensagem em português (`"Arquivo não encontrado: ..."`, `"JSON inválido em ... (linha X, coluna Y)"`). Nenhuma regra de limpeza aqui.
- **Normalização (`importer/normalize`)**: funções puras, sem Spring, sem banco (assinaturas abaixo). `HymnNormalizer.normalize(SourceHymn) → NormalizationResult` aplica, nesta ordem: limpeza das linhas → extração da autoria → ajuste de grupos → formatação do título → validação → detecção de suspeitos (sobre os grupos, antes da expansão, para não repetir o mesmo achado em cada coro) → expansão do coro → `Hymn` do domínio. Devolve `NormalizedHymn(Hymn hymn, List<Note> notes)` ou `Rejection(Integer number, String reason)`.
- **`HymnImportService`** (`@Service`): `ImportReport importFile(Path file, HymnSourceReader reader)`:
  1. lê e normaliza **tudo antes de abrir a transação** (erro de arquivo/JSON não toca no banco);
  2. números repetidos no arquivo: a 1ª ocorrência vale, as outras são ignoradas com motivo;
  3. `@Transactional` (método público chamado pelo runner, via proxy): para cada hino válido, lê o atual com `HymnRepository.findByNumber` (reaproveitado) e classifica em **novo**, **atualizado** (com as diferenças) ou **sem mudança** (igualdade dos records `Hymn`); só grava novos e atualizados (`HymnWriteRepository.save(Hymn)`); no fim, lista os números do banco que não vieram e conta `hymn` e `hymn_block`;
  4. qualquer exceção na transação → rollback total; o serviço devolve/lança com o motivo para o relatório.
- **`HymnWriteRepository`** (novo, `repository/`, `JdbcClient`): `void save(Hymn hymn)` (os 3 passos do Modelo de dados), `List<Integer> findAllNumbers()`, `long countHymns()`, `long countBlocks()`. Separado do `HymnRepository` (DT-04).

### Regras puras (assinaturas e casos de teste)
Texto da letra **nunca** muda de maiúsculas/minúsculas nem tem erro de digitação corrigido; só a limpeza listada.

**`LineCleaner`**
- `static CleanedLines clean(List<String> lines)` → `record CleanedLines(List<String> lines, List<Note> notes)`.
- Por linha: `<br>`/`<br/>`/`<br />` (qualquer caixa) vira quebra de linha (uma linha vira várias); outras tags `<...>` removidas; entidades `&nbsp; &amp; &quot; &#39;` decodificadas; caracteres de controle (U+0000–U+001F, inclusive o NUL que o Postgres rejeita) e NBSP/tab viram espaço; espaços repetidos viram um; `trim`; **aspas soltas no fim** (sequência só de `"`/`'`/`“”‘’` precedida de espaço, como `... Sim! "'`) removidas e anotadas; linhas vazias descartadas.
- Casos: `"a<br>b"`→`["a","b"]`; `"a<BR />b"`; `"<i>a</i>"`→`["a"]`; `"  a   b  "`→`["a b"]`; `["a","", "  ","b"]`→`["a","b"]`; `"Fim! \"'"`→`"Fim!"` com nota; `"Disse: \"vem\""` **inalterada** (aspas coladas à palavra); `"a\u0000b"`→`"a b"`; lista que fica vazia → `[]`.

**`AuthorshipExtractor`**
- `static AuthorshipResult extract(List<SourceGroup> groups)` → `record AuthorshipResult(List<SourceGroup> groups, Optional<String> author, AuthorshipKind kind)`; `enum AuthorshipKind { NONE, OWN_LINE, GLUED, OWN_GROUP }`.
- Padrão de autoria `AUTHOR` (uma linha inteira): uma ou mais iniciais (`Maiúscula` + até 2 minúsculas + `.`, ex.: `H.`, `Fr.`, `Ab.`), a última pode vir sem ponto; separadores opcionais `e`, `/`, `,`, `&` entre grupos de iniciais; pontuação solta no fim (`. , ;`). Também `^Autor(es)?\s*:` (com dois-pontos obrigatório). Exceções explícitas: `Ó.` e `Oh.` não são iniciais.
- **Só no fim do hino** (última linha do último grupo, qualquer tipo):
  - `OWN_LINE`: a linha inteira casa com `AUTHOR` → removida; se a nova última linha também casar e a anterior terminava com separador (`E.J. e` + `F.S.`), remove as duas (máximo 2 linhas). Grupo que fica vazio some (`OWN_GROUP`, caso dos hinos 32 e 525).
  - `GLUED`: a linha termina com `[.!?,;]` + espaço + trecho que casa com `AUTHOR` e contém pelo menos uma inicial com ponto → corta o trecho e mantém a letra com sua pontuação.
- Linha com cara de autoria **fora do fim** não é removida: vira suspeito `POSSIVEL_AUTORIA` (na fonte real, nenhum caso).
- Casos: `[..., "H.M.W."]`; `"A.B.C"` sem ponto; `"A.B.C. ."`; `"A.B.C/D.E"`; `["E.J. e","F.S."]` (duas linhas); `"Autor: Fulano"`; grupo `v` sem número só com `"A.B."` (some); colada `"Louvai ao Rei! J.Ab."`→`"Louvai ao Rei!"` + autor `J.Ab.`; colada só com `"... dia. A."`; **falsos positivos que ficam**: `"O Autor da vida"` (sem dois-pontos), `"Ó."`, linha `"A.B.C."` no meio do hino (fica, vira suspeito), última linha normal sem iniciais (NONE); hino com coro no fim e autoria colada no coro.
- Falsos positivos e relatório: **toda** autoria removida vai para o relatório com o hino, o tipo (`linha própria`, `colada`, `grupo próprio`) e o texto removido; as `colada` (~45 na fonte real) ficam numa subseção própria para o Gerente conferir, porque é onde um erro cortaria letra.

**`GroupMerger`** (DT-06)
- `static MergeResult merge(List<SourceGroup> groups)` → grupos ajustados + notas.
- Regra: um grupo `VERSE` **sem número** (`label == null`) logo depois de um `CHORUS` é continuação daquele coro (linhas anexadas); se outro `CHORUS` vier logo em seguida, também é anexado. Sequência `c, v(null), c[, v(null), c...]` vira **um** coro. `VERSE` sem número em outra posição (ex.: no início ou entre estrofes) fica como estrofe e vira suspeito `ESTROFE_SEM_NUMERO`.
- Casos: `[v1, c(2), v∅(1), c(3), v2]`→`[v1, c(6), v2]`; `[v1, c(4), v∅(1), v2]`→`[v1, c(5), v2]`; `[v1, v∅, v2]` inalterado + suspeito; sem grupo sem número → inalterado.

**`ChorusExpander`**
- `static List<HymnBlock> expand(List<SourceGroup> groups)` (entrada já limpa e ajustada; tipos `VERSE/CHORUS`).
- Algoritmo: percorre os grupos; `CHORUS` → emite e passa a ser o **coro vigente**; `VERSE` → emite; se o **próximo** grupo for `CHORUS`, não faz nada (ele será emitido na vez dele); senão, se houver coro vigente, emite o coro vigente.
- Casos: `[v1,c,v2,v3]`→`v1 c v2 c v3 c` (forma do 7 e do 467: 8 blocos); sem coro `[v1,v2]`→`v1 v2`; dois coros `[v1,A,v2,v3,B,v4]`→`v1 A v2 A v3 B v4 B`; forma do 32 `[v1,A,v2,v3,v4,v5,B]`→`v1 A v2 A v3 A v4 A v5 B`; coro antes da 1ª estrofe `[A,v1,v2]`→`A v1 A v2 A`; coro só no fim `[v1,v2,A]`→`v1 v2 A`; dois coros seguidos `[v1,A,B,v2]`→`v1 A B v2 B`; lista vazia → vazia.

**`TitleFormatter`** (decisão 3 A do Gerente)
- `static FormattedTitle format(String raw)` → `record FormattedTitle(String title, List<String> doubts)`.
- Regras: normaliza espaços; tudo em minúsculas (`Locale` pt-BR); cada palavra com a primeira letra maiúscula, **exceto** palavras pequenas no meio do título: `a, as, o, os, e, ou, de, da, das, do, dos, em, na, nas, no, nos, um, uma, uns, umas, ao, aos, à, às, por, pela, pelas, pelo, pelos, com, para, pra, sem, sob`. Sempre maiúscula: a 1ª palavra e a palavra depois de `: ! ? .` ou de aspas de abertura. Pontuação, aspas e dígitos preservados. Hífen: cada parte capitalizada, exceto pronomes oblíquos depois do hífen (`me, te, se, nos, vos, lhe, lhes, o, a, os, as, lo, la, los, las`), ex.: `GUIA-ME` → `Guia-me`. Apóstrofo: o que vem depois fica minúsculo (`P'RA` → `P'ra`). Sem tratamento de numeral romano (a fonte não tem, e `VI` também é palavra).
- **Duvidosos** (vão para o relatório com original → convertido): título com hífen, apóstrofo, aspas, dígito, dois-pontos, letra minúscula na fonte, ou palavra de uma letra que não seja `a, e, o, à, é, ó`. Na fonte real são ~35.
- Casos: `"CRISTO CURA, SIM!"`→`"Cristo Cura, Sim!"`; `"SOBRE AS ONDAS DO MAR"`→`"Sobre as Ondas do Mar"` (igual ao seed); `"A CIDADE"`→`"A Cidade"` (1ª palavra); `"VEM: O SENHOR"`→`"Vem: O Senhor"`; `"GUIA-ME, Ó DEUS"`→`"Guia-me, Ó Deus"` + dúvida; `"SALMO 121"` + dúvida; `"\"EIS O REI\""`→`"\"Eis o Rei\""`; `"CORAçÃO"`→`"Coração"` + dúvida; título só com espaços → vazio (o validador rejeita).

**`HymnValidator`**
- `static Optional<String> validate(Integer number, String title, List<SourceGroup> groups, List<String> readProblems)` → motivo em português ou vazio.
- Regras: problema de leitura do registro → motivo; número ausente ou fora de 1..640 → `"número inválido: X"`; título vazio → `"sem título"`; nenhum grupo `VERSE` com linhas → `"sem nenhuma estrofe"`; algum bloco sem linhas depois da limpeza → o bloco é descartado com nota (não rejeita o hino, salvo se não sobrar estrofe). Número repetido é tratado no serviço (precisa ver o arquivo todo).
- Casos: 0, 641, null, -1; título `"   "`; só coro; todos os blocos vazios; registro com `type: "x"`; válido.

**`SuspectDetector`** (requisito 7)
- `static List<Suspect> detect(int number, List<SourceGroup> groups)` → `record Suspect(int number, int groupIndex, SourceGroupKind kind, int lineIndex, SuspectRule rule, String line)`.
- Regras (`SuspectRule`): `LETRA_SOLTA` (consoante isolada entre espaços, ex.: `p ra`; vogais `a e o é à ó` não contam); `PONTUACAO_NO_INICIO` (linha começa com `, . ; : ! ? )`); `EXCLAMACAO_NA_PALAVRA` (`letra!letra`); `ASPAS_DESBALANCEADAS` (nº ímpar de `"` no **bloco**, ou `“`/`”` sem par; aponta a 1ª linha); `BLOCO_LONGO` (bloco com mais de 12 linhas); `PALAVRA_COLADA` (minúscula seguida de maiúscula na mesma palavra, ex.: `fimE`); `CARACTERE_ESTRANHO` (dígito, `\ < > _ * # |` ou `�`); `POSSIVEL_AUTORIA` e `ESTROFE_SEM_NUMERO` (vindos das etapas acima).
- Casos: uma linha fictícia por regra; linha limpa sem achado; aspas abrindo numa linha e fechando na seguinte (não acusa); bloco de 12 linhas (não acusa) e de 13 (acusa).

## Relatório
- Arquivo `.dev/importacao-hinos.md` (UTF-8, sobrescrito a cada execução; `.dev/` já está no `.gitignore`). Montado por `ImportReportWriter.render(ImportReport) → String` (puro, testável).
- Seções, nesta ordem:
  1. **Cabeçalho:** data/hora, arquivo, tamanho e SHA-256 do arquivo, **status** (`CONCLUÍDA` ou `FALHOU: motivo; nada foi gravado`).
  2. **Resumo:** lidos; válidos; novos; atualizados; sem mudança; ignorados; números de 1 a 640 que não vieram; hinos do banco que não vieram na fonte (mantidos); total em `hymn` e em `hymn_block` depois. A conta do CA 1 aparece explícita: `total no banco = novos + atualizados + sem mudança + mantidos fora da fonte`.
  3. **Ignorados:** número + motivo.
  4. **Atualizados:** por hino, o que mudou (título antes → depois; número/tipos de blocos; linhas diferentes, antes → depois). Na 1ª execução, aqui aparecem os hinos **7 e 467** (CA 3).
  5. **Títulos duvidosos:** número, original, convertido, motivo.
  6. **Autoria removida:** contagem por tipo; subseção **"coladas no fim da letra"** com hino, linha antes e depois; demais em lista compacta (hino → autoria).
  7. **Estrutura ajustada:** hinos com mais de um coro (sequência final de blocos, ex.: `E C1 E C1 E C2`) e grupos sem número fundidos ao coro (DT-06).
  8. **Limpeza aplicada:** contagem de `<br>`/tags, aspas soltas removidas (com hino e linha), espaços e linhas vazias.
  9. **Linhas suspeitas:** agrupadas por regra; hino, bloco, linha e texto.
- **Terminal:** o runner imprime só o resumo (seções 1 e 2, ~12 linhas) e o caminho do relatório; em falha, a mensagem do motivo. A seção 4 mostra trechos de letra (só no arquivo local, fora do Git); agentes conferem pelas contagens e pelo resumo, sem colar letras nos relatórios deles.

## Comando `.\importar-hinos` (DEVOPS-02)
`importar-hinos.cmd` (igual a `dev.cmd`: `powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\importar-hinos.ps1" %*`) e `scripts/importar-hinos.ps1` (ASCII only, mesmo estilo de `dev.ps1`, reaproveitando `common.ps1`). Parâmetro opcional `-Arquivo <caminho>` (padrão `data\hinos-v3.json`), útil para o QA testar arquivo inválido e para uma fonte futura. Tudo em **primeiro plano**; nada de `Start-Process`.

Passos (cada falha: mensagem em português sem acento, como os irmãos, e `exit 1`):
1. `Import-DotEnv` (variáveis `DB_*` chegam ao `application.properties` pelo ambiente do processo; o script nunca imprime valores). Portas: `DB_PORT` (padrão 5443). `BACKEND_PORT` não é usada (sem web).
2. Arquivo existe? Senão: `Arquivo data\hinos-v3.json nao encontrado. Ele faz parte do repositorio: restaure com 'git checkout -- data/hinos-v3.json'.` (ver pergunta 1 ao po).
3. Docker no ar (`docker info`) e serviço `db` rodando (`docker compose ps -q db` + `Running`) **e** porta `DB_PORT` respondendo. Senão: `O banco nao esta no ar. Rode .\dev (ou docker compose up -d --wait db) e tente de novo.` O script **não** sobe o banco sozinho.
4. `java` disponível (`JAVA_HOME\bin\java.exe` ou `java` no PATH). Senão: mensagem pedindo Java 21.
5. Build: `.\mvnw.cmd -q package -DskipTests` em `backend/`, saída em `.dev\importar-hinos-build.log`; falhou → mensagem + últimas 20 linhas.
6. Apaga o relatório antigo; roda `java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -jar <jar> --spring.profiles.active=import --harpa.import.file=<abs> --harpa.import.report=<abs .dev\importacao-hinos.md> --logging.file.name=<abs .dev\importar-hinos.log>` com `[Console]::OutputEncoding = UTF8` antes (acentos do resumo corretos no console). O jar é localizado por `backend\target\harpa-*.jar` excluindo `*.original`.
7. Exit code do `java`: `0` → `Relatorio completo: .dev\importacao-hinos.md`; diferente de 0 **e** sem relatório (falha antes do runner, ex.: banco caiu entre a checagem e a conexão, senha errada) → `Falha ao iniciar o importador. Veja .dev\importar-hinos.log` + últimas linhas do log com `ERROR`/`Caused by`. O script devolve o mesmo exit code.

Duração esperada: build 30–60 s + importação poucos segundos. Agentes invocam com `powershell -Command ".\importar-hinos"` (lição da 001).

## Obtenção do arquivo (DEVOPS-01)
Feito **uma vez**, pelo terminal, sem abrir o conteúdo (a ferramenta de leitura dos agentes pode recusar reproduzir letras; e não há motivo para o conteúdo passar pelo contexto):
1. Conferir o commit atual: `(Invoke-RestMethod 'https://api.github.com/repos/Adonias1992/harpa-crista-canal/commits?per_page=1')[0].sha`. **Fixar** em `9cca3c0f8383fbc88b4dfa93f7d8b8558267fa6c` (o analisado neste plano). Se `main` já tiver commit mais novo, usar mesmo assim o `9cca3c0` e citar o mais novo no relatório ao po (atualizar a fonte é decisão do Gerente).
2. Baixar direto para o arquivo: `curl.exe -fsSL -o data\hinos-v3.json "https://raw.githubusercontent.com/Adonias1992/harpa-crista-canal/9cca3c0f8383fbc88b4dfa93f7d8b8558267fa6c/hinos-v3.json"` (alternativa: `Invoke-WebRequest -OutFile`).
3. Conferir **sem imprimir letras**: `(Get-Item data\hinos-v3.json).Length` = 531160; `(Get-FileHash data\hinos-v3.json -Algorithm SHA256).Hash` = `8980C5A8...2E3A` (valor completo no Resumo); contagem e faixa: `$j = Get-Content data\hinos-v3.json -Raw -Encoding UTF8 | ConvertFrom-Json; $j.Count; ($j.n | Measure-Object -Minimum -Maximum)` = 640, 1, 640. Não existe `jq` na máquina; o PowerShell basta.
4. `.gitattributes`: `data/hinos-v3.json -text` (o Git não mexe em fim de linha; o hash continua batendo depois do checkout).
5. `data/README.md` (texto escrito pelo devops, sem trechos de letra): fonte (repositório e URL fixa no commit), commit e data do commit (18/12/2026), data do download, tamanho, SHA-256, 640 registros, formato resumido (`{n, title, groups[{type v|c, num, lines}]}`), **licença: nenhuma declarada na fonte**; uso aceito pelo Gerente (repositório público; riscos de licença e de direitos autorais da CPAD registrados na constituição e na spec 004); como reimportar (`.\importar-hinos`) e como trocar de versão no futuro (baixar outro commit, atualizar este README, rodar o importador e revisar o relatório).
6. Validação: `git check-attr text data/hinos-v3.json` = `unset`; hash conferido de novo depois do `git add`.

## Front-end
Nenhuma mudança. A tela da 003 já mostra qualquer hino do banco. Pontos de atenção para a validação visual: blocos longos (hino 638, 16 e 17 linhas: o ajuste de fonte da 003 precisa caber), hinos com mais de um coro (32, 50, 559) e títulos com pontuação.

## Decisões técnicas
- **DT-01: importador como perfil `import` do próprio backend, rodando o jar empacotado** — reaproveita `DataSource`, Flyway, `JdbcClient`, os records do domínio e o `HymnRepository`, sem módulo Maven novo. `@Profile("import")` no runner + `web-application-type=none` no perfil garantem que o backend normal nunca importa e que o importador não disputa a porta 8043 com o `.\dev`. Rodar `java -jar` (e não `mvnw spring-boot:run`) porque: o exit code do processo chega intacto ao script (o Maven o troca por "BUILD FAILURE"), o devtools fica fora do jar (no `spring-boot:run` ele ficaria ativo e poderia reiniciar o processo), e a saída fica só com o resumo. Descartados: `CommandLineRunner` ativado por argumento sem perfil (um argumento esquecido em `.\dev` dispararia a importação; o perfil também carrega as propriedades sem web); classe `main` separada (ainda precisaria de perfil, já que o component scan é o mesmo); endpoint HTTP de importação (expõe escrita na API, contra a constituição de "só leitura" e sem autenticação); script SQL gerado (a regra de expansão/limpeza sairia do Java testado); módulo Maven separado (dobra build e configuração para um uso eventual).
- **DT-02: o importador não baixa nada** — com o arquivo commitado (decisão 2 B), `.\importar-hinos` funciona sem rede; o download é um passo único do devops, documentado no `data/README.md`. Ver pergunta 1 (o CA 1 ainda fala em "baixa a fonte se faltar").
- **DT-03: normalizar tudo antes da transação; transação só para a gravação** — arquivo ruim ou JSON inválido falha sem tocar no banco; a transação fica curta. Descartado: ler e gravar em streaming dentro da transação (sem ganho para 520 KB).
- **DT-04: `HymnWriteRepository` separado do `HymnRepository`** — o repositório de leitura serve a API e continua só leitura; a escrita só existe para o importador e tem testes próprios. A leitura do hino atual (para comparar) reaproveita `HymnRepository.findByNumber`. Descartado: pôr `save` no `HymnRepository` (mistura um caminho de escrita, usado uma vez por mês, com a leitura da API).
- **DT-05: não reescrever hino sem mudança** — a comparação de records decide novo/atualizado/sem mudança; a 2ª execução não toca em nenhuma linha e o relatório mostra "sem mudança: 640", o que torna a idempotência visível. Os blocos de hino atualizado são apagados e reinseridos (mais simples e seguro que diff por posição; garante 1..n contíguo sem brigar com a `unique`).
- **DT-06: grupo de estrofe sem número logo após coro é continuação do coro** — na fonte real são 6 linhas soltas entre/após coros (hinos 50, 180, 223, 559); tratá-las como estrofe faria a expansão inserir o coro depois de uma "estrofe" de uma linha, quebrando a leitura no telão. Fica numa função pura (`GroupMerger`), com cada caso listado no relatório para o Gerente. Descartado: transformar a linha em bloco próprio de coro (o operador veria um slide de uma linha no meio do coro).
- **DT-07: expansão "coro explícito seguinte vence, senão coro vigente"** — reproduz o seed (7 e 467) e trata dois coros como pede o requisito 3. Coro que só aparece depois da última estrofe não é repetido para trás.
- **DT-08: autoria só no fim do hino e "Autor:" só com dois-pontos** — medido na fonte: nenhuma linha de iniciais fora do fim, e "Autor" aparece 5 vezes dentro da letra. Restringir ao fim elimina o maior risco de falso positivo; o resto vai para o relatório.
- **DT-09: sem migration** — a autoria não é gravada (fora do escopo) e o schema da 002 comporta tudo.
- **DT-10: arquivos de teste fictícios em `backend/src/test/resources/importer/`** — letras inventadas, no formato da fonte; nenhum teste lê `data/hinos-v3.json` (a bateria não depende do arquivo real; a validação real é do QA).

## Riscos e impactos
- **Qualidade da fonte** (erros de digitação, versos colados, aspas): o importador não corrige; tudo cai em "linhas suspeitas". Mitigação: relatório por regra; revisão do Gerente. Correções ficam para a feature de edição.
- **Falsos positivos da autoria** (cortar letra real): restrito ao fim do hino, com exceções (`Ó.`, `Oh.`, "Autor" sem dois-pontos), testes com os falsos positivos e a subseção "coladas" (~45) para conferência. Falso negativo (autoria que sobra): o QA roda a consulta de iniciais no banco e lista os restantes.
- **Coro mal posicionado** (DT-06/DT-07 em hinos irregulares): 9 hinos com mais de um coro e 4 com fusão saem listados com a sequência final; o Gerente confere 32, 50 e 559 na tela.
- **Runner subindo junto com o backend por engano:** só com o perfil `import`; teste automático garante que o contexto padrão não tem o bean; o `.\dev` não passa perfil.
- **Tamanho do arquivo** (531 KB, 13.421 linhas): irrelevante para memória e tempo; 640 consultas de leitura + ~3.500 inserts numa transação levam segundos. Peso no Git aceito pelo Gerente (2 B).
- **Hinos 7 e 467 mudam** (título com vírgula no 7; texto conforme a fonte): esperado pelo CA 3, aparece na seção "Atualizados". Testes que comparam 7/467 com o `HymnFixtures` continuam válidos, porque rodam em banco novo do Testcontainers (só migrations), nunca no banco de dev.
- **Testes de integração do importador alterando dados compartilhados:** a classe usa contexto próprio (contêiner próprio) e reinicia o schema antes de cada teste (ver Testes), para não afetar `HymnRepositoryTests`/`HymnApiIntegrationTests`.
- **Windows/PowerShell:** acentos no console (resolvido com `stdout.encoding` + `OutputEncoding`); `.ps1` só ASCII (padrão dos irmãos); caminhos sempre entre aspas; `cmd.exe /c` trava nos agentes (usar `powershell -Command`); o `mvnw package` com o `.\dev` no ar pode reiniciar o backend pelo devtools se houver classe recompilada (inofensivo).
- **Jackson 3 no Boot 4:** pacotes mudaram (`tools.jackson.*`); o backend confere no classpath antes de escrever o adaptador.
- **Hash diferente no download** (fonte reescrita no mesmo commit é impossível, mas proxy/CRLF não): o `-text` no `.gitattributes` e a conferência do hash cobrem.

## Estratégia de testes
Arquivos fictícios (`backend/src/test/resources/importer/`):
- `hinos-ficticios.json` (formato da fonte, letras inventadas): ~12 registros cobrindo: hino com coro após a 1ª estrofe e autoria em linha própria; hino sem coro com autoria colada; hino com dois coros e autoria em grupo próprio (forma do 32); hino com coro antes da 1ª estrofe; hino com `<br>`, espaços, linha vazia e `"'` no fim; hino com `c, v(null), c` (fusão); hino com "Autor da vida" no meio (não é removido); hino com uma linha por regra de suspeito e um bloco de 13 linhas; título com vírgula, hífen e apóstrofo; inválidos: número 0, 641, sem título, só coro, `type` desconhecido, número repetido; e o **número 7** com conteúdo fictício (para testar "atualizado").
- `hinos-json-invalido.json` (JSON quebrado), `hinos-raiz-objeto.json` (raiz não é lista).

| Teste | Tipo | Casos |
|---|---|---|
| `LineCleanerTests`, `AuthorshipExtractorTests`, `GroupMergerTests`, `ChorusExpanderTests`, `TitleFormatterTests`, `HymnValidatorTests`, `SuspectDetectorTests` | unitário puro (JUnit, sem Spring) | os casos listados em "Regras puras" |
| `HymnNormalizerTests` | unitário puro | pipeline completo por hino: ordem das etapas, notas, rejeição; hino fictício com forma do 7 gera 8 blocos V/C alternados |
| `AdoniasV3ReaderTests` | unitário (arquivo de teste) | lê o fictício (contagem, mapeamento `v/c`, `num` nulo); `type` desconhecido vira `problems`; JSON inválido, raiz objeto e arquivo ausente → `SourceReadException` com mensagem em português |
| `ImportReportWriterTests` | unitário puro | seções na ordem, status `CONCLUÍDA`/`FALHOU`, conta do total, listas vazias com "nenhum" |
| `HymnWriteRepositoryTests` | Testcontainers | insert novo; update preserva `id` e troca blocos com posições 1..n; `findAllNumbers`, contagens |
| `HymnImportIntegrationTests` | Testcontainers, contexto próprio (`@DirtiesContext` na classe) e `flyway.clean()` + `migrate()` antes de cada teste (`spring.flyway.clean-disabled=false` só no teste) | (1) importa o fictício: contagens do relatório, blocos expandidos, nenhuma linha com tag/vazia/autoria (consulta SQL), ignorados com motivo, faltantes = 1..640 menos os presentes, 467 "mantido fora da fonte" e intacto, 7 "atualizado" com diferenças; (2) **idempotência**: segunda execução → tudo "sem mudança", mesmas contagens de `hymn`/`hymn_block`, mesmos `id` de `hymn`, nenhum `(hymn_id, position)` repetido; (3) **transação**: `@MockitoSpyBean HymnWriteRepository` lança exceção no 3º `save` → nada gravado (contagens e o 7 iguais ao seed), relatório `FALHOU` com motivo; (4) JSON inválido → falha antes da transação, banco intacto |
| `HymnImportRunnerTests` | Spring Boot Test | contexto **padrão** não tem bean `HymnImportRunner`; com `@ActiveProfiles("import")`, `file` = fictício e `report` em `@TempDir`, e `ImportExit` substituído por `@MockitoBean`: exit 0 e relatório escrito; arquivo ausente → exit 1; sem `file` → exit 2 |

Saída em `.dev/test.log` (padrão). Cada agente roda os testes da sua tarefa; o scrum-master roda a bateria completa no fim.

## Validação com o arquivo real (QA-01, sem reproduzir letras)
Consultas pelo contêiner, sem ler o `.env`: `docker compose exec -T db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -At -c "<consulta>"'`. Conferir **contagens e estruturas**, nunca colar letras no relatório:
1. `.\importar-hinos` (banco no ar via `.\dev -NoBrowser`): exit 0; resumo no terminal; relatório existe.
2. `select count(*), min(number), max(number), count(distinct number) from hymn` → 640, 1, 640, 640; bate com a conta do resumo.
3. Sem HTML/vazias/espaços: `select count(*) from hymn_block b, unnest(b.lines) l where l ~ '<[^>]+>' or btrim(l) = '' or l <> btrim(l)` → 0.
4. Sem autoria: linhas inteiras de iniciais (`l ~ '^\s*([A-ZÀ-Þ][a-zà-ÿ]{0,2}\.\s*)+[A-ZÀ-Þ]?[\s.,;]*$'`), `l ~* '^autor(es)?\s*:'` e coladas (`l ~ '[.!?,;]\s+([A-ZÀ-Þ][a-zà-ÿ]{0,2}\.){1,}[A-ZÀ-Þ]?\.?\s*$'`) → 0; se sobrar algum, listar só número do hino e bloco.
5. Integridade: nenhum `(hymn_id, position)` repetido; `max(position) = count(*)` por hino; todo hino tem ao menos um `VERSE`.
6. Estruturas (tipo + `cardinality(lines)` por posição): 7 = V4 C4 V4 C4 V4 C4 V4 C4; 467 = V5 C5 V6 C5 V6 C5 V5 C5; 13 só `VERSE` (5 blocos); 32 com 2 conteúdos distintos de coro (`count(distinct lines) where type='CHORUS'` = 2) e sequência V C1 V C1 V C1 V C1 V C2. Hinos sem nenhum `CHORUS` = 208.
7. Título do 7 = `Cristo Cura, Sim!`; `select count(*) from hymn where title = upper(title) and title ~ '[A-Z]{2}'` → 0.
8. Relatório: seção "Atualizados" contém 7 e 467; "Ignorados" e "não vieram" vazios; contagens de autoria (linha própria/colada/grupo), títulos duvidosos, suspeitos por regra (só números).
9. **Segunda execução:** contagens de `hymn` e `hymn_block` iguais; resumo "sem mudança: 640".
10. Falhas: `.\importar-hinos -Arquivo backend\src\test\resources\importer\hinos-json-invalido.json` → mensagem clara, exit ≠ 0, contagens iguais; arquivo inexistente → mensagem; `.\dev-stop` e rodar → "banco nao esta no ar", nada iniciado.
11. `data/`: hash e tamanho do arquivo iguais ao `README.md`; `git check-attr`; `git status` limpo depois de importar (relatório e logs só em `.dev/`); o script não tem nenhum acesso à rede (inspeção).
12. `.\dev -NoBrowser` continua funcionando; `curl :5143/hinos/1`, `/100`, `/300`, `/640` → 200 (só status e número de blocos).

**Fica para o Gerente (portão 3):** buscar na tela http://localhost:5143 os hinos **1, 100, 300 e 640** e, de quebra, **32, 50, 559** (coros) e **638** (blocos longos), conferindo leitura no telão; revisar no `.dev/importacao-hinos.md` as seções "Atualizados" (7 e 467), "Títulos duvidosos", "Autoria colada", "Estrutura ajustada" e "Linhas suspeitas".

## Divisão de tarefas e ordem
1. **DEVOPS-01** — arquivo da fonte: download fixo no commit, conferência (tamanho, SHA-256, 640 registros) sem abrir o conteúdo, `.gitattributes`, `data/README.md`.
2. **BACK-01** — `importer/source` (modelo neutro) + `LineCleaner`, `AuthorshipExtractor`, `TitleFormatter` com testes unitários.
3. **BACK-02** — `GroupMerger`, `ChorusExpander`, `HymnValidator`, `SuspectDetector`, `HymnNormalizer` com testes unitários.
4. **BACK-03** — `AdoniasV3Reader` + arquivos de teste fictícios + `AdoniasV3ReaderTests`.
5. **BACK-04** — `HymnWriteRepository`, `HymnImportService`, `ImportReport`/`ImportReportWriter` + `HymnWriteRepositoryTests`, `ImportReportWriterTests`, `HymnImportIntegrationTests`.
6. **BACK-05** — `ImportProperties`, `ImportExit`, `HymnImportRunner`, `application-import.properties` + `HymnImportRunnerTests`. O encerramento é validado pelos testes; o backend **não** roda o jar contra o banco de dev (a 1ª execução real é a do DEVOPS-02, com o arquivo real).
7. **DEVOPS-02** — `scripts/importar-hinos.ps1` + `importar-hinos.cmd`; validar mensagens de pré-requisito (arquivo ausente, banco parado, build quebrado) e a 1ª importação real (exit 0, resumo).
8. **QA-01** — roteiro "Validação com o arquivo real" e tabela de rastreabilidade.
9. **architect** — revisão.
10. **po** (fora da execução) — `CLAUDE.md` (estado atual, comando `.\importar-hinos` testado, `data/`) e `specs/licoes.md`. **Não** vai para o devops (lição da 003).

Dependências: DEVOPS-01 ∥ (BACK-01 → BACK-02 → BACK-03) → BACK-04 → BACK-05 → DEVOPS-02 (precisa do DEVOPS-01) → QA-01 → architect → po. Sem tarefa de dba (sem DDL) nem de frontend.

## Rastreabilidade
| CA | Onde é atendido | Como será testado |
|---|---|---|
| `.\importar-hinos` com banco no ar importa e mostra o relatório; `count(*)` = conta do relatório = 640; faltantes listados | DEVOPS-02 (script), BACK-04 (serviço, relatório), BACK-05 (runner); DT-02 (sem download, ver pergunta 1) | `HymnImportIntegrationTests` (1) com faltantes no fictício; `ImportReportWriterTests`; QA-01 itens 1, 2 e 8 |
| 2ª execução não muda contagens nem duplica blocos | BACK-04 (DT-05, upsert + troca de blocos) | `HymnImportIntegrationTests` (2); QA-01 item 9 e consulta de duplicados (item 5) |
| 7 e 467 com os mesmos blocos e ordem; diferenças no relatório; título conforme 3 A | BACK-02 (`ChorusExpander`, DT-07), BACK-01 (`TitleFormatter`, autoria), BACK-04 (seção "Atualizados") | `ChorusExpanderTests` (forma do 7), `HymnNormalizerTests`, `HymnImportIntegrationTests` (1) com 7 fictício; QA-01 itens 6, 7 e 8; Gerente revisa a seção |
| Nenhum `<br>`, tag, linha vazia nem autoria no texto | BACK-01 (`LineCleaner`, `AuthorshipExtractor`, DT-08) | testes unitários dos dois; consulta SQL no `HymnImportIntegrationTests` (1); QA-01 itens 3 e 4 |
| Sem coro (13) só estrofes; dois coros (32) mantidos | BACK-02 (`ChorusExpander`, `GroupMerger`) | `ChorusExpanderTests` (sem coro, dois coros, forma do 32); QA-01 item 6; Gerente vê 32 na tela |
| Arquivo inválido ou banco desligado: mensagem clara e banco intacto | BACK-03 (`SourceReadException`), BACK-04 (DT-03, transação), BACK-05 (exit codes), DEVOPS-02 (pré-requisitos) | `AdoniasV3ReaderTests`, `HymnImportIntegrationTests` (3) e (4), `HymnImportRunnerTests`; QA-01 item 10 |
| Gerente busca 1, 100, 300 e 640 na tela; revisa suspeitos | BACK-02 (`SuspectDetector`), relatório | QA-01 item 12 (status 200) e roteiro; **validação visual do Gerente** |
| `./mvnw test` passa sem letras reais e `.\dev` continua funcionando | todas (DT-10; runner só no perfil `import`) | bateria completa do scrum-master; `HymnImportRunnerTests` (contexto padrão sem runner); QA-01 item 12 |
| Fonte em `data/` com README; relatório fora do Git; funciona sem rede | DEVOPS-01, DEVOPS-02 (DT-02) | QA-01 item 11 |

## Perguntas para o po
1. **CA 1 e requisito 8 ainda falam em download** ("baixa a fonte se faltar", "sem rede no download"), mas a decisão 2 B commitou o arquivo e o requisito 1 diz "sem precisar de rede". O plano faz o `.\importar-hinos` **não baixar nada** (arquivo ausente → mensagem para restaurar pelo Git) e deixa o download como passo único do devops, documentado no `data/README.md`. Recomendo o po ajustar o texto do CA 1 na spec (sem mudar a intenção) antes da execução. Se o Gerente quiser o download automático quando faltar, entra um passo no script com a URL fixa e a conferência do hash.
2. **Grupos sem número no meio do coro (DT-06):** 6 linhas soltas nos hinos 50, 180, 223 e 559 são tratadas como continuação do coro. É interpretação técnica de uma irregularidade da fonte, listada no relatório; vale o Gerente saber ao aprovar.
3. **Hinos com mais de um coro (DT-07):** no 32, o 1º coro se repete depois das estrofes 2, 3 e 4 e o 2º só aparece depois da 5ª (`E C1 E C1 E C1 E C1 E C2`). É a leitura literal do requisito 3; o Gerente confere na tela os 9 hinos listados no relatório.

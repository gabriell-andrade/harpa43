# Feature 004 — Importar os 640 hinos de uma fonte externa

**Status:** Aprovada
**Fluxo:** Completo (banco, regra de negócio e script de ambiente)

## Objetivo
Ter os 640 hinos da Harpa Cristã no banco sem digitar nada à mão. Um importador lê uma fonte pública já existente, limpa os dados, grava no modelo da feature 002 e pode ser rodado de novo sem duplicar nada. Depois dele, o operador projeta qualquer hino de 1 a 640 pela tela da 003.

## Contexto
- Features 001 a 003 aprovadas. O banco tem `hymn` e `hymn_block` (blocos ordenados, tipo `VERSE` ou `CHORUS`, linhas em `text[]`) e só os hinos 7 e 467 (seed da V3). A API `GET /hinos/{numero}` e a tela de projeção já funcionam com qualquer hino que estiver no banco.
- Decisão da 002: o coro é gravado como **bloco explícito, na ordem de exibição** (hino 7 = estrofe 1, coro, estrofe 2, coro, ...). Por isso o importador precisa **expandir** o coro: repeti-lo depois de cada estrofe, como a tela mostra hoje.
- Constituição: o importador é uma camada separada (o domínio não conhece o formato da fonte), idempotente pelo número do hino e valida os dados antes de gravar (princípio 7).
- Risco aceito pelo Gerente: direitos autorais das letras (CPAD).

### Fontes avaliadas (levantamento de 21/12/2026)
| Fonte | Formato | Licença | Observações |
|---|---|---|---|
| [Adonias1992/harpa-crista-canal](https://github.com/Adonias1992/harpa-crista-canal) `hinos-v3.json` (~520 KB) | Lista de `{ n, title, groups: [{ type: "v"/"c", num, lines }] }`. Estrofes e coros são grupos separados, na ordem; há hino sem coro e hino com dois coros (32). | Nenhuma | Repositório criado em 18/12/2026, 0 estrelas, repo de "canal de atualização" de letras de um app (versões v2 e v3). Título em MAIÚSCULAS. Autoria (ex.: "H.M.W.") vem como última linha do texto. Erros de digitação visíveis ("gíória", "CHAMANPO", versos colados). |
| [DanielLiberato/Harpa-Crista-JSON-640-Hinos-Completa](https://github.com/DanielLiberato/Harpa-Crista-JSON-640-Hinos-Completa) `harpa_crista_640_hinos.json` (~520 KB) | Objeto com chaves "1" a "640": `{ hino: "N - Título", coro: "texto", verses: { "1": "texto", ... } }`. Um coro só por hino, em campo separado. | Nenhuma | Último commit em 04/11/2025, 33 estrelas, usado por outros projetos. Título em formato normal. Texto com `<br>` (HTML), "Autor: ..." embutido, letras trocadas por `!`, aspas desbalanceadas. |
| [victormonteyro2012-glitc/Hinos-harpa-001-640](https://github.com/victormonteyro2012-glitc/Hinos-harpa-001-640) | Um arquivo `Hino N.json` por hino, dentro de um `Harpa.zip`. | Própria: arquivos livres, mas letras seguem os direitos dos autores/CPAD | Não foi possível abrir o zip no levantamento, então formato e qualidade não foram avaliados. |
| DevViniciusAmaral/harpa-crista | — | — | Repositório não encontrado (404). |

Limite do levantamento: nenhuma fonte teve os 640 hinos conferidos de ponta a ponta; trechos lidos não tinham números repetidos. A qualidade só se confirma rodando o importador (ver requisito 7).

## Requisitos
1. **Fonte e arquivo local.** O importador lê um arquivo JSON local, no formato da fonte escolhida (pergunta 1). O arquivo da fonte (Adonias1992 `hinos-v3.json`, de uma **versão fixa**, identificada por commit) é baixado uma vez e **versionado no repositório** em `data/`, junto com um `data/README.md` que registra a origem (URL, commit, data do download) e a ausência de licença na fonte. Um script `.\importar-hinos` (padrão `scripts/*.ps1` + atalho `.cmd` na raiz) roda o importador sobre esse arquivo, sem precisar de rede. *(Decisões do Gerente: perguntas 1 A e 2 B.)*
2. **Camada separada.** O leitor do formato da fonte (adaptador) fica separado do domínio e do banco; trocar de fonte significa escrever outro adaptador, sem mexer no modelo, na API nem no front.
3. **Expansão do coro.** Depois de importado, o hino segue a regra da tela atual: estrofe, coro, estrofe, coro, ... Um hino sem coro tem só estrofes; um hino com mais de um coro mantém cada coro a partir da posição em que aparece (o coro vigente se repete após cada estrofe seguinte, até surgir outro coro).
4. **Limpeza e normalização.** Antes de gravar, o importador:
   - remove tags HTML (como `<br>`) transformando em quebra de linha, tira espaços sobrando e linhas vazias;
   - separa a linha de **autoria** (ex.: "H.M.W." ou "Autor: ...") do texto, para que ela **não apareça na projeção**; a autoria removida entra no relatório (não é gravada nesta feature);
   - normaliza o título para o formato usado hoje (ex.: "Cristo Cura, Sim!"), conforme a pergunta 3.
   O importador **não tenta corrigir erros de digitação** da fonte; ele só os sinaliza no relatório (ver requisito 7).
5. **Idempotência.** Rodar de novo atualiza cada hino pelo **número** (substitui título e blocos) e não duplica hinos nem blocos. Os hinos 7 e 467 da seed passam a vir da fonte.
6. **Validação e transação.** Hino sem número válido (1 a 640), sem título ou sem nenhuma estrofe é **ignorado e listado** no relatório, sem derrubar os demais. A gravação inteira roda em uma transação: se der erro no meio (arquivo ilegível, JSON inválido, banco indisponível), o banco fica como estava e a mensagem diz o motivo.
7. **Relatório.** Ao final, o importador mostra: total lido, importados (novos e atualizados), ignorados (com número e motivo), números de 1 a 640 que não vieram na fonte, e uma lista de **linhas suspeitas** para revisão manual (por exemplo: palavras com letra solta como "p ra", linha começando com vírgula ou pontuação solta, `!` no meio de palavra, aspas desbalanceadas, bloco com mais de 12 linhas). O relatório é salvo em `.dev/` e resumido no terminal.
8. **Comando.** O importador roda com o banco no ar (o `.\dev` já sobe o ambiente) e termina sozinho, devolvendo o terminal; não fica preso. Falha de pré-requisito (banco desligado, arquivo `data/hinos-v3.json` ausente) dá mensagem clara em português; se o arquivo faltar, a mensagem manda restaurá-lo do Git (`git checkout`), pois o comando não baixa nada.
9. **Testes automatizados** com um arquivo de teste pequeno e **fictício** (letras inventadas, não as reais): expansão do coro (com, sem e com dois coros), limpeza (HTML, autoria, espaços, linhas vazias), validação, idempotência (rodar duas vezes) e transação (erro no meio não deixa nada gravado), em teste de integração com Testcontainers. A lógica de expansão e de limpeza são funções puras testadas.
10. **Documentação.** `CLAUDE.md` com o comando de importação, testado; `specs/licoes.md` atualizado no fim.

## Critérios de aceite
- [ ] `.\importar-hinos` com o banco no ar importa o arquivo `data/hinos-v3.json` (versionado no Git, sem baixar nada) e mostra o relatório; o número de hinos no banco (`select count(*) from hymn`) bate com o "importados + hinos que já existiam e não vieram" do relatório, e o esperado é **640**; se vier menos, o relatório lista exatamente quais números faltam.
- [ ] Rodar o importador uma segunda vez não muda a contagem de `hymn` nem de `hymn_block` e não deixa blocos duplicados.
- [ ] Hinos **7 e 467**, depois da importação, têm os mesmos blocos e a mesma ordem de hoje (estrofe, coro, estrofe, coro, ...); diferenças de texto (por correção ou erro da fonte) aparecem listadas no relatório, e as de pontuação ou maiúsculas do título são tratadas conforme a pergunta 3.
- [ ] Nenhum hino importado tem `<br>`, tags HTML, linhas vazias, nem linha de autoria no texto projetado (checado por consulta ao banco).
- [ ] Um hino sem coro (ex.: 13) aparece só com estrofes; um hino com dois coros (se a fonte tiver, ex.: 32) mantém os dois.
- [ ] Arquivo inválido ou banco desligado: mensagem clara em português e banco intacto.
- [ ] Na tela (http://localhost:5143) o Gerente busca pelo menos os hinos 1, 100, 300 e 640 e confere que abrem e leem bem no telão; os suspeitos do relatório são revisados por ele.
- [ ] `./mvnw test` passa com os testes novos (sem usar as letras reais) e `.\dev` continua funcionando.
- [ ] O arquivo da fonte está em `data/` com o `README.md` de origem (URL, commit e data); o relatório gerado em `.dev/` não vai para o Git. O `.\importar-hinos` funciona sem rede.

## Fora do escopo
- Corrigir erros de digitação das letras (edição de letras fica para uma feature futura; o relatório só aponta).
- Gravar a autoria dos hinos (coluna nova); busca por título e lista de hinos (005); telas separadas (006).
- Importar áudio, partitura ou cifra; atualização automática periódica da fonte.
- Resolver a questão de direitos autorais (risco aceito pelo Gerente).

## Decisões do Gerente (respondidas: 1 A, 2 B, 3 A)
Resumo: 1) fonte = Adonias1992 `hinos-v3.json`; 2) o arquivo da fonte é **commitado** no repositório, em `data/`, com README de origem (o repositório do projeto é público e a fonte não tem licença; o Gerente conhece o risco e o aceitou, junto com o risco de direitos autorais já registrado na constituição); 3) títulos convertidos para formato normal, com os duvidosos no relatório. As opções originais seguem abaixo como registro.

## Perguntas originais
1. **Qual fonte usar?**
   - **A (recomendo): Adonias1992 `hinos-v3.json`.** É a que mais se parece com o nosso modelo (estrofes e coros já como blocos tipados e na ordem, inclusive hino com dois coros) e é mantida como "canal de correções" de letras. Pontos fracos: repositório novo (18/12/2026), sem estrelas e sem licença, com autoria dentro do texto e título em maiúsculas. Para não depender dele, o script baixa uma versão fixa (commit) e guarda o arquivo local.
   - **B: DanielLiberato `harpa_crista_640_hinos.json`.** Mais antiga e conhecida (33 estrelas), título já em formato normal e coro em campo próprio, mas com `<br>`, "Autor:" embutido, letras trocadas por `!` e um coro só por hino.
   - **C: victormonteyro2012-glitc (zip).** É a única com licença explícita (para os arquivos, não para as letras), mas não consegui avaliar o formato nem a qualidade; exigiria uma investigação extra antes do plano.
2. **Onde fica o arquivo da fonte?**
   - **A (recomendo): fora do Git.** O script baixa para uma pasta ignorada (ex.: `data/`), e o repositório guarda só o código do importador. Como as fontes não têm licença e as letras são da CPAD, isso evita publicar ~520 KB de letras no seu repositório público do GitHub.
   - **B:** commitar o arquivo no repositório (qualquer pessoa que clonar já tem os hinos, sem baixar nada).
3. **Título dos hinos:** a fonte A traz em MAIÚSCULAS e os hinos 7 e 467 hoje estão em formato normal ("Cristo Cura, Sim!").
   - **A (recomendo):** o importador converte para formato normal (primeira letra de cada palavra maiúscula, exceto palavras pequenas como "de", "do", "a", "e"), para ficar igual aos que já existem; os casos duvidosos vão para o relatório.
   - **B:** manter exatamente como vem da fonte (maiúsculas), sem conversão.
   (Se você escolher a fonte B na pergunta 1, esta pergunta deixa de valer: os títulos já vêm em formato normal.)

# Plano técnico — 005 Hinos longos divididos em partes na projeção

**Status:** Aprovado (2026-12-21)

## Resumo da solução
A divisão acontece **só no front**, dentro da camada `domain/`, que já monta os slides com funções puras (princípio 8). Uma função pura nova, `splitLines(lines, maxLines)`, divide as linhas de um bloco em *n = teto(linhas ÷ limite)* partes, com as maiores primeiro. O `buildSlides` passa a gerar **um slide por parte** (em vez de um por bloco) e marca cada slide de bloco dividido com o número da parte e o total de partes. Como cada parte já é um slide, a navegação (`nextIndex`/`previousIndex`), o reducer, o teclado e o ajuste de fonte **não mudam**: andam de slide em slide, e o ajuste de fonte já roda a cada troca de índice. O contador `X/N` continua igual, porque todas as partes de um bloco herdam o mesmo `verseNumber`. A tela ganha um indicador de parte (`1/2`) ao lado do contador, no mesmo estilo, só nos slides de bloco dividido. O limite é a constante `MAX_LINES_PER_SLIDE = 8`. Backend, banco, API e importador ficam intocados. O QA mede o impacto com consultas de contagem no banco (só números).

## Componentes afetados (com caminhos)
```
frontend/src/
├── domain/
│   ├── splitLines.ts            (novo: MAX_LINES_PER_SLIDE e splitLines, puros)
│   ├── splitLines.test.ts       (novo)
│   ├── slides.ts                (alterado: buildSlides gera partes; tipo Slide ganha `part`; nova partLabel)
│   └── slides.test.ts           (alterado: casos com partes)
├── state/presentation.test.ts   (alterado: navegação por partes, ida e volta, com fixture longa)
├── components/
│   ├── ProjectionScreen.tsx     (alterado: indicador de parte ao lado do contador)
│   └── ProjectionScreen.test.tsx(alterado: teste de tela do indicador)
├── styles.css                   (alterado: contador vira grupo com contador + indicador)
└── test/fixtures.ts             (alterado: hino fictício longo, letras inventadas)
```
Não mudam: `state/presentation.ts`, `hooks/*`, `lib/*`, `api/*`, `App.tsx`, `ControlBar.tsx` e todo o `backend/`.

Documentação (requisito 9 da spec): `specs/00-constituicao.md` (limite de 8 linhas por slide), `CLAUDE.md` ("Estado atual": a projeção divide blocos acima de 8 linhas em partes) e `specs/licoes.md`.

## Modelo de dados
Sem mudança no banco (requisito 3). O dba não participa.

Mudança só no tipo do front (`domain/slides.ts`), em alto nível:
- `Slide` de estrofe/coro ganha um campo **opcional** `part: { number: number; total: number }`, presente **só** quando o bloco foi dividido (total ≥ 2). Bloco que cabe no limite gera exatamente o mesmo objeto de hoje, sem `part` (CA 1).
- `SlideDeck` não muda (`header`, `slides`, `totalVerses`).

## Contratos de API
Nenhum contrato muda. `GET /hinos/{numero}` continua devolvendo blocos inteiros; o front divide na exibição.

## Front-end

### Função de divisão (`domain/splitLines.ts`)
- `export const MAX_LINES_PER_SLIDE = 8`
- `splitLines(lines: readonly string[], maxLines: number): string[][]`
  - `lines.length <= maxLines` (incluindo 0 e 1 linha): devolve `[cópia de lines]` (uma parte só).
  - Caso contrário: `n = ceil(L / maxLines)`, `base = floor(L / n)`, `resto = L % n`; as `resto` primeiras partes têm `base + 1` linhas e as demais `base`, preservando a ordem das linhas. Com limite 8: 9 → 5+4; 16 → 8+8; 17 → 6+6+5.
  - `maxLines` precisa ser inteiro ≥ 3; senão lança `RangeError` (DT-03).
  - Não altera o array recebido.

### Montagem dos slides (`domain/slides.ts`)
- `buildSlides(hymn, maxLines = MAX_LINES_PER_SLIDE)`: para cada bloco, `splitLines` e um slide por parte, com o mesmo `kind` e o mesmo `verseNumber` do bloco (estrofe incrementa `verseNumber` uma vez por bloco, não por parte). Se houver mais de uma parte, cada slide recebe `part: { number: i + 1, total: n }`.
- `totalVerses` continua contando blocos de estrofe.
- `counterLabel` não muda.
- Nova `partLabel(deck, index): string | null` → `"1/2"` quando o slide tem `part`; `null` no título e em blocos não divididos.
- `nextIndex`/`previousIndex` não mudam: a seta esquerda na primeira parte de um bloco cai na última parte do bloco anterior porque as partes são slides consecutivos (requisito 4).

### Tela (`components/ProjectionScreen.tsx` e `styles.css`)
- O canto superior direito passa a ser um grupo (`.counter`, mesma posição e estilo de hoje: `top/right 20px`, 24px, opacidade 0.7) com dois elementos em linha: **indicador de parte à esquerda** e **contador à direita**, separados por um espaço fixo (DT-04).
- O indicador é texto puro, com `aria-label="Parte 1 de 2"` para o teste de tela achar o elemento sem confundir com o contador.
- O grupo aparece se houver contador **ou** indicador (um coro longo antes da primeira estrofe tem indicador e não tem contador).
- Estados: o front não ganha estado novo. Carregando, vazio, erro e sucesso continuam como na 003; o indicador é só mais uma informação do slide de sucesso.
- O `contentKey` do `useFitText` já usa o índice do slide, então cada parte reajusta a fonte (requisito 6), sem mudança no hook.

### Testes (requisito 8)
- `splitLines.test.ts`: bloco menor que o limite, igual ao limite (8), 9 → [5,4], 16 → [8,8], 17 → [6,6,5], bloco de 1 linha, bloco vazio, limite configurável (ex.: 6 e 10), nenhuma parte com 1 linha numa varredura de 2 a 40 linhas e limites 3 a 12, nenhuma parte acima do limite, ordem preservada (concatenar as partes devolve o original), entrada congelada não quebra, `RangeError` para limite < 3 ou não inteiro.
- `slides.test.ts`: os testes atuais continuam passando sem mudança (hinos 7 e 467 iguais, sem `part`); hino fictício com estrofe de 17 linhas e coro de 9 linhas: ordem dos slides, linhas de cada parte, contador igual em todas as partes de uma estrofe, coro longo não avança o contador, `partLabel` certo; hino sem coro com estrofe longa; hino com dois coros diferentes, um deles longo; coro longo antes da primeira estrofe; `buildSlides` com limite passado como argumento.
- `presentation.test.ts`: com a fixture longa, `next` percorre todas as partes em ordem até o último slide e para; `previous` volta pelas mesmas partes até o título e para.
- `ProjectionScreen.test.tsx`: slide de parte mostra contador e indicador (`Parte 1 de 2`); slide de bloco não dividido não tem indicador; slide de título não tem nenhum dos dois; coro longo antes da primeira estrofe mostra só o indicador.
- Fixtures: hino fictício (número fora de 1..640, ex.: 9999) com **letras inventadas** (`'linha 1'`, `'linha 2'`...). Nenhuma letra real entra em teste.

### Medição do impacto (requisito 7, QA)
Com o ambiente no ar e os 640 hinos importados (conferir antes `count(*)` em `hymn` = 640; se não, pedir ao po para rodar `.\importar-hinos`), consultas **só de contagem e números** em `hymn_block` usando `cardinality(lines)`:
- por limite 6, 8 e 10: quantidade de blocos com mais linhas que o limite e quantidade de hinos distintos;
- lista dos números dos hinos com algum bloco acima de 8 linhas;
- quantidade de linhas por bloco do hino 638 (para conferir a divisão esperada).
As consultas rodam pelo `psql` dentro do contêiner do banco usando as variáveis do próprio contêiner (ex.: `docker compose exec -T db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "..."'`), sem ler o `.env`. Nunca selecionar a coluna `lines` nem `title`. O resultado vai no relatório do QA e o po leva para o `entrega.md`.

### Ordem sugerida de execução
1. FRONT-01: `splitLines` + testes.
2. FRONT-02: `buildSlides` com partes, `partLabel`, fixture fictícia longa, testes de slides e do reducer.
3. FRONT-03: indicador na tela + CSS + teste de tela.
4. QA-01: medição (pode rodar em paralelo, não depende do código).
5. QA-02: validação final: `npm.cmd test`, `run lint`, `run build`, `.\mvnw -q test` e `git diff --stat` sem nada em `backend/`; roteiro visual para o Portão 3 (638 e dois hinos da lista de afetados, janela redimensionada e tela cheia).
6. DOC-01: constituição (limite de 8 linhas), `CLAUDE.md` ("Estado atual") e lições, antes da revisão do architect (ver perguntas).
7. Revisão do architect.

## Decisões técnicas
- **DT-01: dividir no `domain/` do front, gerando um slide por parte.** Motivo: a spec manda dividir na exibição, sem tocar banco/API (req. 3); com uma parte = um slide, navegação, reducer, teclado e ajuste de fonte funcionam sem mudança, e a lógica fica em função pura testável (princípio 8) e reaproveitável quando houver tela de operador separada. Descartado: dividir no backend/API (contraria a spec) e guardar "subíndice de parte" no reducer (duplicaria a navegação e complicaria voltar para a última parte do bloco anterior).
- **DT-02: `part` opcional no `Slide`, ausente quando o bloco não é dividido.** Motivo: blocos que cabem geram o mesmo objeto de hoje, o que torna o CA 1 verificável com os testes atuais intactos. Descartado: `part` sempre presente com `total: 1` (muda todos os slides e obriga cada consumidor a filtrar total 1).
- **DT-03: `splitLines` exige limite inteiro ≥ 3.** Motivo: com a divisão uniforme e *n = teto(L ÷ limite)*, limite ≥ 3 garante que nenhuma parte fica com uma linha só (req. 2); com limite 2, um bloco de 3 linhas daria 2+1. O limite real é 8, então a trava só protege contra uma configuração errada no futuro. Descartado: aceitar qualquer limite e "consertar" partes de 1 linha (contradiz a fórmula da spec).
- **DT-04: indicador à esquerda do contador, dentro do mesmo grupo no canto superior direito.** Motivo: o contador continua encostado no canto, no lugar de sempre (não se desloca entre slides divididos e não divididos), e o indicador aparece e some à esquerda dele, no mesmo estilo (decisão 2 do Gerente). Descartado: indicador à direita do contador (empurraria o contador para a esquerda só nos slides divididos) e indicador embaixo do contador (ocupa altura junto do título pequeno).
- **DT-05: limite como constante exportada em `domain/splitLines.ts`, passada como parâmetro com valor padrão.** Motivo: "fácil de mudar" (decisão 1) e testável com outros valores sem mexer na constante. Descartado: variável de ambiente do Vite (exigiria mexer no `.env.example`, que os agentes não leem; e o limite não é segredo nem depende de máquina).
- **DT-06: sem mudança no backend, conferida por `git diff`.** O CA 8 é verificado pela bateria do backend passando e por nenhum arquivo de `backend/` no diff da feature.

## Riscos e impactos
- **Indicador e contador parecidos (`1/2` ao lado de `3/4`).** O público pode confundir os dois números. É o formato decidido pelo Gerente; fica no roteiro do Portão 3 para ele conferir na TV. Se confundir, ajustar o texto do indicador é mudança pequena e isolada (só `partLabel` e o teste de tela).
- **Linhas muito largas** continuam dependendo do ajuste de fonte (fora do escopo). Com 8 linhas por slide a fonte tende a crescer, mas uma linha longa pode quebrar em duas e somar altura; se algum hino ainda vazar, vira item em `specs/pendencias.md`.
- **Mais slides por hino**: o operador aperta espaço mais vezes nos hinos afetados; a medição do QA mostra quantos são.
- **O jsdom não mede layout**: a posição do indicador e a fonte confortável só se confirmam no roteiro visual do Portão 3 (lição da 003). O teste de tela cobre só presença/ausência e texto.
- **Medição depende do banco com os 640 hinos importados.** Se o banco local estiver só com o seed (7 e 467), o QA precisa da importação antes.
- **Impacto em outros módulos:** nenhum no backend; no front, só quem consome `Slide` (hoje só `ProjectionScreen`).

## Rastreabilidade
| CA | Onde é atendido | Como será testado |
|---|---|---|
| 1. Hinos 7, 467 e outros sem bloco acima do limite iguais a antes, sem indicador | `splitLines` (uma parte quando cabe), `buildSlides` sem `part` (DT-02), `partLabel` null | testes atuais de `slides.test.ts` sem mudança + asserção de ausência de `part`; teste de tela sem indicador; Portão 3 |
| 2. Hino 638 dividido, nenhuma parte acima do limite, fonte confortável | `splitLines` + `buildSlides`; `useFitText` por slide | `splitLines.test.ts` (16 → 8+8, 17 → 6+6+5, nenhuma parte > limite); QA-01 confirma linhas por bloco do 638; Portão 3 na TV |
| 3. Espaço/seta direita percorrem as partes; seta esquerda volta; limites sem efeito | partes como slides consecutivos; `nextIndex`/`previousIndex` e reducer inalterados | `presentation.test.ts` com fixture longa (ida até o fim, volta até o título, limites); Portão 3 |
| 4. Contador não avança entre partes nem no coro; indicador só nos divididos | `verseNumber` herdado por parte; `counterLabel` inalterado; `partLabel` | `slides.test.ts` (contador e `partLabel` por slide); `ProjectionScreen.test.tsx` |
| 5. Testes da divisão passando; `npm test`, lint e build | FRONT-01..03 | QA-02 roda `npm.cmd test`, `npm.cmd run lint`, `npm.cmd run build` |
| 6. Relatório do QA com blocos/hinos acima de 6, 8 e 10 e lista dos afetados | QA-01 | consultas de contagem no banco (só números) |
| 7. Gerente confere na TV o 638 e mais dois hinos afetados | roteiro visual do Portão 3 (QA-02 prepara, po apresenta) | conferência manual do Gerente |
| 8. Banco, API e importador inalterados; `./mvnw test` passando | DT-06 | QA-02: `.\mvnw -q test` e `git diff --stat` da feature sem `backend/` |

## Perguntas para o po
1. **Documentação (req. 9).** A spec atribui ao po a atualização do `CLAUDE.md` e de `specs/licoes.md` e manda registrar o limite na constituição. Pela lição da 003, o `CLAUDE.md` só é editado pelo po ou a pedido direto dele. O plano coloca isso como DOC-01, feito antes da revisão do architect. Confirme se o po faz a constituição e o `CLAUDE.md` nesse ponto (e as lições no fim, como de costume) ou se pede ao devops em AVULSO.

Nenhuma decisão nova do Gerente além da aprovação do plano. A DT-04 (indicador à **esquerda** do contador) detalha a decisão 2 da spec ("ao lado do contador"); se o Gerente preferir à direita, a mudança é pequena.

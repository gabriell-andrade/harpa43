# Plano técnico — 003 Front React/TypeScript (projeção para telão)

**Status:** Aprovado (Gerente aprovou com a constituição editada só pelo po: a atualização da tabela de stack sai do DEVOPS-02 e o po a faz no fim da feature)

## Resumo da solução
Um app **Vite + React 19 + TypeScript** em `frontend/`, de uma tela só, **sem router, sem Tailwind e sem biblioteca de estado** (DT-01). O código fica em três camadas: `domain/` (funções puras: montar os slides, contador e limites da navegação), `state/` (reducer puro da apresentação) e `api/` (chamada a `/hinos/{numero}` e leitura do `ProblemDetail`). Os componentes visuais (`components/`) e os hooks de navegador (`hooks/`: teclado, tela cheia, ajuste de fonte) só consomem essas camadas. Assim a 006 pode reaproveitar `domain/`, `state/` e `api/` em duas telas sem reescrever nada. Em desenvolvimento o Vite roda na **5143** (`strictPort`) e faz **proxy** de `/hinos` e `/actuator` para o backend (8043): sem CORS e sem URL fixa no código. O backend ganha o **actuator só com `health`**, perde o **front estático**, e o `.\dev` passa a subir banco, backend e front, esperando `/actuator/health` e a porta 5143. Testes com **Vitest + Testing Library** (jsdom) e lint com **ESLint** (mesma combinação de versões do compara-carros), com regras que proíbem `innerHTML`, `dangerouslySetInnerHTML` e `console`.

## Componentes afetados (com caminhos)
```
harpa43/
├── backend/
│   ├── pom.xml                                         (+ spring-boot-starter-actuator)
│   └── src/
│       ├── main/resources/application.properties       (+ management.*: só health; DT-08)
│       ├── main/resources/static/index.html script.js style.css   (removidos, BACK-02)
│       └── test/java/com/adbelem43/harpa/
│           └── ActuatorAndRootTests.java               (novo; Testcontainers, contexto completo + MockMvc)
├── frontend/
│   ├── README.md                                       (atualizado)
│   ├── package.json  package-lock.json                 (novos; lock versionado)
│   ├── index.html                                      (novo: lang pt-BR, título "Harpa 43", #root)
│   ├── vite.config.ts                                  (porta, strictPort, proxy, config do Vitest)
│   ├── tsconfig.json  tsconfig.app.json  tsconfig.node.json   (padrão do scout)
│   ├── eslint.config.js                                (padrão do compara-carros + regras do projeto)
│   └── src/
│       ├── main.tsx                                    (createRoot + StrictMode)
│       ├── App.tsx                                     (compõe tela + barra; usa useHymnPresentation)
│       ├── styles.css                                  (porte fiel do style.css atual)
│       ├── vite-env.d.ts
│       ├── api/
│       │   ├── types.ts                                (contrato da API e ProblemDetail)
│       │   ├── hymnApi.ts                              (fetchHymn + HymnRequestError)
│       │   └── hymnApi.test.ts
│       ├── domain/
│       │   ├── slides.ts                               (buildSlides, counterLabel, nextIndex, previousIndex)
│       │   └── slides.test.ts
│       ├── state/
│       │   ├── presentation.ts                         (reducer puro + tipos de estado/ação)
│       │   └── presentation.test.ts
│       ├── lib/
│       │   ├── fitFontSize.ts                          (algoritmo puro do ajuste de fonte)
│       │   ├── fitFontSize.test.ts
│       │   ├── keyboard.ts                             (isEditableTarget, keyToCommand: puras)
│       │   └── keyboard.test.ts
│       ├── hooks/
│       │   ├── useHymnPresentation.ts                  (reducer + api; search/next/previous)
│       │   ├── useSlideKeyboard.ts                     (listener de teclado, um só, com cleanup)
│       │   ├── useFullscreen.ts                        (estado + toggle; um listener, com cleanup)
│       │   ├── useFitText.ts                           (aplica fitFontSize; resize e fullscreenchange)
│       │   └── *.test.ts(x)
│       ├── components/
│       │   ├── ProjectionScreen.tsx                    (slide atual, título pequeno, contador)
│       │   ├── ControlBar.tsx                          (tela cheia, form número + Buscar, mensagem)
│       │   └── *.test.tsx
│       ├── App.test.tsx                                (fluxos ponta a ponta com fetch simulado)
│       └── test/
│           ├── setup.ts                                (jest-dom + cleanup, como no scout)
│           └── fixtures.ts                             (hinos 7 e 467 na ordem de exibição, iguais à V3)
├── scripts/common.ps1  dev.ps1  dev-stop.ps1  dev-logs.ps1   (alterados, DEVOPS-01)
├── .env.example                                        (+ FRONTEND_PORT=5143)
├── .gitignore                                          (+ node_modules/, frontend/dist/, *.tsbuildinfo)
├── CLAUDE.md                                           (estado atual e comandos do front)
└── specs/00-constituicao.md                            (tabela de stack: front e testes do front "existe")
```

## Modelo de dados
Sem mudança. Nenhuma migration nesta feature.

## Contratos de API
Nenhum contrato de negócio novo. O front consome o que a 002 entregou:

### `GET /hinos/{numero}` (consumido)
- **200** `{ "numero": 7, "titulo": "Cristo Cura Sim!", "blocos": [{ "tipo": "ESTROFE" | "CORO", "linhas": ["..."] }] }`, blocos na ordem de exibição.
- **404 / 400** `application/problem+json`: `{ "type", "title", "status", "detail", "instance" }`. O front mostra o `detail`.
- Sem autenticação.

### `GET /actuator/health` (novo no backend)
- **200** `{ "status": "UP" }` (sem detalhes: `show-details` fica no padrão `never`). **503** `{ "status": "DOWN" }` se o banco cair.
- Nenhum outro endpoint do actuator exposto: `/actuator/info`, `/actuator/env`, `/actuator/beans` etc. → **404** (`ProblemDetail` pelo handler existente; nunca 500). A página de descoberta `/actuator` também é desligada (DT-08) e responde 404.
- Sem autenticação (ambiente local; o endpoint não expõe detalhes).

### `GET /` e arquivos estáticos (removidos)
- `GET /`, `/index.html`, `/script.js`, `/style.css` na 8043 → **404** em `ProblemDetail` (o handler já preserva o status dos erros do Spring, lição da 002). A tela passa a ser só `http://localhost:5143`.

### Tipos do contrato no front (`api/types.ts`)
```ts
export type TipoBloco = 'ESTROFE' | 'CORO'
export interface BlocoResponse { tipo: TipoBloco; linhas: string[] }
export interface HinoResponse { numero: number; titulo: string; blocos: BlocoResponse[] }
export interface ProblemDetail { type?: string; title?: string; status?: number; detail?: string; instance?: string }
```
Os nomes do contrato ficam em português, como na API (DT-09 da 002); o resto do código do front em inglês.

### `api/hymnApi.ts`
- `fetchHymn(input: string, signal?: AbortSignal): Promise<HinoResponse>` — recebe o texto do campo já aparado; chama `fetch('/hinos/' + encodeURIComponent(input))` (caminho relativo: o proxy resolve em dev). **Não valida se é número**: `abc`, `0`, `7.5` vão para a API, que devolve o 400 com a mensagem certa (o CA pede a mensagem da API para `abc`).
- `HymnRequestError extends Error` com `status?: number`; `message` = texto a mostrar ao operador.
- Regras do erro:
  | Situação | Mensagem |
  |---|---|
  | `!res.ok` e corpo JSON com `detail` (string não vazia) | o `detail` da API |
  | `!res.ok` sem JSON ou sem `detail` (ex.: 502 do proxy com backend parado) | `Não foi possível buscar o hino (erro {status}).` |
  | `fetch` rejeitou (rede) | `Não foi possível falar com o servidor.` |
  | 200 com corpo fora do formato (sem `numero`/`titulo` ou `blocos` não é array) | `Resposta inesperada do servidor.` |
  | `AbortError` | propagado; o hook ignora (busca substituída por outra) |
- Campo vazio (ou só espaços) **não chega aqui**: o hook responde `Digite o número do hino.` sem chamar a API.

## Front-end

### Estrutura e responsabilidades (requisito 7, pensando na 006)
- `domain/` e `state/`: TypeScript puro, sem React e sem DOM. Na 006, as duas telas (operador e projeção) vão compartilhar o mesmo estado; o reducer já é serializável (só dados), então pode ser sincronizado entre janelas (ex.: `BroadcastChannel`) sem mudança.
- `api/`: só `fetch`; nada de React.
- `hooks/`: ligam navegador e React (teclado, tela cheia, medição de layout, busca).
- `components/`: só apresentação; recebem dados e callbacks por props. `ProjectionScreen` não conhece a barra nem a API (na 006 vira a tela de projeção sozinha); `ControlBar` não conhece slides (vira parte da tela do operador).
- `App.tsx`: única peça que junta tudo.

### Funções puras de slides (`domain/slides.ts`)
```ts
export type Slide =
  | { kind: 'title'; text: string }                                  // "7 - Cristo Cura Sim!"
  | { kind: 'verse' | 'chorus'; lines: string[]; verseNumber: number } // verseNumber = última estrofe vista (0 = nenhuma ainda)

export interface SlideDeck {
  header: string          // "7 - Cristo Cura Sim!" (título pequeno do topo e texto do slide de título)
  slides: Slide[]         // slides[0] é sempre o título
  totalVerses: number     // quantidade de blocos ESTROFE
}

export function buildSlides(hymn: HinoResponse): SlideDeck
export function counterLabel(deck: SlideDeck, index: number): string | null // null no título; "X/N" nos blocos
export function nextIndex(index: number, length: number): number           // min(index + 1, length - 1)
export function previousIndex(index: number): number                        // max(index - 1, 0)
```
- O título é `número - título`, como hoje (o slide de título atual mostra `7 - Cristo Cura Sim!`).
- `buildSlides` não altera o objeto recebido e não repete coro (a repetição já vem nos dados, DT-02 da 002).
- `counterLabel` devolve `null` no slide de título e quando `verseNumber` é 0 (coro antes da primeira estrofe, caso que não existe nos dados de hoje; DT-06).

**Casos de teste (`slides.test.ts`):**
| Caso | Entrada | Esperado |
|---|---|---|
| Coro depois de cada estrofe (hino 7 e 467 do `fixtures.ts`) | E1, C, E2, C, E3, C, E4, C | 9 slides; tipos `title, verse, chorus, verse, ...`; contadores `null, 1/4, 1/4, 2/4, 2/4, 3/4, 3/4, 4/4, 4/4`; linhas iguais às da V3 |
| Sem coro | E1, E2, E3 | 4 slides; contadores `null, 1/3, 2/3, 3/3` |
| Vários coros diferentes | E1, Coro A, E2, Coro B | cada coro com as suas linhas; contadores `null, 1/2, 1/2, 2/2, 2/2` |
| Coro antes da primeira estrofe | C, E1, E2 | contadores `null, null, 1/2, 2/2` |
| Hino sem blocos | `blocos: []` | 1 slide (título), `totalVerses` 0, sem exceção |
| Cabeçalho | numero 467, titulo X | `header` = `467 - X` |
| Imutabilidade | hino congelado (`Object.freeze` profundo) | não lança |
| Limites | `nextIndex(8, 9)` = 8; `nextIndex(0, 9)` = 1; `nextIndex(0, 1)` = 0; `previousIndex(0)` = 0; `previousIndex(3)` = 2 | — |

### Estado (`state/presentation.ts`)
```ts
interface PresentationState { deck: SlideDeck | null; index: number; loading: boolean; message: string | null }
type PresentationAction =
  | { type: 'searchStarted' }
  | { type: 'hymnLoaded'; hymn: HinoResponse }
  | { type: 'searchFailed'; message: string }
  | { type: 'next' } | { type: 'previous' }
export function presentationReducer(state, action): PresentationState
export const initialPresentationState: PresentationState
```
- `searchStarted`: `loading = true`, mantém deck, índice e mensagem anterior até a resposta.
- `hymnLoaded`: novo deck, `index = 0`, `message = null`, `loading = false`.
- `searchFailed`: **mantém deck e índice** (o hino projetado continua), grava a mensagem, `loading = false`.
- `next`/`previous`: usam `nextIndex`/`previousIndex`; sem deck, nada muda.
- Testes: cada ação acima, incluindo "falha mantém o hino e o slide atual", "next no último não passa", "previous no primeiro não passa", "next sem hino não quebra".

### `hooks/useHymnPresentation.ts`
`useReducer(presentationReducer)` + `search(rawInput: string): Promise<boolean>` (true = sucesso), `next()`, `previous()`. Campo vazio → `searchFailed('Digite o número do hino.')` sem `fetch`. Cada busca cria um `AbortController` e aborta a anterior (duas buscas rápidas: vale a última). Sem `console.*`.

### Teclado (`lib/keyboard.ts` + `hooks/useSlideKeyboard.ts`)
- `isEditableTarget(target: EventTarget | null): boolean` — verdadeiro para `input`, `textarea`, `select` e `contentEditable`.
- `keyToCommand(e: { key; ctrlKey; altKey; metaKey }): 'next' | 'previous' | null` — `' '`, `'Spacebar'`, `'ArrowRight'` → next; `'ArrowLeft'` → previous; com Ctrl/Alt/Meta → `null` (não rouba atalhos do navegador, como Alt+←).
- O hook registra **um** `keydown` no `document` num `useEffect` com cleanup. Alvo editável → ignora (o operador digita normalmente). Comando reconhecido → `preventDefault()` (evita rolagem e evita que o Espaço "clique" num botão focado, como o de tela cheia) e chama next/previous. Sem hino carregado → ignora.
- **Enter busca:** o campo e o botão ficam num `<form onSubmit>` (botão `type="submit"`); Enter no campo dispara a busca nativamente.
- **Blur após sucesso:** quando `search` resolve `true`, `ControlBar` chama `blur()` no elemento focado (campo ou botão Buscar). Após erro o foco **fica** no campo, para corrigir o número.
- Botão de tela cheia: após o clique, `blur()` no botão (o Espaço seguinte navega, não alterna a tela cheia).

### Tela cheia (`hooks/useFullscreen.ts`)
`{ isFullscreen, toggle }`. Um listener de `fullscreenchange` registrado **uma vez** no `useEffect` (com cleanup), corrigindo o bug de um listener por clique. `toggle` usa `document.documentElement.requestFullscreen()` / `document.exitFullscreen()` com `.catch(() => {})` (o navegador pode recusar), e não procura elementos por id. O botão mantém o ícone `⛶` e ganha `aria-label` ("Entrar em tela cheia" / "Sair da tela cheia").

### Ajuste de fonte (`lib/fitFontSize.ts` + `hooks/useFitText.ts`)
```ts
export interface FitOptions { max: number; min: number; step: number; fits: (size: number) => boolean }
export function fitFontSize(o: FitOptions): number
```
- Percorre `max, max - step, max - 2·step, ...` (calculado como `max - i·step`, sem acumular erro de ponto flutuante) e devolve o primeiro tamanho em que `fits(size)` é verdadeiro; se nenhum couber, devolve `min`. Nunca devolve menos que `min`.
- Parâmetros (mantêm a tela atual; DT-05): **blocos** `max 15`, `step 0.2`, `min 2` (em `vw`), `fits` = `el.scrollHeight <= el.clientHeight`; **título** `max 10`, `step 0.3`, `min 2`, `fits` = `el.scrollWidth <= el.clientWidth`, com a linha do título em `white-space: nowrap` (uma linha só, ajustada à largura).
- `useFitText(ref, mode: 'block' | 'title', contentKey)`: em `useLayoutEffect` (antes de pintar, sem piscar), aplica o tamanho em `el.style.fontSize` diretamente (imperativo, sem `setState`, para não gerar loop de render). Recalcula quando muda `contentKey` (hino + índice do slide), em `resize` da janela e em `fullscreenchange` do documento, agrupando em um `requestAnimationFrame`. Listeners removidos no cleanup.

**O que dá para testar sem layout real (jsdom não mede: `scrollHeight`, `clientHeight` etc. valem 0):**
- `fitFontSize.test.ts` (unitário puro, com `fits` falso): cabe no máximo → `max`; nunca cabe → `min`; cabe a partir de 7,3 → primeiro valor da sequência ≤ 7,3 (`7.2` com passo 0,2); passo do título (0,3); resultado nunca < `min`; sem acúmulo de erro (resultado exato com 2 casas).
- `useFitText.test.tsx`: simula a medição definindo `scrollHeight`/`clientHeight` (getters via `Object.defineProperty` no elemento) em função do `style.fontSize` atual; confere que o hook aplica o tamanho esperado, que **recalcula** após `window.dispatchEvent(new Event('resize'))` e após `document.dispatchEvent(new Event('fullscreenchange'))` (mudando o "tamanho da tela" simulado entre um e outro), e que o unmount remove os listeners. `requestAnimationFrame` com fake timers do Vitest.
- **Validação visual (fora do jsdom):** texto realmente cabendo, título em uma linha, comportamento ao redimensionar e na tela cheia da TV. Fica para o Gerente no portão 3, com roteiro escrito pelo QA (hinos 7 e 467, janela estreita/larga, F11/botão de tela cheia). O QA confere ao vivo o que dá por terminal (tela responde na 5143, proxy, API), mas não enxerga a tela.

### Componentes
- **`ProjectionScreen`** (props: `deck`, `index`): fundo preto, texto branco em negrito, centralizado (CSS portado do `style.css`). Slide de título: só o texto grande em uma linha, sem título pequeno e sem contador. Slides de bloco: título pequeno `número - título` no topo (opacidade 0,7), contador `X/N` no canto superior direito, linhas como elementos de texto (`{line}` no JSX; nunca HTML). `key` por linha = índice (linhas podem repetir).
- **`ControlBar`** (props: `onSearch(input): Promise<boolean>`, `loading`, `message`, `isFullscreen`, `onToggleFullscreen`): barra inferior com **opacidade 0,15**, que vai para 1 em `:hover` **e em `:focus-within`** (quem navega por teclado vê a barra e a mensagem enquanto o foco está nela). Foco visível (`:focus-visible` com contorno branco). Campo `type="text"` com `inputMode="numeric"`, `placeholder="Número do Hino"`, `aria-label="Número do hino"` (texto livre: `abc` precisa chegar à API). Botão Buscar `disabled` enquanto `loading`.
- **Mensagem de erro discreta:** um `<span role="status" aria-live="polite">` na própria barra, ao lado da busca, fonte pequena (~14px), sem cor de alarme, sem `alert` e sem sobrepor a letra. Some na próxima busca bem-sucedida. Como o foco continua no campo após erro, a barra fica opaca e a mensagem visível para o operador; a TV continua mostrando o hino anterior.
- **Estados:** *vazio* (nenhum hino ainda): tela preta só com a barra, como hoje. *Carregando*: o slide atual continua; botão Buscar desabilitado (sem spinner, para não aparecer nada no telão). *Erro*: mensagem na barra, hino anterior mantido. *Sucesso*: slide de título do hino novo, foco fora do campo.

### Testes de componente (`App.test.tsx`, `ControlBar.test.tsx`, hooks), com `fetch` simulado (`vi.stubGlobal`) e `@testing-library/user-event`
1. Digita `7` + Enter → slide de título `7 - Cristo Cura Sim!`, sem título pequeno e sem contador; foco fora do campo.
2. Espaço → 1ª estrofe com contador `1/4` e título pequeno; → (seta direita) → coro com `1/4`; ← volta; no último slide, Espaço não avança; no título, ← não volta.
3. Com o foco no campo, Espaço e setas não trocam de slide e o espaço aparece no campo.
4. Clique em Buscar (sem Enter) também busca; foco sai do botão após sucesso.
5. `9999` → 404 com `detail` → mensagem na barra (`role="status"`), hino anterior e slide atual mantidos, `window.alert` não chamado (spy). `abc` → 400 com `detail` → idem.
6. Campo vazio → `Digite o número do hino.` e `fetch` não chamado.
7. Linha com `<b>x</b>` aparece como texto literal (nenhum `<b>` no DOM).
8. Tela cheia: com `requestFullscreen`/`exitFullscreen` simulados (jsdom não tem), três cliques registram **um** listener de `fullscreenchange` (spy em `document.addEventListener`); Espaço com o botão focado navega e não alterna a tela cheia.
9. `hymnApi.test.ts`: 200 válido; 404/400 com `detail`; 502 sem JSON → mensagem com status; rede falha; corpo inválido; `encodeURIComponent` (`'7/1'` → `/hinos/7%2F1`).
10. `keyboard.test.ts`: `isEditableTarget` (input, textarea, select, contentEditable = true; button, body, null = false) e `keyToCommand` (incluindo modificadores).

### Configuração do projeto front
- **Versões** (as mesmas que já rodam no Node 26.14 nos irmãos; DT-03): `react` e `react-dom` `^19.3.1`; dev: `vite ^8.4.0`, `@vitejs/plugin-react ^6.3.0`, `typescript ~5.9.3`, `vitest ^5.1.2`, `jsdom ^31.0.1`, `@testing-library/react ^16.3.3`, `@testing-library/dom ^10.4.2` (peer obrigatório), `@testing-library/user-event ^14.6.14`, `@testing-library/jest-dom ^8.0.0`, `eslint ^10.17.0`, `@eslint/js ^10.0.1`, `typescript-eslint ^8.76.0`, `eslint-plugin-react-hooks ^7.1.1`, `@types/react ^19.3.0`, `@types/react-dom ^19.3.0`, `@types/node ^26`. Sem outras dependências de runtime. `package-lock.json` versionado.
- **Scripts** (`package.json`, `"type": "module"`, `"private": true`): `"dev": "vite"`, `"build": "tsc -b && vite build"`, `"test": "vitest run"` (**nunca** `vitest` puro, que fica em modo watch e prende o terminal), `"lint": "eslint ."`. Sem `test:watch` documentado para agentes.
- **`vite.config.ts`** (com `/// <reference types="vitest/config" />`, padrão do scout):
  - Lê `FRONTEND_PORT` e `BACKEND_PORT` de `process.env` (o `.\dev` já carrega o `.env`) e, como reserva para quem roda `npm run dev` direto, do `.env` da raiz via `loadEnv(mode, '..', ['FRONTEND_PORT', 'BACKEND_PORT'])` (só essas duas chaves; nada vai para o código do navegador, que continua com `envDir` padrão e prefixo `VITE_`). Padrões 5143 e 8043. DT-04.
  - `server: { port, strictPort: true, proxy: { '/hinos': target, '/actuator': target } }` com `target = 'http://127.0.0.1:' + backendPort`. `strictPort` faz o Vite **falhar** se a porta estiver ocupada, em vez de pular para 5144 (o script esperaria a porta errada).
  - `test: { environment: 'jsdom', setupFiles: ['./src/test/setup.ts'], include: ['src/**/*.test.{ts,tsx}'] }`.
- **`eslint.config.js`** (padrão do compara-carros): `ignores: ['dist', 'node_modules']`, `js.configs.recommended`, `tseslint.configs.recommended`, `react-hooks` (`rules-of-hooks: error`, `exhaustive-deps: warn`), mais as regras do projeto, todas `error`:
  - `no-console` (requisito 5: sem `console.log`);
  - `no-restricted-syntax` para `JSXAttribute[name.name='dangerouslySetInnerHTML']`, `MemberExpression[property.name=/^(innerHTML|outerHTML)$/]` e `CallExpression[callee.property.name='insertAdjacentHTML']` (requisito 3, princípio 4). Assim o CA "sem innerHTML" é garantido pelo `npm run lint`, além do `git grep` do QA.
- **tsconfig** igual ao do scout (`strict` implícito pelo template + `noUnusedLocals`, `noUnusedParameters`, `erasableSyntaxOnly`, `verbatimModuleSyntax`, `jsx: react-jsx`), com `"strict": true` explícito e `types: ["vite/client", "vitest/globals"]` só se usar globals (preferir `import { describe, it, expect } from 'vitest'`, sem globals).
- `index.html` sem favicon do template do Vite (a tela atual não tem); `lang="pt-BR"`, `<title>Harpa 43</title>`.

## Back-end
- **Actuator (BACK-01):** `spring-boot-starter-actuator` no `pom.xml` (versão pelo parent). `application.properties`:
  ```
  management.endpoints.web.exposure.include=health
  management.endpoints.web.discovery.enabled=false
  ```
  O health inclui o check do banco (padrão), então `UP` significa backend e banco no ar, que é o que o `.\dev` quer saber.
- **Remoção do estático (BACK-02):** `git rm` de `index.html`, `script.js` e `style.css` em `backend/src/main/resources/static` (a pasta some). Nenhum controller ou configuração serve a raiz; nada mais a mudar. Hoje nenhum teste do backend depende do estático (conferido: nenhum teste chama `/` ou os arquivos).
- **Teste novo `ActuatorAndRootTests`** (`@SpringBootTest` + `@AutoConfigureMockMvc` + `@Import(TestcontainersConfiguration.class)`, padrão do `HymnApiIntegrationTests`): `/actuator/health` → 200 e `$.status = "UP"`; `/actuator`, `/actuator/info`, `/actuator/env`, `/actuator/beans` → 404 (e não 500); `/`, `/index.html`, `/script.js` → 404 (adicionados no BACK-02). O backend confere o pacote do `@AutoConfigureMockMvc` no Boot 4 como já foi feito na 002.

## Scripts de ambiente (DEVOPS-01)
Mantém o padrão da 001 (`scripts/*.ps1` ASCII, atalhos `.cmd`, `Test-OwnedByProject`, nada de terceiros encerrado).

**`.env.example`:** + `FRONTEND_PORT=5143`.

**`scripts/dev.ps1`:**
1. Resolve `FRONTEND_PORT` (5143) junto com as outras portas.
2. **Checa as portas antes de subir qualquer coisa** (lição do QA na 001): backend (como hoje) e front. Front ocupado: dono `node` deste projeto (`Test-OwnedByProject`; a linha de comando do Vite contém `...\harpa43\frontend\`) → "front já está rodando", pula; dono alheio → "A porta 5143 (front) está ocupada por: X. Libere a porta ou mude FRONTEND_PORT no .env. Nada foi encerrado." e `exit 1`.
3. Banco: igual a hoje.
4. Backend: igual a hoje, mas a espera final troca `GET /` por `GET /actuator/health` = 200 (até 60 s). Falhou → últimas 20 linhas do `backend.log` e `exit 1`.
5. **Dependências do front:** se `frontend\node_modules` não existe, ou `frontend\package-lock.json` é mais novo que `frontend\node_modules\.package-lock.json` → `npm.cmd ci` em **primeiro plano** (termina sozinho), saída em `.dev\npm-install.log`; falhou → últimas linhas do log e `exit 1`. Usar `npm.cmd` (não o `npm.ps1`, que depende da política de execução).
6. **Front:** `Start-Process cmd.exe "/c npm.cmd run dev > ""<raiz>\.dev\frontend.log"" 2>&1"` em `frontend\`, `-WindowStyle Hidden -PassThru` (desacoplado, como o backend: o script devolve o controle na hora). Grava `frontend=<PID>`.
7. **`.dev/pids` por chave:** hoje o script usa `Set-Content` com `backend=` e apagaria o PID do outro serviço quando um deles já estava rodando. Passa a atualizar só a chave do serviço que foi iniciado (lê, troca/acrescenta a linha, grava).
8. Espera `Wait-Port FRONTEND_PORT 90` e depois `GET http://localhost:<front>/actuator/health` = 200 (prova que o Vite subiu **e** que o proxy chega ao backend). Timeout → últimas 20 linhas do `frontend.log` e `exit 1` (banco e backend ficam no ar, como hoje).
9. Mostra: `App: http://localhost:5143`, `API: http://localhost:8043`, `Saude: http://localhost:8043/actuator/health`, `Banco: localhost:5443`, `Logs: .\dev-logs [front|db]   Parar: .\dev-stop`. Abre o navegador na **5143**, salvo `-NoBrowser`.

**`scripts/dev-stop.ps1`:** o laço de `.dev/pids` já é genérico (encerra a árvore `cmd → npm → node` com `taskkill /T` só se for deste projeto). Acrescenta a varredura da `FRONTEND_PORT`: encerra só `node` deste projeto; dono alheio → "mantido". Banco como hoje (`compose stop`, nunca `down -v`).

**`scripts/dev-logs.ps1`:** `.\dev-logs front` → `Get-Content .dev\frontend.log -Tail 50 -Wait`; `back` (padrão) e `db` como hoje. Sem log → "rode .\dev primeiro".

**`.gitignore`** (no FRONT-01, antes do primeiro `npm install` ser commitado): `node_modules/`, `frontend/dist/`, `*.tsbuildinfo`. (O `/dist/` atual é ancorado na raiz e não cobre `frontend/dist`.)

## Decisões técnicas
- **DT-01: tela única sem React Router, sem Tailwind e sem lib de estado** — é uma tela; o CSS atual (~120 linhas) é portado quase literal para `styles.css`, o que garante "a mesma tela". `useReducer` + funções puras cobrem o estado. Descartados: React Router / framework mode (compara-carros: SSR e rotas sem uso aqui; a 006 pode adicionar rotas quando existir a segunda tela), Tailwind (reescrever o CSS em classes sem ganho e com risco de mudar o visual), Zustand/Redux (estado pequeno).
- **DT-02: Vite + plugin React em SPA (modelo do scout)**, não `react-router dev` (compara-carros) — gera um `dist/` estático simples, que serve para qualquer forma de publicação que a feature futura escolher.
- **DT-03: versões dos irmãos; TypeScript 5.9 + ESLint** — `typescript ~5.9.3` com `typescript-eslint ^8.76` é a combinação que já roda no compara-carros. Descartados: TypeScript 7 + oxlint (scout): o oxlint não tem regra pronta equivalente ao `no-restricted-syntax` que usamos para barrar `innerHTML`/`dangerouslySetInnerHTML`, e o pedido é ESLint.
- **DT-04: proxy do Vite e portas por variável** — o front chama caminhos relativos (`/hinos/...`); o Vite encaminha `/hinos` e `/actuator` ao backend. Sem CORS no backend e sem URL no código. Portas lidas de `process.env` com reserva no `.env` da raiz (só `FRONTEND_PORT` e `BACKEND_PORT`), `strictPort` ligado. O proxy de `/actuator` serve para o `.\dev` provar que front → backend funciona. Descartados: CORS no Spring + `VITE_API_URL` (URL no bundle, configuração extra no backend).
- **DT-05: ajuste de fonte linear, com os mesmos números de hoje** (15→2 vw em passos de 0,2 nos blocos; 10→2 vw em passos de 0,3 no título) — preserva o tamanho final que o operador já conhece; o custo (até ~65 medições por troca de slide) é desprezível. Algoritmo puro separado da medição, para testar sem layout. Descartada: busca binária (menos medições, mas tamanhos finais diferentes dos atuais e não monotônica com quebra de linha).
- **DT-06: contador oculto quando nenhuma estrofe foi vista** (coro antes da 1ª estrofe) — o código atual mostraria `0/N`, que confunde; o caso não existe nos hinos 7 e 467, então a tela atual não muda. Hino sem estrofe nenhuma: contador oculto em todos os slides.
- **DT-07: validação mínima no cliente** — só campo vazio é barrado no front (requisito 6). Qualquer outro texto vai para a API, que é a fonte da mensagem (`abc` → 400 com `detail`). Campo `type="text"` + `inputMode="numeric"`: `type="number"` impediria digitar `abc` e mudaria o comportamento atual.
- **DT-08: actuator só com `health` e sem página de descoberta** — `exposure.include=health` (padrão da 001/irmãos) e `discovery.enabled=false`, para que `/actuator` também dê 404 e o CA "nenhum outro endpoint exposto" fique sem ambiguidade. `show-details` no padrão (`never`).
- **DT-09: ordem com a tela antiga viva até o React funcionar** — actuator e scripts antes, remoção do estático por último (requisito 8): nenhum commit intermediário deixa o `.\dev` quebrado (o script só deixa de esperar `GET /` quando o actuator já existe).
- **DT-10: `.dev/pids` atualizado por chave e `npm ci` condicionado ao lockfile** — evita perder o PID de um serviço já rodando e reinstala as dependências quando o `package-lock.json` muda, sem rodar `npm` à toa a cada `.\dev`. Descartado: só checar `node_modules` (irmãos): fica desatualizado depois de um `git pull` com dependência nova.

## Riscos e impactos
- **Processos que não terminam:** `npm run dev` e `vitest` (sem `run`) prendem o terminal do agente. Mitigação: `npm test` = `vitest run`; o front só sobe pelo `.\dev` (desacoplado com `Start-Process`, PID gravado); o CLAUDE.md marca `npm run dev` como "não rodar pelo terminal do agente". Agentes rodam `npm ci`, `npm test`, `npm run lint` e `npm run build`, que terminam; saída em `.dev/`. Os agentes do time devem seguir isso à risca (instrução global).
- **Windows / PowerShell:** `npm` em PowerShell pode cair no `npm.ps1` e na política de execução → scripts usam `npm.cmd`; agentes chamam `.\dev` via `powershell -Command` (lição da 001). O Vite pode escutar só em `::1`; o `Test-Port` atual já testa IPv4 e IPv6.
- **Node 26:** é a versão da máquina e a mesma em que os irmãos já rodam Vite 8/Vitest 5; risco baixo. Se aparecer incompatibilidade, o frontend registra e volta ao scrum-master antes de trocar versões.
- **Validação do ajuste de fonte e da tela cheia:** jsdom não mede layout nem tem Fullscreen API; os testes cobrem o algoritmo, os gatilhos e os listeners, mas "cabe na tela" e "fica bonito na TV" só o Gerente confirma no portão 3 (roteiro do QA na entrega).
- **Mudança de hábito:** `http://localhost:8043` deixa de mostrar a tela (passa a dar 404); a tela é `http://localhost:5143`. Até a feature de publicação, o app só roda com Node + Vite (decisão 1 do Gerente).
- **Mensagem com a barra a 15%:** após erro, o foco fica no campo e `:focus-within` deixa a barra opaca; se o operador clicar fora, a mensagem volta a ficar discreta (intencional: não aparece no telão).
- **StrictMode** executa efeitos duas vezes em dev: todos os hooks precisam de cleanup (coberto pelos testes de listener).
- **Pendência no Git:** o `.gitattributes` aparece apagado no working tree (não commitado) e `specs/features/002-modelo-hino-api/entrega.md` modificado. Ver pergunta 1.

## Divisão de tarefas e ordem
1. **BACK-01** — actuator (`pom.xml`, `application.properties`) + `ActuatorAndRootTests` (parte do actuator). `./mvnw test` verde.
2. **FRONT-01** — esqueleto do `frontend/`: `package.json` + lock, configs (Vite com proxy/porta/strictPort, tsconfig, ESLint com as regras do projeto), `index.html`, `main.tsx`, `App.tsx` mínimo, `test/setup.ts`, um teste de fumaça; `.gitignore`. Validar `npm ci`, `npm test`, `npm run lint`, `npm run build`. (Pode correr em paralelo ao BACK-01.)
3. **DEVOPS-01** — scripts (`dev.ps1`, `dev-stop.ps1`, `dev-logs.ps1`, `common.ps1` se precisar), `.env.example`. Validar `.\dev -NoBrowser` duas vezes seguidas (lição da 001), `.\dev-logs front`, `.\dev-stop`, e porta 5143 ocupada por processo alheio.
4. **FRONT-02** — `api/` (tipos + `hymnApi`), `domain/slides`, `state/presentation`, `test/fixtures.ts` (7 e 467 copiados da V3), com os testes listados. Sem tela ainda.
5. **FRONT-03** — `lib/` (fitFontSize, keyboard), hooks, `ProjectionScreen`, `ControlBar`, `styles.css`, `App.tsx` final e `App.test.tsx`. `npm test`, `lint`, `build` verdes.
6. **BACK-02** — remove `backend/src/main/resources/static/*` e completa `ActuatorAndRootTests` (`/`, `/index.html`, `/script.js` → 404). `./mvnw test` verde. Só depois do FRONT-03.
7. **QA-01** — CAs na prática (tabela abaixo) e roteiro de validação visual para o Gerente.
8. **DEVOPS-02** — `CLAUDE.md` (estado atual; tabela de comandos do front testados, sem `[CONFIRMAR]`; `npm run dev` só via `.\dev`; porta 5143 ativa; lint do backend segue `[CONFIRMAR]`), `frontend/README.md` (como rodar e estrutura de pastas) e tabela de stack da constituição (front e testes do front: "existe"; Vitest + Testing Library + ESLint).

Dependências: (1 ∥ 2) → 3 → 4 → 5 → 6 → 7 → 8.

## Rastreabilidade
| CA | Onde é atendido | Como será testado |
|---|---|---|
| `.\dev` sobe tudo, tela em http://localhost:5143; 7 e 467 com título, estrofes, coros, ordem e contador de hoje | DEVOPS-01, FRONT-02 (`buildSlides`, `counterLabel`), FRONT-03 | `slides.test.ts` com `fixtures.ts` (9 slides, contadores `null, 1/4, 1/4, ..., 4/4, 4/4`); `App.test.tsx` (fluxos 1 e 2); QA-01: `.\dev -NoBrowser`, `GET :5143/` 200, `GET :5143/hinos/7` e `/467` pelo proxy iguais às fixtures; Gerente percorre a tela |
| Enter busca; depois de buscar Espaço/setas navegam; com foco no campo não trocam | FRONT-03 (form, `useSlideKeyboard`, `isEditableTarget`, blur após sucesso) | `keyboard.test.ts`; `App.test.tsx` (fluxos 1 a 4, 8); Gerente no portão 3 |
| Fonte se ajusta ao redimensionar e ao entrar/sair da tela cheia, sem texto fora da tela | FRONT-03 (`fitFontSize`, `useFitText`, `useFullscreen`) | `fitFontSize.test.ts`, `useFitText.test.tsx` (resize e fullscreenchange simulados), `useFullscreen` (um listener); **visual pelo Gerente** com roteiro do QA |
| 9999 e `abc` mostram a mensagem da API na barra, sem `alert`, hino anterior na tela | FRONT-02 (`hymnApi`, reducer `searchFailed`), FRONT-03 (`ControlBar`) | `hymnApi.test.ts`, `presentation.test.ts`, `App.test.tsx` (fluxos 5 e 6, spy em `alert`); QA-01: `curl :5143/hinos/9999` e `/abc` pelo proxy com `detail` |
| Testes de slides e contador (coro após cada estrofe, sem coro, vários coros, limites); `npm test`, `npm run lint`, `npm run build` passam | FRONT-02, FRONT-01/03 | `slides.test.ts` e `presentation.test.ts`; QA-01 roda os três comandos com saída em `.dev/` |
| Sem `dangerouslySetInnerHTML` nem `innerHTML` no front | FRONT-01 (regra ESLint), FRONT-03 | `npm run lint` (regra `no-restricted-syntax`); `App.test.tsx` fluxo 7; QA-01: `git grep -n -E "innerHTML\|dangerouslySetInnerHTML" -- frontend/src` vazio |
| `/actuator/health` = `UP`; nenhum outro endpoint do actuator exposto | BACK-01 (DT-08) | `ActuatorAndRootTests`; QA-01: `curl :8043/actuator/health`, `/actuator`, `/actuator/env`, `/actuator/info` (404) |
| `.\dev-stop` para front, backend e banco; `.\dev` de novo mantém os hinos | DEVOPS-01 | QA-01: `.\dev-stop` → portas 5143/8043 livres e `db` parado → `.\dev -NoBrowser` → `GET :5143/hinos/7` 200 |
| Estáticos antigos não existem e `./mvnw test` passa | BACK-02 | `ActuatorAndRootTests` (`/` 404); QA-01: `git ls-files backend/src/main/resources/static` vazio; bateria completa do scrum-master |
| Porta 5143 ocupada por outro processo: mensagem clara e ninguém encerrado | DEVOPS-01 (checagem antes do banco, `Test-OwnedByProject`, `strictPort`) | QA-01: ocupar a 5143 com um listener temporário alheio (encerrado pelo próprio QA ao final), rodar `.\dev` e `.\dev-stop`, conferir mensagem, banco **não** iniciado e o listener vivo |

## Perguntas para o po
1. **Pendências no Git antes da execução:** o working tree tem o `.gitattributes` **apagado** (não commitado; ele define `eol=lf` do `mvnw` e `eol=crlf` dos `.ps1`/`.cmd`) e o `entrega.md` da 002 modificado. Parece acidental no `.gitattributes`. Recomendação: o devops restaura o `.gitattributes` e commita a `entrega.md` antes do BACK-01, para que nada disso entre misturado nos commits da 003. O Gerente confirma?
2. **Constituição:** o DEVOPS-02 atualiza a tabela de stack (front e testes do front passam a "existe", com ESLint). É só registro do que esta feature entrega; se o Gerente preferir que a constituição seja editada só pelo po, a linha sai do DEVOPS-02.

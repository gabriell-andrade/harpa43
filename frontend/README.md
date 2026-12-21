# Frontend — projeção de hinos

Tela única, em React 19 + TypeScript (Vite), para o operador projetar a letra dos hinos no telão. Porta de desenvolvimento: **5143** (o Vite usa `strictPort`). As chamadas a `/hinos` e `/actuator` passam pelo proxy do Vite para o backend (porta 8043).

## Como rodar
- Servidor de desenvolvimento: **só pelo `.\dev`** na raiz do projeto (sobe banco, backend e front). Não rode `npm run dev` pelo terminal de uma sessão de agente: o processo não termina.
- Instalar dependências: `npm.cmd ci` (o `.\dev` já faz quando o lockfile muda).
- Testes: `npm.cmd test` (`vitest run`). Lint: `npm.cmd run lint`. Build: `npm.cmd run build`.
- Logs do front: `.\dev-logs front`.

## Teclado
Espaço e seta para a direita avançam; seta para a esquerda volta. Com o foco no campo de número, Espaço e setas digitam normalmente; Enter busca.

## Estrutura (`src/`)
- `domain/`: funções puras de montagem dos slides e do contador (sem React).
- `state/`: reducer da apresentação (sem React).
- `api/`: tipos do contrato e cliente de `GET /hinos/{numero}`, que lê o `detail` do ProblemDetail nos erros.
- `lib/`: utilitários puros (ajuste de fonte, teclado).
- `hooks/`: teclado, tela cheia, ajuste de fonte e a apresentação do hino.
- `components/`: só desenho da tela (projeção e barra de controles).

A lógica fica fora dos componentes de propósito, para a futura tela separada de operador e de projeção (feature 006) reaproveitar tudo.

## Regras
- A letra é sempre texto puro; o lint barra `innerHTML`, `dangerouslySetInnerHTML` e `console`.
- O jsdom não mede layout nem tem tela cheia: os testes cobrem o algoritmo e os gatilhos; ver o texto cabendo na TV é validação visual.

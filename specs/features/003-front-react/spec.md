# Feature 003 — Front React/TypeScript (projeção para telão)

**Status:** Aprovada
**Fluxo:** Completo (contrato de API consumido, scripts de ambiente e nova stack)

## Objetivo
Substituir o front estático (HTML/CSS/JS puro) por um app React + TypeScript em `frontend/`, mantendo a experiência de telão que já funciona e corrigindo os bugs apontados na revisão (feature 000). Para o operador, a tela deve parecer a mesma, só mais confiável.

## Contexto
- Features 001 e 002 aprovadas: backend em `backend/` (porta 8043), hinos no Postgres, `GET /hinos/{numero}` devolve `{ numero, titulo, blocos: [{ tipo: "ESTROFE" | "CORO", linhas }] }`; erros em `ProblemDetail` (404 hino inexistente, 400 número inválido), com `detail` em português.
- O front atual está em `backend/src/main/resources/static` (`index.html`, `script.js`, `style.css`). A constituição manda o front consumir a API REST, sem HTML estático servido pelo Spring depois da migração. O `frontend/` hoje só tem um README. Porta do front: **5143**.
- Hoje o coro já vem como bloco explícito na ordem de exibição (decisão da 002), então o front só mostra os blocos em sequência.

## Comportamento a preservar (da tela atual)
- Fundo preto, texto branco, negrito, centralizado; fonte que se ajusta para o texto caber na tela (começa grande e reduz até caber, com um mínimo).
- **Primeiro slide = título** do hino, grande, em uma linha, com a fonte ajustada à largura; sem título pequeno no topo e sem contador nesse slide.
- Depois do título, um slide por bloco, na ordem recebida (estrofes e coros). Nos slides de bloco, o título pequeno `número - título` aparece no topo e o contador `X/N` no canto superior direito, onde X é a estrofe atual e N o total de estrofes; um coro não avança o contador (mostra o número da última estrofe vista).
- Barra de controles inferior quase invisível (opacidade ~0,15), que fica opaca ao passar o mouse; tem o botão de tela cheia e o campo de número do hino com o botão Buscar.
- Navegação: Espaço e seta para a direita avançam; seta para a esquerda volta; não passa do primeiro nem do último slide.

## Requisitos
1. App React + TypeScript (Vite) em `frontend/`, com scripts `dev`, `build`, `test` e `lint`; porta padrão 5143, configurável pelo `.env`. As chamadas a `/hinos/...` funcionam em desenvolvimento sem erro de CORS e sem URL fixa no código.
2. A tela reproduz o comportamento acima, com os mesmos hinos 7 e 467 aparecendo como hoje (títulos, blocos, ordem, contador).
3. A letra é sempre texto puro: nenhum `dangerouslySetInnerHTML`, `innerHTML` ou equivalente (princípio 4 da constituição).
4. A montagem da sequência de slides (título + blocos) e o cálculo do contador são **funções puras, com testes automatizados**, cobrindo: hino com coro depois de cada estrofe, hino sem coro, hino com mais de um coro, e os limites da navegação. Um hino sem coro não pode quebrar a tela.
5. Bugs corrigidos em relação ao front atual:
   - o botão de tela cheia não registra um listener novo a cada clique e não procura elementos inexistentes;
   - Espaço e setas **não** trocam de slide quando o foco está no campo de número (dá para digitar normalmente);
   - Enter no campo de número dispara a busca;
   - depois de carregar um hino com sucesso, o foco sai do campo, para que Espaço e setas já naveguem;
   - a fonte é recalculada ao redimensionar a janela e ao entrar ou sair da tela cheia;
   - sem `console.log` de depuração.
6. Hino não encontrado (404) ou número inválido (400): a mensagem de erro **não bloqueia a tela** (nada de `alert`, que apareceria no telão); aparece discretamente na barra inferior, centralizada entre o botão de tela cheia e o campo de busca, com o `detail` devolvido pela API, **sem deslocar o campo de número nem o botão Buscar** (a mensagem aparecendo ou sumindo não muda a posição de nenhum controle; ajuste pedido pelo Gerente no Portão 3), e o hino que estava projetado continua na tela (ver pergunta 2). Campo vazio também mostra uma mensagem, sem chamar a API.
7. A organização do código separa a lógica de slides e de estado dos componentes visuais, de modo que a feature 006 (tela do operador separada da tela de projeção) não exija reescrita.
8. O front estático sai do backend (`index.html`, `script.js`, `style.css` em `backend/src/main/resources/static`) quando o React estiver funcionando (ver pergunta 1); o `GET /` do backend deixa de servir a tela.
9. O actuator entra no backend com **somente `health` exposto** (`/actuator/health`), como combinado na 001, e o `.\dev` espera esse endpoint para saber que o backend subiu.
10. Scripts de ambiente (padrão dos projetos irmãos): `.\dev` sobe banco, backend e front (instala as dependências do front se faltarem) e mostra as URLs; `.\dev-stop` para os três preservando os dados; `.\dev-logs` mostra o log do front também. Porta 5143 ocupada por algo que não é deste projeto: o script avisa e não encerra nada.
11. `CLAUDE.md` atualizado com os comandos do front (instalar, dev, build, testes, lint), todos testados, sem `[CONFIRMAR]` no que for entregue aqui; lint do backend continua fora do escopo.

## Critérios de aceite
- [ ] `.\dev` sobe tudo e a tela abre em http://localhost:5143; buscar 7 e 467 mostra título, estrofes e coros na mesma ordem e com o mesmo contador de hoje.
- [ ] Buscar com Enter funciona; depois de buscar, Espaço e setas navegam; com o foco no campo, Espaço e setas não trocam de slide.
- [ ] O tamanho da fonte se ajusta ao redimensionar a janela e ao entrar e sair da tela cheia, sem quebrar o texto fora da tela.
- [ ] Buscar 9999 e `abc` mostra a mensagem da API na barra inferior, centralizada, sem `alert`, e o hino anterior continua na tela; o campo de número e o botão Buscar não se mexem quando a mensagem aparece ou some, nem com uma mensagem longa.
- [ ] Os testes da sequência de slides e do contador passam (com coro depois de cada estrofe, sem coro, vários coros, limites); `npm test` e `npm run lint` passam; `npm run build` gera o app.
- [ ] Não há `dangerouslySetInnerHTML` nem `innerHTML` no código do front.
- [ ] `GET http://localhost:8043/actuator/health` retorna `UP` e nenhum outro endpoint do actuator está exposto.
- [ ] `.\dev-stop` para front, backend e banco; `.\dev` de novo mantém os hinos.
- [ ] Os arquivos estáticos antigos não existem mais no backend e `./mvnw test` passa.
- [ ] Porta 5143 ocupada por outro processo: mensagem clara e nenhum processo de terceiros encerrado.

## Fora do escopo
- Busca por título e lista de hinos (005), importação dos 640 hinos (004), telas separadas de operador e projeção (006).
- Publicação em produção e como o front é servido fora do ambiente local (ver pergunta 1).
- Tema claro, PWA, idiomas e qualquer mudança visual além do que já existe.
- Lint do backend.

## Decisões do Gerente (perguntas respondidas: todas A)
Resumo: 1) em desenvolvimento o React roda no Vite (5143) e fala com o backend (8043), e o front estático sai do backend; a publicação na igreja fica para uma feature própria; 2) erro de busca em mensagem discreta na barra inferior, sem `alert`, mantendo o hino projetado. As opções originais seguem abaixo como registro.

1. **Onde o React roda depois desta feature?**
   - **A (recomendo):** em desenvolvimento, o React roda no servidor do Vite (porta 5143) e fala com o backend (8043); o front estático sai do backend, como manda a constituição. Como o app vai rodar na igreja (um build servido por quem?) é uma decisão futura, com sua própria feature.
   - **B:** o build do React é copiado para dentro do backend e servido por ele (um único app na 8043), como hoje. Mais simples para a igreja, mas contraria a separação da constituição e exige um passo de build a cada mudança.
2. **Erro de busca (hino inexistente ou número inválido):**
   - **A (recomendo):** mensagem discreta na barra inferior, mantendo o hino projetado na tela. Um `alert` apareceria na TV da igreja no meio do culto.
   - **B:** manter o `alert`, como hoje.

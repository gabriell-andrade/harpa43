# Entrega — Feature 003: Front React/TypeScript (projeção para telão)

**Status:** Aprovada pelo Gerente (Portão 3), após o ajuste T09 (mensagem de erro centralizada)

## O que mudou
- A tela de projeção agora é um app React 19 + TypeScript (Vite) em `frontend/`, em **http://localhost:5143**, com proxy para a API (8043). A aparência e o comportamento de telão foram mantidos: fundo preto, título como primeiro slide, blocos em sequência, contador `X/N`, barra inferior quase invisível, Espaço e setas.
- Bugs corrigidos: Enter busca; depois de buscar com sucesso o foco sai do campo (Espaço e setas já navegam); com o foco no campo, Espaço e setas digitam; tela cheia sem listener duplicado; fonte recalculada ao redimensionar e ao entrar ou sair da tela cheia; sem `console.log`.
- Erro de busca (9999, `abc`, campo vazio): mensagem discreta na barra inferior, sem `alert`, e o hino projetado continua na tela.
- A letra é sempre texto puro (o lint barra `innerHTML` e `dangerouslySetInnerHTML`).
- Backend: ganhou o actuator só com `/actuator/health`; perdeu o front estático, então `GET /` na 8043 agora dá 404.
- `.\dev` sobe banco, backend e front, confere as portas antes e espera o health; `.\dev-stop` para os três; `.\dev-logs front` mostra o log do front.

## Como testar
1. Docker ligado. Na raiz: `.\dev` (abre http://localhost:5143). Ao terminar: `.\dev-stop`.
2. **Hino 7** (digite 7 e Enter): o primeiro slide é só o título, grande, em uma linha, sem contador. Com Espaço: estrofe 1 (1/4), coro (1/4), estrofe 2 (2/4), coro... até a estrofe 4 (4/4) e o coro final, 9 slides ao todo. Nos slides de bloco, o título pequeno `7 - Cristo Cura Sim!` fica no topo e o contador no canto superior direito.
3. **Hino 467:** tem muito texto; confira que a fonte reduz e tudo cabe na TV, sem corte.
4. **Limites:** seta esquerda no primeiro slide e seta direita no último não fazem nada.
5. **Foco:** depois do Enter, Espaço e setas já navegam; com o foco no campo, Espaço e setas digitam e não trocam de slide.
6. **Tela cheia:** F11 e o botão da barra. A fonte se reajusta ao entrar e ao sair, sem texto vazando; clique várias vezes no botão e confira que nada se acumula.
7. **Redimensionar:** com o 467, estreite e alargue a janela; o texto sempre cabe.
8. **Erros:** busque 9999, `abc` e deixe o campo vazio: mensagem discreta na barra, sem `alert`, e o hino anterior continua na tela.
9. **Barra:** quase invisível (~15%) e opaca ao passar o mouse.

## Verificação
- Backend: `./mvnw test` com 43 testes, 0 falhas. Front: `npm test` com 66 testes em 11 arquivos, `lint` e `build` com sucesso.
- QA: critérios automatizáveis aprovados na prática. Architect: aprovado com ressalvas (1 rodada); as duas pendências importantes eram a T08 e a linha do `.env.example`, tratadas pelo po (ver abaixo).
- O jsdom não mede layout nem tem tela cheia: **fonte cabendo na TV, tela cheia e redimensionar só o Gerente confirma**, com o roteiro acima.

## Ressalvas conhecidas
- `.env.example` sem a linha `FRONTEND_PORT=5143`: os agentes não podem ler nem editar esse arquivo. Funciona sem ela (padrão 5143). Para completar, acrescente a linha depois de `BACKEND_PORT`.
- O app agora precisa de Node, além de Java e Docker, até existir uma feature de publicação.
- Os testes de 404 do actuator conferem só o status, não o formato ProblemDetail (sugestão do architect, sem urgência).
- Desvios sem efeito de comportamento: o teclado também registra `keyup` (para o Espaço não "clicar" no botão focado) e o campo de número não é limpo após uma busca com sucesso, como na tela antiga.

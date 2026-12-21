# Entrega — Feature 002: Modelo de hino no banco e API com 404 padronizado

**Status:** Entregue na `dev`, aguardando teste do Gerente (Portão 3)

## O que mudou
- Os hinos agora vêm do PostgreSQL, não mais do `HashMap`. A migration V2 cria as tabelas `hymn` e `hymn_block` (blocos ordenados, tipo estrofe ou coro); a V3 grava os hinos 7 e 467.
- `GET /hinos/{numero}` devolve `{ numero, titulo, blocos: [{ tipo: "ESTROFE" | "CORO", linhas }] }`, com o coro como bloco explícito na ordem de exibição.
- Erros em `ProblemDetail` com mensagem em português: 404 (hino inexistente), 400 (número não numérico, zero ou negativo) e 500 genérico. 404 e 405 do próprio Spring não viram mais 500.
- Saíram o `HashMap`, o `RuntimeException` genérico, as classes `Hino*` antigas e o Lombok.
- O `script.js` lê `blocos` e insere a letra com `textContent` (sem `innerHTML`). A tela deve ficar igual.
- A linha " Pois com Ele, seguro serás" do hino 467 foi gravada sem o espaço inicial.

## Como testar
1. Docker ligado. Na raiz: `.\dev-stop` e depois `.\dev` (reinicia o backend para carregar o código novo; abre http://localhost:8043).
2. Busque **7** e **467**: título, estrofe 1, coro, estrofe 2, coro... com contador 1/4 a 4/4, igual a antes.
3. Busque **9999**: deve aparecer o alerta de hino não encontrado.
4. Opcional, no terminal: `curl -i http://localhost:8043/hinos/9999` (404), `/hinos/abc` e `/hinos/0` (400), todos com `application/problem+json`.
5. `.\dev-stop` e `.\dev` de novo: os hinos continuam lá.

## Verificação
- QA: critérios CA-02 a CA-05 e CA-07 aprovados; CA-01 e CA-06 por leitura de código e testes, com a conferência ao vivo feita pelo devops na entrega.
- `./mvnw test`: 36 testes, 0 falhas (Testcontainers).
- Architect: aprovado com ressalvas (1 rodada); a ressalva (404/405 virando 500) foi corrigida com 2 testes novos.

## Ressalvas conhecidas
- Erros do framework fora dos critérios (por exemplo `/hinos/` vazio) seguem o formato padrão do Boot.
- Na 004 o importador precisa expandir o coro (coro depois de cada estrofe, com as exceções da fonte), porque ele é gravado como bloco explícito.

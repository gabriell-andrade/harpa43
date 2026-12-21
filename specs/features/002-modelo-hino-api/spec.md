# Feature 002 — Modelo de hino no banco e API com 404 padronizado

**Status:** Aprovada
**Fluxo:** Completo (banco, regra de negócio e contrato de API)

## Objetivo
Tirar os hinos do código (`HashMap` em memória) e guardá-los no PostgreSQL, com um modelo que represente a Harpa de verdade: hinos com ou sem coro, e com coros diferentes. A busca por número passa a ler do banco e a responder erro de forma padronizada. A tela atual do operador continua funcionando igual.

## Contexto
- Feature 001 aprovada: backend em `backend/`, Postgres na 5443, Flyway com V1 baseline, scripts `.\dev`.
- Hoje o hino é `número + título + List<List<String>> estrofes + um único refrão`, com só os hinos 7 e 467 fixos em `HinoRepository`. Hino sem coro quebra o front; hino inexistente vira erro 500 (`RuntimeException`).
- O front estático atual (`script.js`) lê `/hinos/{numero}` e usa `hino.estrofes` e `hino.refrao`, repetindo o refrão depois de cada estrofe. Ele será substituído pelo React na feature 003.
- Revisão do architect (feature 000) e `specs/00-constituicao.md`: hino = metadados + blocos ordenados com tipo (estrofe ou coro); erro 404 padronizado, nunca 500; toda mudança de schema é migration Flyway; texto da letra nunca vira HTML.

## Requisitos
1. Migration Flyway `V2` cria o schema: o hino (número único, título) e seus blocos ordenados, cada um com tipo (estrofe ou coro) e as linhas do texto.
2. A mesma migration (ou uma `V3`) insere os hinos **7** e **467** com o conteúdo de hoje, para o app funcionar assim que subir (ver pergunta 3).
3. `GET /hinos/{numero}` lê do banco e devolve o hino com seus blocos na ordem (formato na pergunta 1).
4. Hino inexistente retorna **404** e número inválido (não numérico, zero ou negativo) retorna **400**, ambos no mesmo formato de erro padronizado (pergunta 4). Nunca 500 por esses motivos.
5. O `HashMap` em memória, o `RuntimeException` genérico e o `@Getter` do Lombok duplicado com getters escritos à mão são removidos; o código segue as camadas `controller` → `service` → `repository` → banco.
6. O front estático atual continua exibindo os hinos 7 e 467 exatamente como hoje (título, estrofes, coro depois de cada estrofe, contador). Se o contrato da API mudar, o front estático recebe só o ajuste mínimo para continuar igual. Nesse ajuste, a letra passa a ser inserida com `textContent` em vez de `innerHTML` (princípio 4 da constituição), sem mudar a aparência. *(Aprovado pelo Gerente junto com o plano.)*
7. Testes automatizados: regra de negócio no serviço, controller (200, 404, 400) e integração com Testcontainers contra o banco com as migrations aplicadas. A lógica de busca e montagem do hino tem teste; a bateria passa com `./mvnw test`.
8. `CLAUDE.md` atualizado se algum comando ou particularidade mudar.

## Critérios de aceite
- [ ] Com o app no ar, a tela mostra o hino 7 e o 467 idênticos ao de antes (mesmas estrofes, mesmo coro, mesma ordem).
- [ ] `GET /hinos/7` e `GET /hinos/467` retornam 200 com os blocos na ordem correta.
- [ ] `GET /hinos/9999` retorna 404 no formato padronizado; `GET /hinos/abc` e `GET /hinos/0` retornam 400 no mesmo formato.
- [ ] Um hino sem coro e um hino com mais de um coro podem ser guardados no banco e devolvidos corretamente (provado por teste automatizado, mesmo que só os hinos 7 e 467 existam no seed).
- [ ] Não existe mais `HashMap` de hinos nem `RuntimeException` genérica no fluxo de busca.
- [ ] A migration V2 (e a seed) aparece no `flyway_schema_history` com sucesso, e rodar `.\dev-stop` e `.\dev` mantém os dados.
- [ ] `./mvnw test` passa com o banco de dev parado.

## Fora do escopo
- Front React (feature 003), importação dos 640 hinos (004), busca por título e lista (005).
- Endpoint de listagem, cadastro ou edição de hinos pela API.
- Actuator (feature 003).

## Decisões do Gerente (perguntas respondidas: todas A)
Resumo: 1) resposta com `blocos` (front estático com ajuste mínimo); 2) domínio interno em inglês e API em português; 3) hinos 7 e 467 por migration (seed); 4) erros em `ProblemDetail` (RFC 9457), mensagens em português. As opções originais seguem abaixo como registro.

1. **Formato da resposta de `GET /hinos/{numero}`:**
   - **A (recomendo):** novo formato fiel ao modelo: `{ numero, titulo, blocos: [{ tipo: "ESTROFE" | "CORO", linhas: [...] }] }`. O front estático recebe um ajuste pequeno em `script.js` para montar a sequência a partir de `blocos`. Esse front será descartado na 003, então o ajuste é provisório e barato.
   - **B:** manter `estrofes` e `refrao` na resposta, derivados dos blocos. O front não muda, mas o formato não representa hinos com vários coros, e a 003 teria que migrar de novo.
2. **Idioma do domínio:**
   - **A (recomendo):** por dentro, em inglês (classes, tabelas, colunas: `hymn`, `hymn_block`, `VERSE`/`CHORUS`), como diz a constituição; por fora, a API em português (`/hinos/{numero}`, `numero`, `titulo`, `blocos`, `ESTROFE`/`CORO`), porque é o vocabulário do produto e o contrato que o front React vai usar.
   - **B:** tudo em português, inclusive tabelas e classes.
   - **C:** tudo em inglês, inclusive a URL e o JSON (o front estático e o React usam `/hymns/...`).
3. **Os hinos 7 e 467 entram por migration?**
   - **A (recomendo):** sim, por migration (seed). O app funciona assim que sobe e o teste de aceite da tela é possível. Na feature 004 o importador grava por número de forma idempotente (atualiza se já existir), sem duplicar.
   - **B:** só dados de teste nos testes automatizados; o app sobe vazio até a 004 e a tela não mostra nada nesse intervalo.
4. **Formato do erro:**
   - **A (recomendo):** o padrão do Spring, `ProblemDetail` (RFC 9457): `{ type, title, status, detail, instance }`, igual para 400 e 404. Mensagens em português.
   - **B:** um JSON próprio, por exemplo `{ "erro": "...", "codigo": "..." }`.

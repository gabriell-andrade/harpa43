# Feature 001 — Reorganizar projeto e ambiente local

**Status:** Aprovada
**Fluxo:** Completo (mexe em banco e infraestrutura)

## Objetivo
Deixar a casa pronta para as próximas features: código separado em `backend/` e `frontend/`, PostgreSQL rodando em Docker, Flyway configurado e scripts que sobem e param tudo com um comando. O comportamento visível do app **não muda**.

## Contexto
O projeto hoje é um protótipo com backend Spring Boot na raiz (`pom.xml`, `src/`), front estático em `src/main/resources/static` e 2 hinos fixos no código. Ver revisão do architect (feature 000) e `specs/00-constituicao.md`.

## Requisitos
1. O backend vive em `backend/` (pom, `mvnw`, `.mvn`, `src`), com o histórico do Git preservado (mover com `git mv`).
2. O front estático atual permanece em `backend/src/main/resources/static`, servido pelo Spring como hoje, sem alteração de código. A pasta `frontend/` é criada vazia (com um `README.md` curto) e recebe o React na feature 003. *(Decisão do Gerente: pergunta 1, opção A.)*
3. `docker-compose.yml` na raiz sobe um PostgreSQL com volume persistente e healthcheck.
4. Portas padrão: backend 8043, Postgres 5443 (front 5143 na feature 003). Usuário, senha, nome do banco e portas ficam no `.env` (fora do Git); existe um `.env.example` versionado com valores de exemplo.
5. O backend se conecta ao Postgres (driver + Spring Data JDBC/DataSource) e roda o Flyway ao iniciar. Há uma migration `V1` de baseline vazio, que só prova que o Flyway roda; o schema de hinos nasce na feature 002. *(Decisão do Gerente: pergunta 2, opção A.)*
6. Scripts de ambiente, testados, no mesmo padrão dos projetos scout e compara-carros: a lógica fica em `scripts/*.ps1` (com um `common.ps1`) e a raiz tem só os atalhos `dev.cmd`, `dev-stop.cmd` e `dev-logs.cmd`, de modo que `.\dev`, `.\dev-stop` e `.\dev-logs` funcionam na raiz. *(Decisão do Gerente.)*
   - `.\dev`: sobe banco, aguarda ficar saudável, sobe o backend e o front, e mostra as URLs;
   - `.\dev-stop`: para tudo, preservando os dados do banco;
   - `.\dev-logs`: mostra os logs.
   Devem avisar com clareza se uma porta já estiver ocupada, sem matar processos alheios.
7. `GET /hinos/7` e `GET /hinos/467` continuam retornando os mesmos dados de antes; a tela atual segue funcionando.
8. `CLAUDE.md` atualizado com os comandos novos, todos testados (sem `[CONFIRMAR]` do que for entregue aqui).
9. Pelo menos 1 teste automatizado novo: o contexto sobe conectado ao banco e a migration V1 foi aplicada (teste de integração).

## Critérios de aceite
- [ ] `.\dev` em máquina com Docker ligado sobe banco, backend e front; `.\dev-stop` para tudo e, ao subir de novo, o banco mantém o schema do Flyway.
- [ ] Com o app no ar, a tela mostra o hino 7 e o hino 467 como antes.
- [ ] Uma tabela de histórico do Flyway existe no banco com a V1 aplicada.
- [ ] `./mvnw test` dentro de `backend/` passa, incluindo o teste novo.
- [ ] `.env` não está no Git; `.env.example` está.
- [ ] `git log --follow` mostra o histórico dos arquivos movidos.
- [ ] Porta ocupada gera mensagem clara e nenhum processo de terceiros é encerrado.

## Fora do escopo
- Modelo de hino no banco e 404 padronizado (feature 002).
- Front React/TypeScript (feature 003).
- Importação dos hinos (feature 004).
- Correção dos bugs do front atual (vão na 003, com a reescrita).

## Perguntas em aberto (para o Gerente)
1. **Como o front provisório é servido?**
   - **Respondida: A.** Manter os estáticos em `backend/src/main/resources/static`; `frontend/` fica vazio até a 003.
2. **O que tem a migration V1?**
   - **Respondida: A.** Baseline vazio; o schema de hinos nasce na 002.
3. **Portas — respondida:** cada projeto tem portas próprias, para rodarem ao mesmo tempo sem conflito: backend na **8043**, Postgres na **5443** e, a partir da feature 003, front na **5143**. Os valores são os padrões do compose e do `.env.example`, e continuam configuráveis pelo `.env`. (O processo que ocupava a 8080 já foi encerrado pelo devops, com autorização do Gerente.) Os scripts avisam com clareza se uma porta estiver ocupada e nunca encerram processos alheios.

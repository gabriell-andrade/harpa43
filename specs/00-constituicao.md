# Constituição — Harpa 43

## Stack

| Camada | Tecnologia | Situação |
|---|---|---|
| Backend | Java 21, Spring Boot 4.0.5, Maven (`mvnw`) | existe |
| Frontend | React 19 + TypeScript (Vite), tela única, ESLint | existe (feature 003) |
| Banco | PostgreSQL 17 (Docker) | existe (feature 001) |
| Migrations | Flyway | existe (features 001 e 002) |
| Acesso a dados | JdbcClient (Spring JDBC) | existe (feature 002) |
| Testes backend | JUnit 5 + Spring Boot Test (MockMvc) + Testcontainers | existe |
| Testes frontend | Vitest + Testing Library (jsdom) | existe (feature 003) |
| Ambiente local | Docker Compose (banco) + scripts `.\dev`, `.\dev-stop`, `.\dev-logs` (em `scripts/`) | existe (features 001 e 003) |
| Importador de hinos | Perfil `import` do backend (pacote `importer/`), fonte `data/harpa_crista_640_hinos.json` (ver `data/README.md`), comando `.\importar-hinos` | existe (features 004 e 007) |
| Portas padrão | backend 8043, Postgres 5443, front 5143 (configuráveis pelo `.env`) | existe |

## Arquitetura

- **Monorepo** com duas pastas: `backend/` (Spring Boot) e `frontend/` (React).
- Backend em camadas: `controller` → `service` → `repository` → banco. Injeção por construtor.
- O front consome a API REST do backend; o backend não serve HTML (desde a feature 003). Em desenvolvimento o front roda no Vite e usa proxy para a API; como o app é publicado na igreja será definido em uma feature própria.
- O backend expõe só `/actuator/health`.
- Dados dos hinos vêm do banco. A importação da fonte externa é uma camada separada (importador), para o domínio não conhecer o formato da fonte.
- Hino = metadados (número, título) + blocos ordenados, cada um com tipo (estrofe ou coro). Há hinos sem coro; a fonte atual tem no máximo um coro por hino, mas o modelo aceita coros diferentes.
- O coro é gravado como **bloco explícito, na ordem de exibição**, e o importador o expande: o coro do hino vem depois da estrofe 1 e se repete depois de cada estrofe seguinte (decisões da 002, da 004 e da 007). Por isso o mesmo coro aparece em várias cópias no banco, e quem mexe no texto (correções, revisão) deve tratar as cópias juntas.
- Um banco novo (clone do zero) fica **vazio** até rodar `.\importar-hinos`: a migration V4 apaga os hinos de exemplo 7 e 467 da V3 quando não há outro hino. O importador também remove do banco todo hino que não foi importado da fonte (feature 007).
- **Limite de linhas por slide: 8** (decisão do Gerente na feature 005). Na exibição, um bloco com mais de 8 linhas é dividido em partes iguais (as maiores primeiro) pela função pura `splitLines`; o banco guarda sempre o bloco inteiro. O valor é a constante `MAX_LINES_PER_SLIDE` no front.
- A arquitetura do front não pode impedir, no futuro, separar a tela do operador da tela de projeção.

## Princípios

1. A spec é a fonte da verdade; ambiguidade vira pergunta.
2. Projeção legível acima de tudo: fundo preto, texto branco, grande, centralizado, ajustado à tela.
3. O operador chega a qualquer hino por número em poucos segundos, com teclado.
4. Nunca inserir texto vindo da API como HTML (sem `innerHTML`); sempre texto puro.
5. Hino inexistente retorna 404 com formato de erro padronizado, nunca 500.
6. Toda mudança de schema é uma migration Flyway; nunca alterar o banco na mão.
7. O importador é idempotente (reexecutar não duplica hinos) e valida os dados antes de gravar.
8. Regra de negócio com teste automatizado; a lógica de montar os slides é função pura testada.
9. Segredos só no `.env` (fora do Git).
10. Código em inglês; documentação e specs em português. Por dentro, domínio, tabelas e colunas em inglês (`hymn`, `hymn_block`, `VERSE`/`CHORUS`); a API pública fica em português (`/hinos/{numero}`, `titulo`, `blocos`, `ESTROFE`/`CORO`), por ser o vocabulário do produto e o contrato do front (decisão da feature 002).

## Riscos aceitos

- **Direitos autorais das letras:** a Harpa Cristã (1922) é publicada pela CPAD. O Gerente decidiu não se preocupar com isso por enquanto; uso sem fins comerciais. Decisão da feature 004, mantida na 007: o arquivo da fonte (hoje `data/harpa_crista_640_hinos.json`, de um repositório do GitHub sem licença declarada) é commitado no repositório do projeto, que é público; o Gerente conhece e aceita o risco. O arquivo da fonte antiga e o texto de exemplo da migration V3 continuam no histórico do Git.

## Fora do escopo (por enquanto)

- Login e perfis de usuário.
- Edição de letras pelo app.
- App mobile.
- Áudio, partituras e cifras.

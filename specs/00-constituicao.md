# Constituição — Harpa 43

## Stack

| Camada | Tecnologia | Situação |
|---|---|---|
| Backend | Java 21, Spring Boot 4.0.5, Maven (`mvnw`) | existe |
| Frontend | React + TypeScript (Vite) | a criar (feature 003) |
| Banco | PostgreSQL | a criar (feature 001) |
| Migrations | Flyway | a criar (feature 001) |
| Testes backend | JUnit 5 + Spring Boot Test (MockMvc) | existe (só `contextLoads`) |
| Testes frontend | Vitest + Testing Library | a definir no plano da 003 |
| Ambiente local | Docker Compose (banco) + scripts `.\dev`, `.\dev-stop`, `.\dev-logs` | a criar (feature 001) |

## Arquitetura

- **Monorepo** com duas pastas: `backend/` (Spring Boot) e `frontend/` (React). Hoje o backend está na raiz e será movido na feature 001.
- Backend em camadas: `controller` → `service` → `repository` → banco. Injeção por construtor.
- O front consome a API REST do backend; nada de HTML estático servido pelo Spring depois da migração.
- Dados dos hinos vêm do banco. A importação da fonte externa é uma camada separada (importador), para o domínio não conhecer o formato da fonte.
- Hino = metadados (número, título) + blocos ordenados, cada um com tipo (estrofe ou coro). Há hinos sem coro e hinos com coros diferentes.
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
10. Código em inglês; documentação e specs em português. (Exceção herdada: o domínio atual usa termos em português — `Hino`, `estrofes` — a nomenclatura final é definida no plano da feature 002.)

## Riscos aceitos

- **Direitos autorais das letras:** a Harpa Cristã (1922) é publicada pela CPAD. O Gerente decidiu não se preocupar com isso por enquanto; uso sem fins comerciais.

## Fora do escopo (por enquanto)

- Login e perfis de usuário.
- Edição de letras pelo app.
- App mobile.
- Áudio, partituras e cifras.

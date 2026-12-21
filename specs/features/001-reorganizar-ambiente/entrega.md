# Entrega — Feature 001: Reorganizar projeto e ambiente local

**Status:** Entregue na `dev`, aguardando teste do Gerente (Portão 3)

## O que mudou
- O backend agora vive em `backend/` (histórico do Git preservado). O front estático continua servido pelo backend; `frontend/` nasce com um README e recebe o React na feature 003.
- PostgreSQL próprio do projeto no Docker Compose (`postgres:17`, volume próprio, healthcheck), com portas próprias para não conflitar com os outros projetos: backend **8043**, banco **5443**, front **5143** (a partir da 003). Configuráveis no `.env` (modelo em `.env.example`).
- Flyway roda ao subir o backend; a migration V1 é um baseline vazio (o schema dos hinos vem na 002).
- Scripts no padrão do compara-carros e do scout: `.\dev`, `.\dev-stop`, `.\dev-logs` (lógica em `scripts/`). Se uma porta estiver ocupada, dizem quem ocupa e saem, sem encerrar nada.
- O app continua igual para o operador: hinos 7 e 467 e a mesma tela.

## Como testar
1. Docker ligado. Na raiz do projeto: `.\dev` (abre o navegador em http://localhost:8043).
2. Digite 7 e 467 no campo de busca: devem aparecer como antes.
3. Rode `.\dev` de novo: deve avisar que o backend já está rodando.
4. `.\dev-stop` para tudo; `.\dev` outra vez e os hinos continuam lá (o banco foi preservado).
5. Opcional: `.\dev-logs` (backend) ou `.\dev-logs db`.

## Verificação
- QA: 7/7 critérios de aceite aprovados (V1 do Flyway aplicada, porta ocupada tratada, harpa43 sobe com o banco do carros ligado, `git log --follow` ok).
- `./mvnw test` passa com o banco de dev parado (Testcontainers; exige Docker ligado).
- Architect: aprovado com ressalvas (1 rodada); os 3 pontos foram corrigidos.

## Ressalvas conhecidas
- No shell dos agentes, `cmd.exe /c dev.cmd` trava; a validação foi pelo PowerShell. No seu terminal, `.\dev` deve funcionar normalmente (confirme).
- Não foi testado: `.dev/pids` ausente com o java do projeto órfão (o `.\dev` pode recusar com a mensagem de "processo alheio", sem encerrar nada).
- Lint do backend e do front continuam `[CONFIRMAR]`; o actuator (`/actuator/health`) fica para a 003.

# Lições aprendidas

Todos os agentes leem este arquivo antes de começar; o po atualiza no fim de cada feature.

## Geral
- No Windows, agentes rodam os scripts de ambiente pelo PowerShell (`powershell -Command ".\dev"`): `cmd.exe /c dev.cmd` trava no shell dos agentes. (feature 001)

## po
- Antes de propor portas, banco ou scripts, olhar o padrão dos projetos irmãos do Gerente (compara-carros, Projeto Scout Jogadores). Na 001 propus 8081/5433 sem olhar, e o Gerente pediu o padrão deles. (feature 001)
- Resposta do Gerente com numeração ambígua: perguntar de novo em vez de supor. (feature 001)

## tech-lead

## scrum-master

## dba

## backend
- O handler genérico de exceções (`@RestControllerAdvice`) não pode capturar os erros do próprio Spring (404 de rota, 405 de método): eles viram 500. Tratar `ErrorResponse`/`ResponseStatusException` à parte e testar `/rota-inexistente` e método errado. (feature 002, ressalva do architect)

## frontend

## qa
- Testar a checagem de portas em ordem: conferir a porta do backend antes de subir o banco, para não deixar o banco no ar à toa. (feature 001, defeito corrigido)

## devops
- Script que decide se um processo "é deste projeto" deve olhar os processos ancestrais e o `.dev/pids`, e comparar a pasta com `\` no final (para não casar com `harpa43-old`). Sempre validar rodando `.\dev` duas vezes seguidas. (feature 001)
- Um agente devops travou numa tarefa longa; dividir o trabalho em passos menores e commitar por tarefa reduz o prejuízo. (feature 001)

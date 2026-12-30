# Lições aprendidas

Todos os agentes leem este arquivo antes de começar; o po atualiza no fim de cada feature.

## Geral
- Pendências: ao fechar uma feature e antes de abrir a próxima, o po confere o `git status` e `specs/pendencias.md`, aciona o devops para commitar tudo que ficou solto (caminhos explícitos) e registra em `specs/pendencias.md` todo item adiado. Todos os agentes leem `specs/pendencias.md` antes de começar. (pedido do Gerente na feature 003)
- Detalhe de layout que o jsdom não mede (mensagem que aparece e some, fonte, tela cheia) deve estar escrito na spec como regra explícita ("não desloca nenhum controle") e entrar no roteiro visual do Portão 3; na 003 a mensagem de erro empurrava o campo e o botão e só o Gerente viu. (feature 003)
- No Windows, agentes rodam os scripts de ambiente pelo PowerShell (`powershell -Command ".\dev"`): `cmd.exe /c dev.cmd` trava no shell dos agentes. (feature 001)

## po
- Conferir no banco os números reais antes de citá-los na spec (o hino 638 tem blocos de 16 e 16 linhas, e não 16 e 17 como vinha do relatório da 004). (feature 005)
- Antes de propor portas, banco ou scripts, olhar o padrão dos projetos irmãos do Gerente (compara-carros, Projeto Scout Jogadores). Na 001 propus 8081/5433 sem olhar, e o Gerente pediu o padrão deles. (feature 001)
- Resposta do Gerente com numeração ambígua: perguntar de novo em vez de supor. (feature 001)
- O Gerente responde pelo número do roteiro e das perguntas. No Portão 3, numerar o roteiro de teste e deixar a aprovação como pergunta própria e separada (ele pode responder "3." e "5." sobre itens do roteiro e a aprovação ficar em aberto, como na 004). Perguntar sempre: "aprova?" à parte. (feature 004)

- Antes de propor correção manual de dados importados, comparar a qualidade de fontes alternativas por contagens; na 006 a ferramenta de revisão foi construída e desfeita porque trocar a fonte resolvia melhor. (feature 007, Gerente)
- Pesquisa de fonte de dados ou API é do `tech-lead` e fica em `specs/pesquisas/`; não usar agente genérico. (feature 007)

## tech-lead

## scrum-master
- Não devolver relatório parcial ("em andamento") ao po no meio da execução: seguir até o fim ou devolver só com bloqueio real; na 005 o po precisou chamá-lo de novo e o mesmo pedido chegou duas vezes ao frontend. Esperar os agentes chamados em primeiro plano. (features 005, 006, 007)

## dba

## backend
- Relatório gerado por rotina repetível (como o do importador) não pode ser sobrescrito por uma execução sem mudanças: guardar um por execução (com data) ou preservar o último que teve mudanças, senão o Gerente perde o que foi alterado na primeira vez. (feature 004)
- O handler genérico de exceções (`@RestControllerAdvice`) não pode capturar os erros do próprio Spring (404 de rota, 405 de método): eles viram 500. Tratar `ErrorResponse`/`ResponseStatusException` à parte e testar `/rota-inexistente` e método errado. (feature 002, ressalva do architect)

## frontend
- Texto de rótulo derivado de um dado (como o indicador de parte) sai de uma função só (`partLabel`); não remontar o mesmo texto dentro do componente. (feature 005, sugestão do architect)

## qa
- Testar a checagem de portas em ordem: conferir a porta do backend antes de subir o banco, para não deixar o banco no ar à toa. (feature 001, defeito corrigido)

## devops
- O devops recusa editar `CLAUDE.md` a pedido de qualquer agente, inclusive do po, e o po só altera `specs/`. O plano não deve dar essa tarefa a agente sem autorização direta do Gerente: pedir a autorização já no Portão 2. (features 003, 007)
- Agentes não leem `.env*`, nem o `.env.example`: variável nova no `.env.example` precisa ser pedida ao Gerente ou escrita com o conteúdo completo conhecido, nunca com Write às cegas. (feature 003)
- Script que decide se um processo "é deste projeto" deve olhar os processos ancestrais e o `.dev/pids`, e comparar a pasta com `\` no final (para não casar com `harpa43-old`). Sempre validar rodando `.\dev` duas vezes seguidas. (feature 001)
- Um agente devops travou numa tarefa longa; dividir o trabalho em passos menores e commitar por tarefa reduz o prejuízo. (feature 001)

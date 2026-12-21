# Feature 006 — Revisão das letras e do português dos hinos

**Status:** Rascunho (aguardando Portão 1)
**Fluxo:** Completo (dados, regra de negócio, importador e scripts)

## Objetivo
Corrigir os erros que a fonte importada trouxe (digitação, letras trocadas, palavras coladas, pontuação solta, caracteres corrompidos, títulos duvidosos) e os erros de português dos hinos, **sem estragar a linguagem de época** da Harpa Cristã (1922). O Gerente revisa e aprova; as correções ficam guardadas em arquivo e sobrevivem a uma nova importação.

## Contexto
- Pedido do Gerente no Portão 3 da feature 004 (item 5): *revisar isso tudo e possíveis erros de português nos hinos; certas formas antigas de se falar são aceitas.*
- A 004 importou os 640 hinos de `data/hinos-v3.json` (fonte sem licença, versionada no repositório) e **não corrige** erros: só os sinaliza no relatório `.dev/importacao-hinos.md` (fora do Git). Números do relatório: 35 títulos duvidosos e linhas suspeitas (letra solta 22, pontuação no início 15, aspas desbalanceadas 24, palavra colada 77, caractere estranho 66, bloco longo 2). Erros típicos vistos na fonte: letra solta ("p ra"), letra trocada ou acento errado, versos colados sem espaço, `!` no lugar de letra, aspas desbalanceadas, vírgula solta no início de linha.
- O importador é idempotente por número do hino e **reescreve os blocos** a cada execução; por isso uma correção feita direto no banco se perderia numa reimportação. As correções precisam ficar numa camada própria, aplicada pelo importador depois da normalização.
- Regra do Gerente: formas antigas de falar são aceitas (por exemplo "vós", "ide", "mui", ênclise e mesóclise, vocabulário e ortografia de época). Só é erro o que for erro de verdade.
- Restrições do projeto: os agentes não imprimem nem copiam letras reais (regra do `CLAUDE.md`); por isso as listas e o arquivo de correções trabalham no nível da **palavra ou trecho curto**, com a posição (hino, bloco, linha) para localizar, e nunca reproduzem versos inteiros. As letras não são enviadas a serviços externos (a verificação é local).
- Constituição: princípio 7 (importador idempotente e validado); edição de letras *pelo app* continua fora do escopo. Backlog: item B.

## Requisitos
1. **Lista de revisão.** Um comando `.\revisar-letras` (padrão `scripts/*.ps1` + atalho `.cmd`, termina sozinho) gera, a partir dos dados importados, uma lista de achados em `.dev/` (fora do Git). Cada achado traz: hino, bloco (posição), linha, palavra ou trecho curto, categoria, grau de confiança e sugestão (quando for segura). Categorias: as do relatório da 004 (letra solta, pontuação no início, aspas desbalanceadas, palavra colada, caractere estranho, título duvidoso) e **erro de ortografia** (palavra que não existe no dicionário, depois de descontar as formas antigas aceitas).
2. **Só ortografia e tipografia.** O verificador procura erros de grafia e de digitação. Concordância, regência e estilo **não** entram (em hino antigo isso seria falso alarme constante); ver pergunta 3.
3. **Formas antigas aceitas.** Existe um arquivo versionado com a lista de formas antigas aceitas (`data/formas-antigas.txt`, uma por linha, com comentário de origem quando útil), com uma lista inicial; palavras dessa lista nunca são sinalizadas. A decisão "aceitar como forma antiga" tomada na revisão acrescenta a palavra à lista e vale para todos os hinos.
4. **Arquivo de correções.** Existe um arquivo versionado de correções aprovadas (`data/correcoes.json`), no nível da palavra/trecho: hino, bloco, linha, texto de origem, texto corrigido, motivo. Também permite definir o **título final** de um hino (resolvendo os 35 duvidosos). O arquivo da fonte `data/hinos-v3.json` **nunca é alterado**.
5. **Aplicação na importação.** O importador aplica as correções depois da normalização e antes de gravar. Reimportar não desfaz nenhuma correção. Uma correção cujo texto de origem não é mais encontrado (a fonte mudou) **não é aplicada em silêncio**: aparece no relatório como "correção sem efeito".
6. **Decisões do Gerente.** Para cada achado o Gerente decide: **corrigir** (aceitando a sugestão ou digitando outra), **aceitar como está** (fica registrado para não ser sinalizado de novo) ou **aceitar como forma antiga** (entra na lista do requisito 3). Como ele registra essas decisões está na pergunta 1.
7. **Relatório.** Cada execução mostra: achados por categoria, quantos foram resolvidos, quantos faltam, correções aplicadas e correções sem efeito, antes e depois. Esse relatório **não é sobrescrito** por uma execução sem mudanças (lição da 004).
8. **Rodadas.** A revisão acontece em rodadas, por lotes de hinos e por grau de confiança (os de alta confiança primeiro). A feature é entregue quando o mecanismo está pronto e a **primeira rodada** foi feita e aplicada: os 35 títulos duvidosos resolvidos e os achados de alta confiança (categorias do relatório da 004) revisados. Rodadas seguintes repetem o mesmo processo e não exigem nova feature.
9. **Testes.** Com arquivos de teste pequenos e **fictícios** (palavras inventadas ou formas antigas de teste): detecção por categoria; lista de formas antigas (não sinaliza); aplicação de correções na importação (inclusive título); idempotência (reimportar mantém as correções); correção sem efeito; transação (erro no meio não deixa nada gravado). Funções puras testadas. A validação no arquivo real é por contagens e estrutura, sem imprimir letras.
10. **Documentação.** `CLAUDE.md` com os comandos (`.\revisar-letras` e o fluxo de decisão), `specs/licoes.md` e `specs/pendencias.md` atualizados pelo po.
11. **Coro repetido.** O banco guarda o coro como blocos explícitos expandidos (o mesmo coro aparece em várias cópias no hino; decisão da 002 e expansão da 004). Por isso: um erro dentro de um coro deve aparecer **uma vez só** na lista de revisão (agrupando as cópias) e a correção aprovada vale para **todas as cópias** do mesmo coro naquele hino; nos hinos com mais de um coro, cada coro é tratado separadamente.

## Critérios de aceite
- [ ] `.\revisar-letras` gera a lista de achados com as categorias e colunas do requisito 1, e a quantidade por categoria bate com a do relatório da 004 nas categorias que já existiam.
- [ ] Uma palavra que está em `data/formas-antigas.txt` não é sinalizada; uma palavra inexistente que não está na lista é sinalizada como erro de ortografia.
- [ ] Depois de o Gerente aprovar correções e rodar a importação, o banco tem o texto corrigido; rodar a importação de novo mantém as correções (nada volta ao erro) e não duplica hinos nem blocos.
- [ ] Os 35 títulos duvidosos têm título final decidido pelo Gerente e aplicado no banco.
- [ ] Uma correção com texto de origem inexistente aparece no relatório como "correção sem efeito" e não é aplicada.
- [ ] Um erro em um coro repetido (ex.: hino 7, que tem 4 cópias do coro) aparece uma vez na lista de revisão, e a correção aprovada muda todas as cópias daquele coro no banco.
- [ ] `data/hinos-v3.json` continua idêntico (mesmo SHA-256 registrado em `data/README.md`).
- [ ] O relatório mostra antes e depois por categoria e não é sobrescrito por uma execução sem mudanças.
- [ ] Nenhuma lista, relatório, arquivo de correções ou mensagem de commit contém versos inteiros; só palavras ou trechos curtos com a posição.
- [ ] O Gerente confere na tela (http://localhost:5143) pelo menos 5 hinos que tiveram correção, e os títulos finais dos 35 duvidosos.
- [ ] `./mvnw test` passa com os testes novos, `.\dev` e `.\importar-hinos` continuam funcionando.

## Fora do escopo
- Edição de letras pelo app (tela de edição) e qualquer mudança de conteúdo dos versos (reescrever, trocar palavras por escolha estilística).
- Gramática, concordância, regência e estilo; tradução; troca de fonte de dados.
- Gravar a autoria dos hinos; divisão de blocos longos em partes (feature 005).

## Perguntas em aberto (para o Gerente)
1. **Como o Gerente registra as decisões (corrigir, aceitar, forma antiga)?**
   - **A (recomendo): em um arquivo de revisão**, gerado em lotes (por exemplo, 50 hinos por vez, os de alta confiança primeiro): uma planilha ou lista em Markdown/CSV em que ele preenche a decisão e a correção ao lado de cada achado; o comando seguinte incorpora as decisões em `data/correcoes.json` e na lista de formas antigas.
   - **B:** uma tela no app para aprovar e corrigir cada achado. É mais cômodo, mas é uma tela de edição, hoje fora do escopo da constituição, e aumenta bastante a feature.
2. **Quem sugere a correção?**
   - **A (recomendo):** o sistema só sugere quando é seguro (juntar palavra colada, letra solta, caractere corrompido, aspas, pontuação solta); nos demais casos marca "revisar" sem sugestão e o Gerente digita a correção.
   - **B:** sempre sugerir a palavra mais parecida do dicionário (mais rápido de revisar, mas com sugestões erradas em formas antigas).
3. **O que conta como "erro de português"?**
   - **A (recomendo): só ortografia e tipografia** (palavra que não existe, letra trocada, acento ou pontuação evidentemente errados), respeitando as formas antigas.
   - **B:** incluir também erros gramaticais (concordância, regência). Gera muitos falsos alarmes em linguagem de época e exige revisão humana linha a linha.

  # Tarefas — 006 Revisão das letras e do português

Base: 39b4001

Agentes:
- devops: a602c1b4ba17f7020
- backend: a8fd0e76316ae7149

## Fase A — mecanismo
- [x] T01 [INFRA] Baixar dicionário pt-BR Hunspell (VERO) em versão fixa para data/dicionario/ + README (origem, commit, data, tamanho, SHA-256, licença) | Arquivos: data/dicionario/* | Pronto quando: .aff, .dic e README com SHA-256 conferido | Atende: CA-02
- [x] T02 [BACK] Excerpt, posição no SuspectDetector, relatório da importação sem linha inteira, describeDifferences em trechos, limpezas da 004 (level, javadoc, limite 1..640, nota TransactionTemplate) | Arquivos: importer/text, importer/normalize, ImportReport* , HymnImportService | Pronto quando: testes novos e atuais passam | Atende: CA-01, CA-09
- [x] T03 [BACK] Modelo e leitura/validação do correcoes.json, CorrectionApplier, CorrectionOutcome, expandWithOrigin, HymnNormalizer com correções e suspeitos antes/depois; data/correcoes.json vazio | Arquivos: importer/correction, normalize, data/correcoes.json | Pronto quando: testes puros passam | Atende: CA-03, CA-04, CA-05, CA-06
- [x] T04 [BACK] Importador com correções (propriedades, seções do relatório, ReportHistory) + testes de integração | Arquivos: HymnImportService, ImportProperties, HymnImportRunner, report/ | Pronto quando: integração passa (inclui rollback, malformado, coro) | Atende: CA-03, CA-05, CA-06, CA-08
- [x] T05 [BACK] Lucene Hunspell, Tokenizer, OldForms, SpellingChecker, data/formas-antigas.txt inicial | Arquivos: pom.xml, review/spelling, data/formas-antigas.txt | Pronto quando: testes com dicionário fictício passam | Atende: CA-02
- [x] T06 [BACK] FindingDetector, SuggestionRules, ReviewState, LotWriter/Parser, DecisionIncorporator, ReviewReportWriter | Arquivos: importer/review | Pronto quando: testes passam | Atende: CA-01, CA-06, CA-08
- [ ] T07 [BACK] ReviewCli (main sem Spring, saídas 0/1/2) e teste | Arquivos: review/ReviewCli | Pronto quando: teste de CLI passa | Atende: CA-01, CA-09
- [ ] T08 [INFRA] revisar-letras.ps1 + .cmd; importar-hinos.ps1 (correções, report-dir, não apaga fixo); data/README.md; testar os dois comandos | Arquivos: scripts/, data/README.md | Pronto quando: comandos rodam de verdade | Atende: CA-08, CA-11
- [ ] T09 [QA] Validação no arquivo real (só números) e bateria do backend | Pronto quando: relatório de CA | Atende: CA-01, CA-07, CA-08, CA-11

## Pausa planejada: rodada 1 do Gerente (devolve ao po)

## Fase B — fechamento
- [ ] T10 [QA] Conferir rodada 1 (só números)
- [ ] T11 [SM] Commit da rodada 1 (correcoes.json e formas-antigas.txt)
- [ ] T12 [INFRA] DOC-01 CLAUDE.md e constituição (pedido pelo po, AVULSO)
- [ ] T13 Revisão do architect

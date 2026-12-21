# Tarefas — 004 Importar os 640 hinos

Base: 44ae75c

Agentes:
- devops: a59bd485da4b20739
- backend: af044ead0b17fbce8
- qa:

Regras para todos: não imprimir nem copiar letras reais (só arquivos fictícios e consultas de contagem/estrutura); não editar CLAUDE.md, specs/licoes.md nem specs/pendencias.md (são do po); sem processos em segundo plano; um commit por tarefa feito pelo scrum-master.

- [x] T01 [INFRA] DEVOPS-01: baixar `hinos-v3.json` no commit 9cca3c0 (uma vez, pelo terminal), conferir tamanho 531160, SHA-256 e 640 registros sem exibir letras; `.gitattributes` com `data/hinos-v3.json -text`; `data/README.md` de origem | Arquivos: data/hinos-v3.json, data/README.md, .gitattributes | Pronto quando: hash e contagem conferem e `git check-attr text data/hinos-v3.json` = unset | Atende: CA-09 (P)
- [x] T02 [BACK] BACK-01: `importer/source` (modelo neutro) + `LineCleaner`, `AuthorshipExtractor`, `TitleFormatter` com testes unitários | Arquivos: backend/src/main/java/com/adbelem43/harpa/importer/{source,normalize}/..., testes | Pronto quando: testes unitários passam com os casos do plano | Atende: CA-04 (P)
- [x] T03 [BACK] BACK-02: `GroupMerger`, `ChorusExpander`, `HymnValidator`, `SuspectDetector`, `HymnNormalizer` com testes unitários | Arquivos: importer/normalize/..., testes | Pronto quando: testes passam (forma do 7 gera 8 blocos) | Atende: CA-03, CA-05, CA-07
- [ ] T04 [BACK] BACK-03: `AdoniasV3Reader` + `SourceReadException` + arquivos de teste fictícios em `backend/src/test/resources/importer/` + `AdoniasV3ReaderTests` | Arquivos: importer/source/..., resources de teste | Pronto quando: testes passam | Atende: CA-06
- [ ] T05 [BACK] BACK-04: `HymnWriteRepository`, `HymnImportService`, `ImportReport`/`ImportReportWriter` + `HymnWriteRepositoryTests`, `ImportReportWriterTests`, `HymnImportIntegrationTests` | Arquivos: repository/HymnWriteRepository.java, importer/..., testes | Pronto quando: testes passam (idempotência e transação) | Atende: CA-01, CA-02, CA-03, CA-06
- [ ] T06 [BACK] BACK-05: `ImportProperties`, `ImportExit`, `HymnImportRunner` (@Profile import), `application-import.properties` + `HymnImportRunnerTests` | Arquivos: importer/..., resources, testes | Pronto quando: testes passam; contexto padrão sem runner | Atende: CA-06, CA-08
- [ ] T07 [INFRA] DEVOPS-02: `scripts/importar-hinos.ps1` + `importar-hinos.cmd`; validar mensagens de pré-requisito e a 1ª importação real (exit 0, só resumo, sem letras no contexto) | Arquivos: scripts/importar-hinos.ps1, importar-hinos.cmd | Pronto quando: importação real exit 0 e relatório em .dev/ | Atende: CA-01, CA-06, CA-09
- [ ] T08 [QA] QA-01: roteiro "Validação com o arquivo real" do plano (itens 1 a 12) e tabela de rastreabilidade, sem letras no relatório | Arquivos: relatório do QA (sem arquivos de produção) | Pronto quando: todos os CA reportados | Atende: CA-01 a CA-09

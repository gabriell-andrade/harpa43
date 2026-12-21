# Tarefas — 005 Hinos longos divididos em partes

Base: 05f2e7b
Agentes:
- frontend: afb8fa9f74a2ae1a0

- [x] T01 [FRONT] `splitLines` e `MAX_LINES_PER_SLIDE` + testes | Arquivos: frontend/src/domain/splitLines.ts, splitLines.test.ts | Pronto quando: testes do plano (8, 9, 16, 17, limite configurável, 1 linha, vazio, varredura, RangeError, entrada congelada) passam | Atende: CA-02, CA-05
- [x] T02 [FRONT] `buildSlides` com partes, tipo `Slide.part`, `partLabel`, fixture fictícia longa (9999), testes de slides e reducer | Arquivos: frontend/src/domain/slides.ts, slides.test.ts, state/presentation.test.ts, test/fixtures.ts | Pronto quando: testes atuais passam sem mudança, novos casos de partes/contador/navegação passam | Atende: CA-01, CA-03, CA-04, CA-05
- [x] T03 [FRONT] Indicador de parte na tela + CSS + teste de tela | Arquivos: frontend/src/components/ProjectionScreen.tsx, ProjectionScreen.test.tsx, styles.css | Pronto quando: `npm.cmd test`, `run lint`, `run build` passam | Atende: CA-04, CA-05
- [x] T04 [QA] (P) Medição de impacto (só contagens, sem ler `lines`/`title`) | Arquivos: resultado no relatório | Pronto quando: blocos/hinos acima de 6, 8 e 10, lista dos hinos afetados (8) e linhas por bloco do 638 | Atende: CA-06, CA-02
- [x] T05 [QA] Validação final: npm test/lint/build, mvnw test, git diff sem backend/, roteiro visual do Portão 3 | Arquivos: — | Pronto quando: cada CA reportado ✅/❌ | Atende: CA-01 a CA-08
- DOC-01 (constituição, CLAUDE.md, lições): do po / devops AVULSO, fora desta execução.

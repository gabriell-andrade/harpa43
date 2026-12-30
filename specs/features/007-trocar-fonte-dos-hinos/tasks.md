# 007 — Trocar a fonte dos hinos: tarefas

Base: 9ae58e3

Agentes:
- dba: a33946f96f72a531b
- devops: a1d7b8f444013c917
- backend: a32e8a6ca16a0dbed
- qa: a700e14c43c9f5f45

Regras para todos: sem letras reais em relatórios, testes, mensagens, terminal ou commits (RN-06). O arquivo da fonte nunca é editado à mão (RN-02). `.\importar-hinos` só pode ser rodado depois da T05.

## Tarefas

- [x] T01 [DB] Gerar `data/estrutura-fonte-anterior.csv` (`numero;estrofes;coros`, coros distintos) por consulta ao banco atual, antes de qualquer importação nova (DT-07) | Arquivos: `data/estrutura-fonte-anterior.csv` | Pronto quando: 640 linhas de dados, 208 com zero coros e 8 com mais de um coro | Atende: CA-06
- [x] T02 [DB][BACK] Migration V4 que remove os hinos 7 e 467 só quando não há outro hino (DT-03); fixtures fictícias e ajuste dos testes que dependiam do seed (DT-10) | Arquivos: `backend/src/main/resources/db/migration/V4__remove_seed_hymns.sql`, `backend/src/test/...` | Pronto quando: testes do backend passam; há teste da V4 em banco só com o seed e em banco com outros hinos; `HymnFixtures` sem letras reais | Atende: CA-04, CA-07
- [x] T03 [INFRA] (P) Baixar `harpa_crista_640_hinos.json` pela URL do commit `e8ff5ca2f9c9e7d9892c0c68f2ad45eea3273127`, conferir SHA-256, `.gitattributes`, `data/README.md` | Arquivos: `data/harpa_crista_640_hinos.json`, `data/README.md`, `.gitattributes` | Pronto quando: SHA-256 `cf33d6921626458c6df8e2bf859bc747300ce56b1d687a9379028b643847728d` e 528.538 bytes, também no conteúdo gravado no Git | Atende: CA-01 (RN-01, RN-02)
- [x] T04 [BACK] `DanielLiberatoReader`, autoria na penúltima linha (DT-05), estrofe embutida (DT-04), título sem número (DT-06); remover `AdoniasV3Reader`, `TitleFormatter`, `GroupMerger` e seus testes | Arquivos: `backend/src/main/java/com/adbelem43/harpa/importer/...`, testes | Pronto quando: testes do backend passam com fixtures fictícias | Atende: CA-01, CA-03, CA-05
- [x] T05 [BACK][INFRA] Remoção dos não importados na mesma transação (DT-02), `StructureBaseline`/`StructureComparison`, relatório sem letras e cópia datada em `.dev/importacao/`, mensagens sem conteúdo (DT-09), parâmetro `harpa.import.baseline`; script `importar-hinos.ps1` (backend: Java; devops: script e retirada de `data/hinos-v3.json`) | Arquivos: `importer/...`, `repository/HymnWriteRepository`, `scripts/importar-hinos.ps1`, `data/hinos-v3.json` (removido) | Pronto quando: testes do backend passam e o script aponta para o arquivo novo e o CSV | Atende: CA-01, CA-02, CA-04, CA-06, CA-07
- [x] T06 [QA] Importação real duas vezes, banco novo, arquivo inválido e banco desligado; consultas só de contagem e estrutura | Pronto quando: CA-01 a CA-07 avaliados; CA-08 fica para o Gerente no Portão 3 | Atende: CA-01 a CA-07
- [x] T07 [INFRA] Atualizar `specs/00-constituicao.md` e `specs/pendencias.md` (conteúdo da T07 no plano) | Pronto quando: fonte, coro, banco novo e risco aceito atualizados; pendências resolvidas fechadas e a das fixtures do front aberta | Atende: CA-04 (documentação)
- [x] T08 [INFRA] Atualizar `CLAUDE.md` (feita pelo po em 2026-12-30, com autorização do Gerente) | Arquivos: `CLAUDE.md` | Pronto quando: fonte, V4, banco novo vazio, remoção, relatório e restauração descritos | Atende: documentação

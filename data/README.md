# Dados dos hinos (fonte externa)

Arquivo `harpa_crista_640_hinos.json`: texto dos 640 hinos da Harpa Cristã, usado pelo importador do backend para popular o banco. Substitui a fonte anterior a partir da feature 007; o arquivo da fonte antiga fica só no histórico do Git.

## Origem
- Repositório: https://github.com/DanielLiberato/Harpa-Crista-JSON-640-Hinos-Completa
- Commit fixado: `e8ff5ca2f9c9e7d9892c0c68f2ad45eea3273127` (04/11/2025)
- URL fixa: https://raw.githubusercontent.com/DanielLiberato/Harpa-Crista-JSON-640-Hinos-Completa/e8ff5ca2f9c9e7d9892c0c68f2ad45eea3273127/harpa_crista_640_hinos.json
- Baixado em: 30/12/2026

## Conferência
- Tamanho: 528538 bytes
- SHA-256: `cf33d6921626458c6df8e2bf859bc747300ce56b1d687a9379028b643847728d`
- Registros: 640 hinos (chaves `"1"` a `"640"`), mais a chave `"-1"` de metadado
- O `.gitattributes` marca o arquivo como `-text`: o Git não mexe em fim de linha e o hash continua igual após o checkout.

Para conferir (PowerShell): `(Get-FileHash data\harpa_crista_640_hinos.json -Algorithm SHA256).Hash`

## Formato (resumo)
JSON em UTF-8 sem BOM, com fim de linha CRLF. A raiz é um objeto cuja chave é o número do hino, e cada hino tem:
- `hino`: título, no formato `N - Título` (N igual à chave);
- `coro`: texto do coro (vazio quando o hino não tem);
- `verses`: objeto com as estrofes, em chaves numéricas.

As linhas de um bloco são separadas por `<br>`. A chave `"-1"` é metadado e é ignorada.

O arquivo é a fonte bruta: limpeza, autoria, título e expansão do coro são feitos pelo importador, não aqui. **Nunca edite o arquivo à mão.**

## Estrutura da fonte anterior
`estrutura-fonte-anterior.csv` (`numero;estrofes;coros`) guarda só números: quantas estrofes e quantos coros distintos cada hino tinha com a fonte antiga. Foi gerado uma vez (T01 da feature 007), por consulta só de contagens ao banco carregado com a fonte antiga, antes da primeira importação da fonte nova. O importador usa o arquivo para listar no relatório os hinos que mudaram de estrutura; ele não deve ser gerado de novo a partir do banco atual.

## Licença
Nenhuma licença declarada na fonte. O uso foi aceito pelo Gerente (repositório público); os riscos de licença e de direitos autorais da CPAD estão registrados na constituição e nas specs.

## Como reimportar
Com o banco no ar (`.\dev`), rode `.\importar-hinos`. O comando é repetível: hinos sem mudança não são reescritos. O relatório fica em `.dev/importacao-hinos.md` (fora do Git).

## Como trocar de versão
1. Baixar o arquivo de outro commit da fonte (URL fixa com o novo hash do commit) para uma pasta vazia e conferir o SHA-256.
2. Copiar os bytes sem alteração para `data\harpa_crista_640_hinos.json`.
3. Atualizar este README (commit, data, tamanho, SHA-256, número de registros).
4. Rodar `.\importar-hinos` e revisar o relatório.

# Dados dos hinos (fonte externa)

Arquivo `hinos-v3.json`: texto dos 640 hinos da Harpa Cristã, usado pela feature 004 (importador) para popular o banco.

## Origem
- Repositório: https://github.com/Adonias1992/harpa-crista-canal
- Commit fixado: `9cca3c0f8383fbc88b4dfa93f7d8b8558267fa6c` (18/12/2026)
- URL fixa: https://raw.githubusercontent.com/Adonias1992/harpa-crista-canal/9cca3c0f8383fbc88b4dfa93f7d8b8558267fa6c/hinos-v3.json
- Baixado em: 21/12/2026

## Conferência
- Tamanho: 531160 bytes
- SHA-256: `8980c5a80e911d905822203b811118ccbb99170cdf1cfd024c6456b07e1f2e3a`
- Registros: 640 (campo `n` de 1 a 640, sem repetição)
- O `.gitattributes` marca o arquivo como `-text`: o Git não mexe em fim de linha e o hash continua igual após o checkout.

Para conferir (PowerShell): `(Get-FileHash data\hinos-v3.json -Algorithm SHA256).Hash`

## Formato (resumo)
JSON em UTF-8, lista de registros `{ n, title, groups }`, onde cada item de `groups` é `{ type, num, lines }`:
- `n`: número do hino;
- `title`: título;
- `type`: `v` (estrofe) ou `c` (coro);
- `num`: número da estrofe (pode ser nulo);
- `lines`: lista de linhas de texto.

O arquivo é a fonte bruta: limpeza, autoria, título e expansão do coro são feitos pelo importador, não aqui.

## Licença
Nenhuma licença declarada na fonte. O uso foi aceito pelo Gerente (repositório público); os riscos de licença e de direitos autorais da CPAD estão registrados na constituição e na spec da feature 004.

## Como reimportar
Com o banco no ar (`.\dev`), rode `.\importar-hinos`. O comando é repetível: hinos sem mudança não são reescritos. O relatório fica em `.dev/importacao-hinos.md` (fora do Git).

## Como trocar de versão
1. Baixar o arquivo de outro commit da fonte (URL fixa com o novo hash do commit) para `data\hinos-v3.json`.
2. Atualizar este README (commit, data, tamanho, SHA-256, número de registros).
3. Rodar `.\importar-hinos` e revisar o relatório.

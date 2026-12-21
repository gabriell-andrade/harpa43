# Dicionário pt-BR (Hunspell)

Arquivos `pt_BR.aff` e `pt_BR.dic`: dicionário ortográfico do português do Brasil em formato Hunspell, projeto VERO (Verificador Ortográfico Livre, versão 3.2 segundo o README do projeto), o mesmo que o LibreOffice distribui. Usado pela feature 006 (revisão das letras) para achar palavras fora do dicionário. Não vai para o banco nem para o app em execução.

## Origem
- Repositório: https://github.com/LibreOffice/dictionaries (pasta `pt_BR`)
- Commit fixado: `1e848fbddd7fd8e03fb696ecc03ee1068fab141c` (13/06/2026)
- URL fixa (.aff): https://raw.githubusercontent.com/LibreOffice/dictionaries/1e848fbddd7fd8e03fb696ecc03ee1068fab141c/pt_BR/pt_BR.aff
- URL fixa (.dic): https://raw.githubusercontent.com/LibreOffice/dictionaries/1e848fbddd7fd8e03fb696ecc03ee1068fab141c/pt_BR/pt_BR.dic
- Baixado em: 21/12/2026

## Conferência
| Arquivo | Tamanho (bytes) | SHA-256 |
|---|---|---|
| `pt_BR.aff` | 979792 | `21d8ad2a769a60e17e2b5ea4ef11d4d593a58b9e2a82d642ef82d6a4c5523865` |
| `pt_BR.dic` | 4477695 | `a38bfb26b68ece2834e79fe83e48d5792652970ace12db89d1b9674bf9933183` |

- Os dois arquivos são UTF-8 **com BOM** (`EF BB BF` no início), como na origem. O leitor do backend precisa tolerar o BOM.
- O `.gitattributes` marca `data/dicionario/*` como `-text`: o Git não mexe em fim de linha e os hashes continuam iguais após o checkout.

Para conferir (PowerShell): `(Get-FileHash data\dicionario\pt_BR.dic -Algorithm SHA256).Hash`

## Licença
Conferida no `README_pt_BR.txt` da origem: o VERO é licenciado sob a GNU Lesser General Public License versão 3 (LGPLv3) e a Mozilla Public License (MPL), à escolha. Ambas permitem redistribuir os arquivos sem modificação dentro do repositório, desde que a origem e a licença sejam mantidas (registradas aqui). Os arquivos não foram alterados. O texto completo e os colaboradores estão em https://github.com/LibreOffice/dictionaries/blob/1e848fbddd7fd8e03fb696ecc03ee1068fab141c/pt_BR/README_pt_BR.txt.

## Como trocar de versão
1. Baixar `.aff` e `.dic` de outro commit da origem (URL fixa com o novo hash) para esta pasta.
2. Atualizar este README (commit, data, tamanhos, SHA-256).
3. Rodar a revisão (`.\revisar-letras`) e conferir a contagem de achados de ortografia.

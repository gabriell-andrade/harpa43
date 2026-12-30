-- Remove os hinos de exemplo da V3 (7 e 467) somente em banco que não tem nenhum outro hino.
-- Em banco já importado nada é apagado: quem troca o texto é a importação.
-- Os blocos saem junto, pelo ON DELETE CASCADE de hymn_block.
DELETE FROM hymn
WHERE number IN (7, 467)
  AND NOT EXISTS (SELECT 1 FROM hymn WHERE number NOT IN (7, 467));

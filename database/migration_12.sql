USE skillswap;
-- Dates historiques inconnues conservées à NULL.
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'evaluations' AND column_name = 'date_evaluation'), 'DO 0', 'ALTER TABLE evaluations ADD date_evaluation DATETIME(6) NULL');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;

ALTER TABLE evaluations MODIFY date_evaluation DATETIME(6) NULL DEFAULT CURRENT_TIMESTAMP(6);

-- Compléments compatibles avec une installation de la première semaine.
USE skillswap;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'utilisateurs' AND column_name = 'actif'), 'DO 0', 'ALTER TABLE utilisateurs ADD actif BOOLEAN NOT NULL DEFAULT TRUE');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;

SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'echanges' AND column_name = 'statut' AND column_type LIKE '%ANNULE%'), 'DO 0', 'ALTER TABLE echanges MODIFY statut ENUM(''EN_ATTENTE'',''ACCEPTE'',''REFUSE'',''TERMINE'',''ANNULE'') NOT NULL DEFAULT ''EN_ATTENTE''');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;

SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'seances' AND column_name = 'annulee'), 'DO 0', 'ALTER TABLE seances ADD annulee BOOLEAN NOT NULL DEFAULT FALSE, ADD CONSTRAINT ck_annulation CHECK (annulee=0 OR (terminee=0 AND confirmation_enseignant=0 AND confirmation_apprenant=0))');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;

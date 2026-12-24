USE skillswap;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'objectifs' AND column_name = 'semaines'), 'DO 0', 'ALTER TABLE objectifs ADD semaines INT NULL');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'parcours_apprentissage' AND column_name = 'titre'), 'DO 0', 'ALTER TABLE parcours_apprentissage ADD titre VARCHAR(500)');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'parcours_apprentissage' AND column_name = 'description'), 'DO 0', 'ALTER TABLE parcours_apprentissage ADD description TEXT');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'parcours_apprentissage' AND column_name = 'origine'), 'DO 0', 'ALTER TABLE parcours_apprentissage ADD origine VARCHAR(100) NOT NULL DEFAULT ''LOCAL''');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'parcours_apprentissage' AND column_name = 'creation'), 'DO 0', 'ALTER TABLE parcours_apprentissage ADD creation DATETIME(6) DEFAULT CURRENT_TIMESTAMP(6)');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'etapes' AND column_name = 'objectif'), 'DO 0', 'ALTER TABLE etapes ADD objectif TEXT');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'etapes' AND column_name = 'exercice'), 'DO 0', 'ALTER TABLE etapes ADD exercice TEXT');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'etapes' AND column_name = 'minutes'), 'DO 0', 'ALTER TABLE etapes ADD minutes INT NOT NULL DEFAULT 60');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'etapes' AND column_name = 'debut'), 'DO 0', 'ALTER TABLE etapes ADD debut DATETIME(6)');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'etapes' AND column_name = 'fin'), 'DO 0', 'ALTER TABLE etapes ADD fin DATETIME(6)');
PREPARE migration FROM @ddl; EXECUTE migration; DEALLOCATE PREPARE migration;

-- Une suggestion pédagogique ne crée pas de compétence officielle dans le catalogue.
CREATE TABLE IF NOT EXISTS etape_competences (
 etape_id BIGINT NOT NULL,
 libelle VARCHAR(120) COLLATE utf8mb4_bin NOT NULL,
 PRIMARY KEY(etape_id,libelle),
 FOREIGN KEY(etape_id) REFERENCES etapes(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE OR REPLACE VIEW progression_parcours AS
 SELECT p.id, COALESCE(100.0*SUM(e.statut='TERMINEE')/NULLIF(COUNT(e.id),0),0) AS pourcentage
 FROM parcours_apprentissage p LEFT JOIN etapes e ON e.parcours_id=p.id GROUP BY p.id;

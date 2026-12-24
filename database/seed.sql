-- Données de démonstration uniquement. Les identifiants sont résolus par email et par nom.
SET NAMES utf8mb4;
USE skillswap;
START TRANSACTION;

-- Empreintes distinctes produites par utils.Passwords.hash.
-- Le déclencheur crée les portefeuilles. Un compte existant garde son mot de passe et son solde.
INSERT INTO utilisateurs (nom, email, mot_de_passe_hash, `role`)
SELECT 'Sara', 'sara@test.ma',
       'U22/LOWwzOdZGtw27ZWdtw==:sj3MwqCMenegaFZ4dp8FWEBE1eErFhzp/3Pi4j8kGMc=', 'ETUDIANT'
WHERE NOT EXISTS (SELECT 1 FROM utilisateurs WHERE email = 'sara@test.ma');

INSERT INTO utilisateurs (nom, email, mot_de_passe_hash, `role`)
SELECT 'Omar', 'omar@test.ma',
       'sgjHZlIKjI2ZD5r3JwCrlg==:tRLc5ksUlzi1pMuTQQou028+rWkzoPljJjq7IsYrZI8=', 'ETUDIANT'
WHERE NOT EXISTS (SELECT 1 FROM utilisateurs WHERE email = 'omar@test.ma');

INSERT INTO competences (nom, categorie)
SELECT demo.nom, demo.categorie
FROM (
    SELECT 'Java' AS nom, 'Programmation' AS categorie
    UNION ALL SELECT 'Python', 'Programmation'
    UNION ALL SELECT 'JavaScript', 'Web'
) AS demo
WHERE NOT EXISTS (SELECT 1 FROM competences c WHERE c.nom = demo.nom);

INSERT INTO utilisateur_competences (utilisateur_id, competence_id, type_competence, niveau)
SELECT u.id, c.id, demo.sens, demo.niveau
FROM (
    SELECT 'sara@test.ma' AS email, 'Java' AS nom, 'MAITRISEE' AS sens, 'AVANCE' AS niveau
    UNION ALL SELECT 'sara@test.ma', 'Python', 'RECHERCHEE', 'DEBUTANT'
    UNION ALL SELECT 'omar@test.ma', 'Python', 'MAITRISEE', 'AVANCE'
    UNION ALL SELECT 'omar@test.ma', 'Java', 'RECHERCHEE', 'DEBUTANT'
) AS demo
JOIN utilisateurs u ON u.email = demo.email
JOIN competences c ON c.nom = demo.nom
WHERE NOT EXISTS (
    SELECT 1 FROM utilisateur_competences uc
    WHERE uc.utilisateur_id = u.id AND uc.competence_id = c.id AND uc.type_competence = demo.sens
);

-- Même créneau que dans AppController, demain selon la date du serveur.
SET @demain = CURRENT_DATE + INTERVAL 1 DAY;
INSERT INTO disponibilites (utilisateur_id, debut, fin)
SELECT u.id, @demain + INTERVAL 9 HOUR, @demain + INTERVAL 17 HOUR
FROM utilisateurs u
WHERE u.email IN ('sara@test.ma', 'omar@test.ma')
  AND NOT EXISTS (
      SELECT 1 FROM disponibilites d
      WHERE d.utilisateur_id = u.id AND d.debut = @demain + INTERVAL 9 HOUR
        AND d.fin = @demain + INTERVAL 17 HOUR
  );

COMMIT;

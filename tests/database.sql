-- À exécuter dans la base jetable après les scénarios JDBC et la deuxième initialisation.
-- Une valeur fausse interrompt le client MySQL en mode batch.
CREATE TEMPORARY TABLE controles (
    nom VARCHAR(100) PRIMARY KEY,
    valide BOOLEAN NOT NULL CHECK (valide = TRUE)
);

INSERT INTO controles SELECT 'Comptes', COUNT(*) = 2 FROM utilisateurs;
INSERT INTO controles SELECT 'Catalogue', COUNT(*) = 3 FROM competences;
INSERT INTO controles SELECT 'Associations', COUNT(*) = 5 FROM utilisateur_competences;
INSERT INTO controles SELECT 'Disponibilites', COUNT(*) = 2 FROM disponibilites;
INSERT INTO controles SELECT 'Soldes conserves', COUNT(*) = 2 AND SUM(solde) = 80 AND SUM(points_bloques) = 0
    AND MIN(solde) = 20 AND MAX(solde) = 60 FROM portefeuilles;
INSERT INTO controles SELECT 'Echanges', COUNT(*) = 2 AND SUM(statut = 'TERMINE') = 2 FROM echanges;
INSERT INTO controles SELECT 'Seances', COUNT(*) = 3 AND SUM(terminee) = 3 AND SUM(points) = 20 FROM seances;
INSERT INTO controles SELECT 'Seances reciproques', COUNT(*) = 1 FROM seances a JOIN seances b
    ON a.echange_id = b.echange_id AND a.numero = 1 AND b.numero = 2
    AND a.enseignant_id = b.apprenant_id AND a.apprenant_id = b.enseignant_id
    AND a.competence_id <> b.competence_id AND b.date_seance = a.date_seance + INTERVAL 1 HOUR;
INSERT INTO controles SELECT 'Transfert unique', COUNT(*) = 2 AND SUM(montant) = 40
    AND SUM(type_transaction = 'TRANSFERT') = 1 AND SUM(type_transaction = 'BLOCAGE') = 1 FROM transactions;
INSERT INTO controles SELECT 'Progression', COUNT(*) = 3 AND SUM(statut = 'TERMINEE') = 2 FROM etapes;
INSERT INTO controles SELECT 'Evaluation unique', COUNT(*) = 1 AND MAX(note) = 5 FROM evaluations;
INSERT INTO controles SELECT 'Message', COUNT(*) = 1 FROM messages;

DELIMITER //
CREATE PROCEDURE tester_doublon()
BEGIN
    DECLARE refuse BOOLEAN DEFAULT FALSE;
    DECLARE CONTINUE HANDLER FOR 1062 SET refuse = TRUE;
    INSERT INTO transactions(seance_id,type_transaction,montant,portefeuille_source_id,portefeuille_destination_id)
        SELECT seance_id,type_transaction,montant,portefeuille_source_id,portefeuille_destination_id
        FROM transactions WHERE type_transaction = 'TRANSFERT';
    IF NOT refuse THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Transfert en double accepte';
    END IF;
END//
DELIMITER ;
CALL tester_doublon();
SELECT nom, valide FROM controles;

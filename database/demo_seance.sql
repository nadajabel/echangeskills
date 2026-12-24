-- Démonstration facultative. Crée une séance passée, à confirmer normalement.
-- Une seule préparation par jour pour ce binôme. Aucun horaire existant n'est déplacé.
USE skillswap;
SET TRANSACTION ISOLATION LEVEL READ COMMITTED;
START TRANSACTION;
SET @sara = (SELECT id FROM utilisateurs WHERE email='sara@test.ma' AND actif AND role='ETUDIANT');
SET @omar = (SELECT id FROM utilisateurs WHERE email='omar@test.ma' AND actif AND role='ETUDIANT');
SET @python = (SELECT id FROM competences WHERE nom='Python');
SET @hier = CURRENT_DATE - INTERVAL 1 DAY + INTERVAL 10 HOUR;
SELECT utilisateur_id FROM portefeuilles WHERE utilisateur_id IN (@sara,@omar) ORDER BY utilisateur_id FOR UPDATE;
INSERT INTO echanges(demandeur_id,destinataire_id,competence_id,type_echange,statut)
SELECT @sara,@omar,@python,'INDIRECT','ACCEPTE'
WHERE EXISTS (SELECT 1 FROM portefeuilles WHERE utilisateur_id=@sara AND solde>=20)
 AND EXISTS (SELECT 1 FROM utilisateur_competences WHERE utilisateur_id=@omar AND competence_id=@python AND type_competence='MAITRISEE')
 AND NOT EXISTS (SELECT 1 FROM seances WHERE (enseignant_id IN (@sara,@omar) OR apprenant_id IN (@sara,@omar))
 AND date_seance < @hier + INTERVAL 60 MINUTE AND date_seance + INTERVAL duree_minutes MINUTE > @hier);
SET @e = IF(ROW_COUNT()=1,LAST_INSERT_ID(),NULL);
INSERT INTO seances(echange_id,type_echange,numero,enseignant_id,apprenant_id,competence_id,date_seance,duree_minutes,points)
SELECT @e,'INDIRECT',1,@omar,@sara,@python,@hier,60,20 WHERE @e IS NOT NULL;
SET @s = IF(ROW_COUNT()=1,LAST_INSERT_ID(),NULL);
UPDATE portefeuilles SET solde=solde-20,points_bloques=points_bloques+20 WHERE utilisateur_id=@sara AND @s IS NOT NULL;
INSERT INTO transactions(seance_id,type_transaction,montant,portefeuille_source_id,portefeuille_destination_id)
SELECT @s,'BLOCAGE',20,@sara,@sara WHERE @s IS NOT NULL;
COMMIT;
SELECT COALESCE(CONCAT('Echange ',@e,' - seance 1, 20 SP bloques'), 'Aucun ajout : verifier solde, profils ou seance deja presente') AS demonstration;

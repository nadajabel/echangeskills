-- Vérifications en lecture seule. Aucune empreinte de mot de passe n'est affichée.
SET NAMES utf8mb4;
USE skillswap;
SHOW TABLES;
SELECT id, nom, email, `role` FROM utilisateurs ORDER BY id;
SELECT id, nom, categorie FROM competences ORDER BY id;

-- Les jointures externes gardent aussi les utilisateurs sans compétence.
SELECT u.nom, c.nom AS maitrise, uc.niveau
FROM utilisateurs u
LEFT JOIN utilisateur_competences uc ON uc.utilisateur_id = u.id AND uc.type_competence = 'MAITRISEE'
LEFT JOIN competences c ON c.id = uc.competence_id
ORDER BY u.nom, c.nom;

SELECT u.nom, c.nom AS recherche, uc.niveau
FROM utilisateurs u
LEFT JOIN utilisateur_competences uc ON uc.utilisateur_id = u.id AND uc.type_competence = 'RECHERCHEE'
LEFT JOIN competences c ON c.id = uc.competence_id
ORDER BY u.nom, c.nom;

SELECT u.nom, p.solde, p.points_bloques
FROM utilisateurs u LEFT JOIN portefeuilles p ON p.utilisateur_id = u.id
ORDER BY u.nom;

SELECT u.nom, d.debut, d.fin
FROM disponibilites d JOIN utilisateurs u ON u.id = d.utilisateur_id
ORDER BY d.debut, u.nom;

-- Même barème que MatchingService. Le bonus dépend de la présence d'une disponibilité future.
WITH candidats AS (
    SELECT partenaire.id, partenaire.nom,
           EXISTS (
               SELECT 1 FROM utilisateur_competences offre
               JOIN utilisateur_competences besoin ON besoin.competence_id = offre.competence_id
               WHERE offre.utilisateur_id = moi.id AND offre.type_competence = 'MAITRISEE'
                 AND besoin.utilisateur_id = partenaire.id AND besoin.type_competence = 'RECHERCHEE'
           ) AS reciproque,
           EXISTS (SELECT 1 FROM disponibilites d WHERE d.utilisateur_id = partenaire.id AND d.fin >= NOW() + INTERVAL 30 MINUTE AND d.fin >= d.debut + INTERVAL 30 MINUTE) AS disponible,
           (SELECT AVG(note) FROM evaluations WHERE destinataire_id=partenaire.id) AS reputation
    FROM utilisateurs moi
    JOIN utilisateurs partenaire ON partenaire.id <> moi.id AND partenaire.actif AND partenaire.`role` = 'ETUDIANT'
    JOIN utilisateur_competences uc ON uc.utilisateur_id = partenaire.id AND uc.type_competence = 'MAITRISEE'
    JOIN competences c ON c.id = uc.competence_id
    WHERE moi.email = 'sara@test.ma' AND c.nom = 'Python'
)
SELECT id, nom, IF(reciproque, 'DIRECT', 'INDIRECT') AS type_echange,
       50 + 30 * reciproque + 20 * disponible AS score
FROM candidats ORDER BY score DESC, reputation DESC, nom;

-- Ces deux résultats sont vides tant qu'aucune réservation ou aucun parcours n'est créé.
SELECT e.id AS echange, a.nom AS demandeur, b.nom AS destinataire, e.statut, e.type_echange,
       c.nom AS competence, r.nom AS retour, s.numero, s.date_seance, s.duree_minutes,
       prof.nom AS enseignant, eleve.nom AS apprenant, cs.nom AS competence_seance, s.points, s.terminee, s.annulee
FROM echanges e
JOIN utilisateurs a ON a.id = e.demandeur_id
JOIN utilisateurs b ON b.id = e.destinataire_id
JOIN competences c ON c.id = e.competence_id
LEFT JOIN competences r ON r.id = e.competence_retour_id
LEFT JOIN seances s ON s.echange_id = e.id
LEFT JOIN utilisateurs prof ON prof.id = s.enseignant_id
LEFT JOIN utilisateurs eleve ON eleve.id = s.apprenant_id
LEFT JOIN competences cs ON cs.id = s.competence_id
ORDER BY e.id, s.numero;

SELECT u.nom, o.description, p.id AS parcours, e.ordre, e.titre, e.statut
FROM parcours_apprentissage p
JOIN objectifs o ON o.id = p.objectif_id
JOIN utilisateurs u ON u.id = o.utilisateur_id
LEFT JOIN etapes e ON e.parcours_id = p.id
ORDER BY p.id, e.ordre;

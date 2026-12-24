-- SkillSwap, MySQL 8.4. Une réexécution conserve les tables existantes.
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS skillswap
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE skillswap;

CREATE TABLE IF NOT EXISTS utilisateurs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(120) NOT NULL,
    email VARCHAR(254) COLLATE utf8mb4_0900_as_ci NOT NULL UNIQUE,
    mot_de_passe_hash VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    `role` ENUM('ETUDIANT', 'ADMIN') NOT NULL DEFAULT 'ETUDIANT',
    CONSTRAINT ck_email CHECK (CHAR_LENGTH(TRIM(email)) > 0),
    -- Format de Passwords.java : sel de 16 octets et clé de 32 octets en Base64.
    CONSTRAINT ck_format_hash CHECK (
        CHAR_LENGTH(mot_de_passe_hash) = 69 AND
        REGEXP_LIKE(mot_de_passe_hash, '^[A-Za-z0-9+/]{22}==:[A-Za-z0-9+/]{43}=$')
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS portefeuilles (
    -- Identifiant partagé avec l'utilisateur, donc un seul portefeuille par compte.
    utilisateur_id BIGINT PRIMARY KEY,
    solde INT NOT NULL DEFAULT 40,
    points_bloques INT NOT NULL DEFAULT 0,
    FOREIGN KEY (utilisateur_id) REFERENCES utilisateurs(id),
    CONSTRAINT ck_solde CHECK (solde >= 0),
    CONSTRAINT ck_points_bloques CHECK (points_bloques >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TRIGGER IF NOT EXISTS creer_portefeuille
AFTER INSERT ON utilisateurs FOR EACH ROW
    INSERT INTO portefeuilles (utilisateur_id) VALUES (NEW.id);

CREATE TABLE IF NOT EXISTS competences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(120) NOT NULL UNIQUE,
    categorie VARCHAR(120) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS utilisateur_competences (
    utilisateur_id BIGINT NOT NULL,
    competence_id BIGINT NOT NULL,
    type_competence ENUM('MAITRISEE', 'RECHERCHEE') NOT NULL,
    niveau ENUM('DEBUTANT', 'INTERMEDIAIRE', 'AVANCE') NOT NULL,
    PRIMARY KEY (utilisateur_id, competence_id, type_competence),
    INDEX idx_matching (competence_id, type_competence, utilisateur_id),
    FOREIGN KEY (utilisateur_id) REFERENCES utilisateurs(id),
    FOREIGN KEY (competence_id) REFERENCES competences(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS disponibilites (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    utilisateur_id BIGINT NOT NULL,
    debut DATETIME(6) NOT NULL,
    fin DATETIME(6) NOT NULL,
    UNIQUE (utilisateur_id, debut, fin),
    FOREIGN KEY (utilisateur_id) REFERENCES utilisateurs(id),
    CONSTRAINT ck_disponibilite CHECK (fin > debut)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS echanges (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    demandeur_id BIGINT NOT NULL,
    destinataire_id BIGINT NOT NULL,
    competence_id BIGINT NOT NULL,
    competence_retour_id BIGINT,
    type_echange ENUM('DIRECT', 'INDIRECT') NOT NULL,
    statut ENUM('EN_ATTENTE', 'ACCEPTE', 'REFUSE', 'TERMINE') NOT NULL DEFAULT 'EN_ATTENTE',
    UNIQUE (id, type_echange),
    INDEX idx_demandes_emises (demandeur_id, statut),
    INDEX idx_demandes_recues (destinataire_id, statut),
    FOREIGN KEY (demandeur_id) REFERENCES utilisateurs(id),
    FOREIGN KEY (destinataire_id) REFERENCES utilisateurs(id),
    FOREIGN KEY (competence_id) REFERENCES competences(id),
    FOREIGN KEY (competence_retour_id) REFERENCES competences(id),
    CONSTRAINT ck_echange_utilisateurs CHECK (demandeur_id <> destinataire_id),
    CONSTRAINT ck_retour CHECK (
        (type_echange = 'DIRECT' AND competence_retour_id IS NOT NULL
                                  AND competence_retour_id <> competence_id)
        OR (type_echange = 'INDIRECT' AND competence_retour_id IS NULL)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS seances (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    echange_id BIGINT NOT NULL,
    type_echange ENUM('DIRECT', 'INDIRECT') NOT NULL,
    numero TINYINT NOT NULL,
    enseignant_id BIGINT NOT NULL,
    apprenant_id BIGINT NOT NULL,
    competence_id BIGINT NOT NULL,
    date_seance DATETIME(6) NOT NULL,
    duree_minutes INT NOT NULL DEFAULT 60,
    points INT NOT NULL,
    confirmation_enseignant BOOLEAN NOT NULL DEFAULT FALSE,
    confirmation_apprenant BOOLEAN NOT NULL DEFAULT FALSE,
    terminee BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (echange_id, numero),
    INDEX idx_enseignement (enseignant_id, date_seance),
    INDEX idx_apprentissage (apprenant_id, date_seance),
    -- Le type doit être celui de l'échange, même pour la séance de retour.
    FOREIGN KEY (echange_id, type_echange) REFERENCES echanges(id, type_echange),
    FOREIGN KEY (enseignant_id) REFERENCES utilisateurs(id),
    FOREIGN KEY (apprenant_id) REFERENCES utilisateurs(id),
    FOREIGN KEY (competence_id) REFERENCES competences(id),
    CONSTRAINT ck_participants CHECK (enseignant_id <> apprenant_id),
    CONSTRAINT ck_duree CHECK (duree_minutes > 0 AND MOD(duree_minutes, 30) = 0),
    CONSTRAINT ck_seance_tarif CHECK (
        (type_echange = 'DIRECT' AND numero IN (1, 2) AND points = 0)
        OR (type_echange = 'INDIRECT' AND numero = 1 AND points = (duree_minutes DIV 30) * 10)
    ),
    CONSTRAINT ck_confirmations CHECK (
        confirmation_enseignant IN (0, 1) AND confirmation_apprenant IN (0, 1)
        AND terminee IN (0, 1)
        AND (terminee = 0 OR (confirmation_enseignant = 1 AND confirmation_apprenant = 1))
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    seance_id BIGINT NOT NULL,
    type_transaction ENUM('BLOCAGE', 'TRANSFERT', 'REMBOURSEMENT') NOT NULL,
    montant INT NOT NULL,
    portefeuille_source_id BIGINT NOT NULL,
    portefeuille_destination_id BIGINT NOT NULL,
    date_transaction DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE (seance_id, type_transaction),
    INDEX idx_debits (portefeuille_source_id, date_transaction),
    INDEX idx_credits (portefeuille_destination_id, date_transaction),
    FOREIGN KEY (seance_id) REFERENCES seances(id),
    FOREIGN KEY (portefeuille_source_id) REFERENCES portefeuilles(utilisateur_id),
    FOREIGN KEY (portefeuille_destination_id) REFERENCES portefeuilles(utilisateur_id),
    CONSTRAINT ck_montant CHECK (montant > 0),
    CONSTRAINT ck_mouvement CHECK (
        (type_transaction = 'BLOCAGE' AND portefeuille_source_id = portefeuille_destination_id)
        OR (type_transaction = 'TRANSFERT' AND portefeuille_source_id <> portefeuille_destination_id)
        OR type_transaction = 'REMBOURSEMENT'
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS objectifs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    utilisateur_id BIGINT NOT NULL,
    description TEXT NOT NULL,
    niveau ENUM('DEBUTANT', 'INTERMEDIAIRE', 'AVANCE') NOT NULL,
    heures_par_semaine INT NOT NULL,
    FOREIGN KEY (utilisateur_id) REFERENCES utilisateurs(id),
    CONSTRAINT ck_description CHECK (REGEXP_LIKE(description, '[^[:space:]]')),
    CONSTRAINT ck_heures CHECK (heures_par_semaine > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS parcours_apprentissage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    objectif_id BIGINT NOT NULL,
    FOREIGN KEY (objectif_id) REFERENCES objectifs(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS etapes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    parcours_id BIGINT NOT NULL,
    ordre INT NOT NULL,
    titre VARCHAR(500) NOT NULL,
    statut ENUM('A_FAIRE', 'EN_COURS', 'TERMINEE') NOT NULL DEFAULT 'A_FAIRE',
    UNIQUE (parcours_id, ordre),
    FOREIGN KEY (parcours_id) REFERENCES parcours_apprentissage(id),
    CONSTRAINT ck_ordre CHECK (ordre > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS evaluations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    seance_id BIGINT NOT NULL,
    auteur_id BIGINT NOT NULL,
    destinataire_id BIGINT NOT NULL,
    note TINYINT NOT NULL,
    commentaire TEXT,
    UNIQUE (seance_id, auteur_id),
    FOREIGN KEY (seance_id) REFERENCES seances(id),
    FOREIGN KEY (auteur_id) REFERENCES utilisateurs(id),
    FOREIGN KEY (destinataire_id) REFERENCES utilisateurs(id),
    CONSTRAINT ck_note CHECK (note BETWEEN 1 AND 5),
    CONSTRAINT ck_evaluation_personnes CHECK (auteur_id <> destinataire_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    expediteur_id BIGINT NOT NULL,
    destinataire_id BIGINT NOT NULL,
    contenu TEXT NOT NULL,
    date_envoi DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_envois (expediteur_id, date_envoi),
    INDEX idx_receptions (destinataire_id, date_envoi),
    FOREIGN KEY (expediteur_id) REFERENCES utilisateurs(id),
    FOREIGN KEY (destinataire_id) REFERENCES utilisateurs(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

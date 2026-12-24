USE skillswap;
CREATE TABLE IF NOT EXISTS tickets_chat (
 utilisateur_id BIGINT PRIMARY KEY,
 empreinte BINARY(32) NOT NULL UNIQUE,
 expiration DATETIME(6) NOT NULL,
 consomme BOOLEAN NOT NULL DEFAULT FALSE,
 FOREIGN KEY(utilisateur_id) REFERENCES utilisateurs(id)
) ENGINE=InnoDB;

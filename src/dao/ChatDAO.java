package dao;

import utils.Passwords;

import java.security.SecureRandom;
import java.sql.*;
import java.util.HexFormat;
import java.util.Optional;

public record ChatDAO(JdbcDAO db) {
    // Seule l'empreinte du ticket est conservée, jamais le mot de passe réseau.
    public String ticket(long id, String password) throws SQLException {
        var hash = new java.util.ArrayList<String>();
        db.lire(
                "SELECT mot_de_passe_hash FROM utilisateurs WHERE id=? AND actif=1 AND"
                        + " role='ETUDIANT'",
                r -> hash.add(r.getString(1)),
                id);
        if (hash.isEmpty() || !Passwords.verify(password, hash.getFirst()))
            throw new IllegalArgumentException("Identifiants invalides");
        byte[] alea = new byte[32];
        new SecureRandom().nextBytes(alea);
        String valeur = HexFormat.of().formatHex(alea);
        db.transaction(
                () -> {
                    db.lire("SELECT id FROM utilisateurs WHERE id=? FOR UPDATE", r -> {}, id);
                    var existe = new java.util.ArrayList<Long>();
                    db.lire(
                            "SELECT utilisateur_id FROM tickets_chat WHERE utilisateur_id=?",
                            r -> existe.add(r.getLong(1)),
                            id);
                    if (existe.isEmpty())
                        db.ecrire(
                                "INSERT INTO tickets_chat(empreinte,expiration,utilisateur_id)"
                                        + " VALUES(UNHEX(SHA2(?,256)),NOW(6)+INTERVAL 30 SECOND,?)",
                                valeur,
                                id);
                    else
                        db.ecrire(
                                "UPDATE tickets_chat SET"
                                    + " empreinte=UNHEX(SHA2(?,256)),expiration=NOW(6)+INTERVAL 30"
                                    + " SECOND,consomme=0 WHERE utilisateur_id=?",
                                valeur,
                                id);
                });
        return valeur;
    }

    public Optional<Long> consommer(String ticket) throws SQLException {
        if (!ticket.matches("[a-f0-9]{64}")) return Optional.empty();
        var resultat = new java.util.ArrayList<Long>();
        db.transaction(
                () -> {
                    db.lire(
                            """
                            SELECT t.utilisateur_id FROM tickets_chat t JOIN utilisateurs u ON u.id=t.utilisateur_id
                            WHERE t.empreinte=UNHEX(SHA2(?,256)) AND NOT t.consomme AND t.expiration>NOW(6)
                            AND u.actif AND u.role='ETUDIANT' FOR UPDATE
                            """,
                            r -> resultat.add(r.getLong(1)),
                            ticket);
                    if (!resultat.isEmpty())
                        db.ecrire(
                                "UPDATE tickets_chat SET consomme=1 WHERE utilisateur_id=?",
                                resultat.getFirst());
                });
        return resultat.stream().findFirst();
    }

    public static void verifier(String contenu) {
        if (contenu.isBlank()
                || contenu.length() > 2000
                || contenu.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Message invalide (1 a 2000 caracteres)");
    }

    public void envoyer(long auteur, long cible, String contenu) throws SQLException {
        verifier(contenu);
        db.ecrire(
                """
                INSERT INTO messages(expediteur_id,destinataire_id,contenu)
                SELECT a.id,b.id,? FROM utilisateurs a JOIN utilisateurs b ON b.id=? AND b.actif AND b.role='ETUDIANT'
                WHERE a.id=? AND a.id<>b.id AND a.actif AND a.role='ETUDIANT'
                """,
                contenu,
                cible,
                auteur);
    }
}

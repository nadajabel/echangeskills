package dao;

import enums.*;

import model.*;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

// Les objets d'une même lecture partagent les mêmes références utilisateur et compétence.
public final class JdbcDAO {
    private final Connection db;

    public JdbcDAO(Connection db) {
        this.db = db;
    }

    @FunctionalInterface
    public interface Action {
        void executer() throws SQLException;
    }

    public void transaction(Action action) throws SQLException {
        if (!db.getAutoCommit()) throw new SQLException("Transaction imbriquee");
        db.setAutoCommit(false);
        try {
            action.executer();
            db.commit();
        } catch (SQLException | RuntimeException ex) {
            try {
                db.rollback();
            } catch (SQLException e) {
                ex.addSuppressed(e);
                db.close();
            }
            throw ex;
        } finally {
            if (!db.isClosed()) db.setAutoCommit(true);
        }
    }

    @FunctionalInterface
    interface Lecture {
        void lire(ResultSet ligne) throws SQLException;
    }

    void lire(String sql, Lecture lecture, Object... params) throws SQLException {
        try (var p = db.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) p.setObject(i + 1, params[i]);
            try (var rs = p.executeQuery()) {
                while (rs.next()) lecture.lire(rs);
            }
        }
    }

    long ecrire(String sql, Object... params) throws SQLException {
        try (var p = db.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < params.length; i++) p.setObject(i + 1, params[i]);
            if (p.executeUpdate() != 1) throw new SQLException("Ligne introuvable");
            try (var rs = p.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        }
    }

    public void charger(UtilisateurDAO users, CompetenceDAO skills, List<Echange> demandes)
            throws SQLException {
        lire(
                "SELECT id, nom, categorie FROM competences ORDER BY id",
                r -> {
                    long id = r.getLong(1);
                    skills.save(id, new Competence(id, r.getString(2), r.getString(3)));
                });
        lire(
                """
                SELECT u.id, u.nom, u.email, u.mot_de_passe_hash, u.role, p.solde, p.points_bloques,u.actif
                FROM utilisateurs u JOIN portefeuilles p ON p.utilisateur_id=u.id ORDER BY u.id
                """,
                r -> {
                    long id = r.getLong(1);
                    users.save(
                            id,
                            Utilisateur.restaurer(
                                    id,
                                    r.getString(2),
                                    r.getString(3),
                                    r.getString(4),
                                    Role.valueOf(r.getString(5)),
                                    new Portefeuille(r.getInt(6), r.getInt(7))));
                    users.findById(id).orElseThrow().activer(r.getBoolean(8));
                });
        lire(
                "SELECT utilisateur_id, competence_id, niveau, type_competence FROM"
                        + " utilisateur_competences",
                r ->
                        users.findById(r.getLong(1))
                                .orElseThrow()
                                .ajouterCompetence(
                                        new UtilisateurCompetence(
                                                skills.findById(r.getLong(2)).orElseThrow(),
                                                Niveau.valueOf(r.getString(3)),
                                                TypeCompetence.valueOf(r.getString(4)))));
        lire(
                "SELECT utilisateur_id, debut, fin FROM disponibilites",
                r ->
                        users.findById(r.getLong(1))
                                .orElseThrow()
                                .ajouterDisponibilite(
                                        new Disponibilite(
                                                r.getObject(2, LocalDateTime.class),
                                                r.getObject(3, LocalDateTime.class))));
        lire(
                "SELECT destinataire_id,AVG(note) FROM evaluations GROUP BY destinataire_id",
                r -> users.findById(r.getLong(1)).orElseThrow().reputation(r.getDouble(2)));
        var index = new LinkedHashMap<Long, Echange>();
        lire(
                "SELECT * FROM echanges ORDER BY id",
                r -> {
                    Long retour = r.getObject("competence_retour_id", Long.class);
                    var e =
                            new Echange(
                                    r.getLong("id"),
                                    users.findById(r.getLong("demandeur_id")).orElseThrow(),
                                    users.findById(r.getLong("destinataire_id")).orElseThrow(),
                                    skills.findById(r.getLong("competence_id")).orElseThrow(),
                                    retour == null ? null : skills.findById(retour).orElseThrow(),
                                    TypeEchange.valueOf(r.getString("type_echange")));
                    switch (Statut.valueOf(r.getString("statut"))) {
                        case ACCEPTE -> e.repondre(e.destinataire, true);
                        case REFUSE -> e.repondre(e.destinataire, false);
                        case ANNULE -> e.annuler();
                        case TERMINE -> e.terminer();
                        case EN_ATTENTE -> {}
                    }
                    index.put(e.id, e);
                });
        lire(
                "SELECT * FROM seances ORDER BY echange_id, numero",
                r -> {
                    var s =
                            new Seance(
                                    users.findById(r.getLong("enseignant_id")).orElseThrow(),
                                    users.findById(r.getLong("apprenant_id")).orElseThrow(),
                                    skills.findById(r.getLong("competence_id")).orElseThrow(),
                                    r.getObject("date_seance", LocalDateTime.class),
                                    r.getInt("duree_minutes"),
                                    r.getInt("points"));
                    if (r.getBoolean("confirmation_enseignant")) s.confirmer(s.enseignant);
                    if (r.getBoolean("confirmation_apprenant")) s.confirmer(s.apprenant);
                    if (r.getBoolean("annulee")) s.annuler();
                    if (r.getBoolean("terminee")) s.terminer();
                    index.get(r.getLong("echange_id")).seances.add(s);
                });
        demandes.addAll(index.values());
    }

    public void ajouterCompetence(Utilisateur u, UtilisateurCompetence c) throws SQLException {
        ecrire(
                "INSERT INTO"
                    + " utilisateur_competences(utilisateur_id,competence_id,niveau,type_competence)"
                    + " VALUES(?,?,?,?)",
                u.getId(),
                c.competence().id(),
                c.niveau().name(),
                c.type().name());
    }

    public void inscrire(String nom, String email, String hash) throws SQLException {
        ecrire(
                "INSERT INTO utilisateurs(nom,email,mot_de_passe_hash) VALUES (?,?,?)",
                nom,
                email,
                hash);
    }

    public void renommer(long id, String nom) throws SQLException {
        ecrire("UPDATE utilisateurs SET nom=? WHERE id=? AND actif=1", nom, id);
    }

    public void disponibilite(long id, Disponibilite d) throws SQLException {
        ecrire(
                "INSERT INTO disponibilites(utilisateur_id,debut,fin) VALUES(?,?,?)",
                id,
                d.debut(),
                d.fin());
    }

    public void annulation(Echange e) throws SQLException {
        int n = 0;
        for (var s : e.seances) {
            long id = idSeance(e, ++n);
            ecrire("UPDATE seances SET annulee=1 WHERE id=? AND annulee=0 AND terminee=0", id);
            if (s.points > 0) {
                solde(s.apprenant);
                mouvement(id, TypeTransaction.REMBOURSEMENT, s.points, s.apprenant, s.apprenant);
            }
        }
        statut(e);
    }

    public void creer(Echange e) throws SQLException {
        ecrire(
                """
                INSERT INTO echanges(demandeur_id,destinataire_id,competence_id,competence_retour_id,type_echange)
                VALUES(?,?,?,?,?)
                """,
                e.demandeur.getId(),
                e.destinataire.getId(),
                e.competence.id(),
                e.retour == null ? null : e.retour.id(),
                e.type.name());
    }

    // Verrouiller dans le même ordre avant de relire les créneaux, confirmations et soldes.
    public void verrouiller(Echange e) throws SQLException {
        if (db.getAutoCommit()) throw new SQLException("Transaction obligatoire");
        lire(
                "SELECT id FROM utilisateurs WHERE id IN (?,?) ORDER BY id FOR UPDATE",
                r -> {},
                e.demandeur.getId(),
                e.destinataire.getId());
        lire(
                "SELECT utilisateur_id FROM portefeuilles WHERE utilisateur_id IN (?,?) ORDER BY"
                        + " utilisateur_id FOR UPDATE",
                r -> {},
                e.demandeur.getId(),
                e.destinataire.getId());
        lire("SELECT id FROM echanges WHERE id=? FOR UPDATE", r -> {}, e.id);
    }

    public void statut(Echange e) throws SQLException {
        ecrire("UPDATE echanges SET statut=? WHERE id=?", e.getStatut().name(), e.id);
    }

    private void mouvement(
            long seance, TypeTransaction type, int points, Utilisateur source, Utilisateur cible)
            throws SQLException {
        ecrire(
                """
                INSERT INTO transactions(seance_id,type_transaction,montant,portefeuille_source_id,portefeuille_destination_id)
                VALUES(?,?,?,?,?)
                """,
                seance,
                type.name(),
                points,
                source.getId(),
                cible.getId());
    }

    private void solde(Utilisateur u) throws SQLException {
        var p = u.getPortefeuille();
        ecrire(
                "UPDATE portefeuilles SET solde=?,points_bloques=? WHERE utilisateur_id=?",
                p.getSolde(),
                p.getPointsBloques(),
                u.getId());
    }

    public void reservation(Echange e) throws SQLException {
        int numero = 0;
        for (Seance s : e.seances) {
            long id =
                    ecrire(
                            """
                            INSERT INTO seances(echange_id,type_echange,numero,enseignant_id,apprenant_id,competence_id,
                                                date_seance,duree_minutes,points) VALUES(?,?,?,?,?,?,?,?,?)
                            """,
                            e.id,
                            e.type.name(),
                            ++numero,
                            s.enseignant.getId(),
                            s.apprenant.getId(),
                            s.competence.id(),
                            s.date,
                            s.duree,
                            s.points);
            if (s.points > 0) {
                solde(s.apprenant);
                mouvement(id, TypeTransaction.BLOCAGE, s.points, s.apprenant, s.apprenant);
            }
        }
    }

    private long idSeance(Echange e, int numero) throws SQLException {
        var ids = new ArrayList<Long>();
        lire(
                "SELECT id FROM seances WHERE echange_id=? AND numero=?",
                r -> ids.add(r.getLong(1)),
                e.id,
                numero);
        return ids.getFirst();
    }

    public void confirmation(Echange e, int numero, Utilisateur u) throws SQLException {
        var s = e.seances.get(numero - 1);
        long id = idSeance(e, numero);
        String colonne = u == s.enseignant ? "confirmation_enseignant" : "confirmation_apprenant";
        ecrire(
                "UPDATE seances SET " + colonne + "=TRUE, terminee=? WHERE id=?",
                s.estTerminee(),
                id);
        if (s.estTerminee() && s.points > 0) {
            solde(s.apprenant);
            solde(s.enseignant);
            mouvement(id, TypeTransaction.TRANSFERT, s.points, s.apprenant, s.enseignant);
        }
        if (e.getStatut() == Statut.TERMINE) statut(e);
    }

    public void evaluer(Echange e, int numero, Utilisateur auteur, int note, String commentaire)
            throws SQLException {
        var s = e.seances.get(numero - 1);
        var cible = auteur == s.apprenant ? s.enseignant : s.apprenant;
        new Evaluation(s, auteur, cible, note, commentaire);
        ecrire(
                """
                INSERT INTO evaluations(seance_id,auteur_id,destinataire_id,note,commentaire)
                SELECT id,?,?,?,? FROM seances WHERE echange_id=? AND numero=? AND terminee AND NOT annulee
                AND ((enseignant_id=? AND apprenant_id=?) OR (apprenant_id=? AND enseignant_id=?))
                """,
                auteur.getId(),
                cible.getId(),
                note,
                commentaire,
                e.id,
                numero,
                auteur.getId(),
                cible.getId(),
                auteur.getId(),
                cible.getId());
    }

    public List<Message> messages(UtilisateurDAO users, long id) throws SQLException {
        var liste = new ArrayList<Message>();
        lire(
                "SELECT * FROM messages WHERE expediteur_id=? OR destinataire_id=? ORDER BY id",
                r ->
                        liste.add(
                                new Message(
                                        users.findById(r.getLong("expediteur_id")).orElseThrow(),
                                        users.findById(r.getLong("destinataire_id")).orElseThrow(),
                                        r.getString("contenu"),
                                        r.getObject("date_envoi", LocalDateTime.class))),
                id,
                id);
        return liste;
    }

    public List<Transaction> transactions(long id) throws SQLException {
        var liste = new ArrayList<Transaction>();
        lire(
                """
                SELECT t.montant,t.type_transaction,a.nom,b.nom,t.date_transaction FROM transactions t
                JOIN utilisateurs a ON a.id=t.portefeuille_source_id JOIN utilisateurs b ON b.id=t.portefeuille_destination_id
                WHERE a.id=? OR b.id=? ORDER BY t.id
                """,
                r ->
                        liste.add(
                                new Transaction(
                                        r.getInt(1),
                                        TypeTransaction.valueOf(r.getString(2)),
                                        r.getString(3),
                                        r.getString(4),
                                        r.getObject(5, LocalDateTime.class))),
                id,
                id);
        return liste;
    }
}

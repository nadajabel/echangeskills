package dao;

import java.sql.*;
import java.util.*;

public record AdminDAO(JdbcDAO db) {
    public boolean autorise(long id) throws SQLException {
        var lignes = new ArrayList<Long>();
        db.lire(
                "SELECT id FROM utilisateurs WHERE id=? AND role='ADMIN' AND actif",
                r -> lignes.add(r.getLong(1)),
                id);
        return !lignes.isEmpty();
    }

    public void activer(long id, boolean actif) throws SQLException {
        db.ecrire("UPDATE utilisateurs SET actif=? WHERE id=? AND role='ETUDIANT'", actif, id);
    }

    public void catalogue(long id, String nom, String categorie) throws SQLException {
        if (id == 0)
            db.ecrire("INSERT INTO competences(nom,categorie) VALUES(?,?)", nom, categorie);
        else db.ecrire("UPDATE competences SET nom=?,categorie=? WHERE id=?", nom, categorie, id);
    }

    public enum Liste {
        COMPTES("SELECT id,nom,email,role,actif FROM utilisateurs ORDER BY id"),
        CATALOGUE("SELECT id,nom,categorie FROM competences ORDER BY nom"),
        ECHANGES(
                "SELECT id,demandeur_id,destinataire_id,competence_id,type_echange,statut FROM"
                        + " echanges ORDER BY id DESC"),
        SEANCES(
                "SELECT"
                    + " id,echange_id,numero,date_seance,duree_minutes,enseignant_id,apprenant_id,terminee,annulee"
                    + " FROM seances ORDER BY date_seance DESC"),
        TRANSACTIONS(
                "SELECT"
                    + " id,seance_id,type_transaction,montant,portefeuille_source_id,portefeuille_destination_id,date_transaction"
                    + " FROM transactions ORDER BY id DESC"),
        AVIS(
                "SELECT id,seance_id,auteur_id,destinataire_id,note,commentaire,date_evaluation"
                        + " FROM evaluations ORDER BY id DESC");
        final String sql;

        Liste(String sql) {
            this.sql = sql;
        }
    }

    public List<String> liste(Liste type) throws SQLException {
        var lignes = new ArrayList<String>();
        db.lire(
                type.sql,
                r -> {
                    var texte = new StringJoiner(" | ");
                    for (int i = 1; i <= r.getMetaData().getColumnCount(); i++)
                        texte.add(r.getMetaData().getColumnLabel(i) + "=" + r.getString(i));
                    lignes.add(texte.toString());
                });
        return lignes;
    }

    public List<Integer> notes() throws SQLException {
        List<Integer> notes = new ArrayList<>();
        db.lire("SELECT note FROM evaluations", r -> notes.add(r.getInt(1)));
        return notes;
    }
}

package dao;

import enums.*;

import model.*;

import java.sql.SQLException;
import java.util.*;

public record ParcoursDAO(JdbcDAO db) {
    public record Fiche(long id, ParcoursApprentissage parcours) {}

    public void enregistrer(long user, ParcoursApprentissage p) throws SQLException {
        db.transaction(
                () -> {
                    var o = p.objectif();
                    long objectif =
                            db.ecrire(
                                    "INSERT INTO"
                                        + " objectifs(utilisateur_id,description,niveau,heures_par_semaine,semaines)"
                                        + " VALUES(?,?,?,?,?)",
                                    user,
                                    o.description(),
                                    o.niveau().name(),
                                    o.heuresParSemaine(),
                                    o.semaines());
                    long id =
                            db.ecrire(
                                    "INSERT INTO"
                                        + " parcours_apprentissage(objectif_id,titre,description,origine)"
                                        + " VALUES(?,?,?,?)",
                                    objectif,
                                    p.titre(),
                                    p.description(),
                                    p.origine());
                    for (var e : p.etapes()) {
                        long etape =
                                db.ecrire(
                                        "INSERT INTO"
                                            + " etapes(parcours_id,ordre,titre,objectif,exercice,minutes,statut)"
                                            + " VALUES(?,?,?,?,?,?,?)",
                                        id,
                                        e.ordre,
                                        e.titre,
                                        e.objectif,
                                        e.exercice,
                                        e.minutes,
                                        e.getStatut().name());
                        for (var nom : e.competences)
                            db.ecrire(
                                    "INSERT INTO etape_competences(etape_id,libelle) VALUES(?,?)",
                                    etape,
                                    nom);
                    }
                });
    }

    public List<Fiche> lister(long user) throws SQLException {
        var resultats = new ArrayList<Fiche>();
        db.lire(
                """
                SELECT p.id,o.description,o.niveau,o.heures_par_semaine,o.semaines,COALESCE(p.titre,o.description),COALESCE(p.description,''),p.origine
                FROM parcours_apprentissage p JOIN objectifs o ON o.id=p.objectif_id WHERE o.utilisateur_id=? ORDER BY p.id DESC
                """,
                r -> {
                    long id = r.getLong(1);
                    var objectif =
                            new Objectif(
                                    r.getString(2),
                                    Niveau.valueOf(r.getString(3)),
                                    r.getInt(4),
                                    r.getObject(5, Integer.class));
                    var noms = new HashMap<Long, List<String>>();
                    db.lire(
                            "SELECT e.id,c.libelle FROM etapes e JOIN etape_competences c ON"
                                    + " c.etape_id=e.id WHERE e.parcours_id=? ORDER BY c.libelle",
                            z ->
                                    noms.computeIfAbsent(z.getLong(1), cle -> new ArrayList<>())
                                            .add(z.getString(2)),
                            id);
                    var etapes = new ArrayList<Etape>();
                    db.lire(
                            "SELECT"
                                + " id,ordre,titre,statut,COALESCE(objectif,''),COALESCE(exercice,''),minutes"
                                + " FROM etapes WHERE parcours_id=? ORDER BY ordre",
                            z ->
                                    etapes.add(
                                            new Etape(
                                                    z.getInt(2),
                                                    z.getString(3),
                                                    StatutEtape.valueOf(z.getString(4)),
                                                    noms.getOrDefault(z.getLong(1), List.of()),
                                                    z.getString(5),
                                                    z.getString(6),
                                                    z.getInt(7))),
                            id);
                    resultats.add(
                            new Fiche(
                                    id,
                                    new ParcoursApprentissage(
                                            objectif,
                                            etapes,
                                            r.getString(6),
                                            r.getString(7),
                                            r.getString(8))));
                },
                user);
        return resultats;
    }

    public void avancer(long user, long id, int ordre, boolean terminer) throws SQLException {
        db.ecrire(
                """
                UPDATE etapes e JOIN parcours_apprentissage p ON p.id=e.parcours_id JOIN objectifs o ON p.objectif_id=o.id
                SET e.statut=?,e.debut=COALESCE(e.debut,NOW(6)),e.fin=IF(?,NOW(6),NULL)
                WHERE o.utilisateur_id=? AND p.id=? AND e.ordre=? AND e.statut<>'TERMINEE'
                """,
                terminer ? "TERMINEE" : "EN_COURS",
                terminer,
                user,
                id,
                ordre);
    }
}

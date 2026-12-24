package service;

import dao.*;

import enums.*;

import model.*;

import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

public final class AdminService {
    private final AdminDAO dao;
    private final Utilisateur acteur;

    public AdminService(JdbcDAO db, Utilisateur acteur) {
        this.dao = new AdminDAO(db);
        this.acteur = acteur;
    }

    private void verifier() throws SQLException {
        if (acteur == null
                || acteur.getRole() != Role.ADMIN
                || !acteur.actif()
                || !dao.autorise(acteur.getId()))
            throw new IllegalArgumentException("Acces administrateur refuse");
    }

    public List<String> liste(AdminDAO.Liste type, String recherche) throws SQLException {
        verifier();
        return dao.liste(type).stream()
                .filter(
                        x ->
                                x.toLowerCase(Locale.ROOT)
                                        .contains(recherche.toLowerCase(Locale.ROOT)))
                .toList();
    }

    public void activer(long id, boolean actif) throws SQLException {
        verifier();
        if (id == acteur.getId())
            throw new IllegalArgumentException("Modification de son propre compte interdite");
        dao.activer(id, actif);
    }

    public void catalogue(long id, String nom, String categorie) throws SQLException {
        verifier();
        dao.catalogue(id, AuthService.nomValide(nom), AuthService.nomValide(categorie));
    }

    public String statistiques(
            List<Utilisateur> users, List<Competence> catalogue, List<Echange> echanges)
            throws SQLException {
        verifier();
        var populaires =
                users.stream()
                        .flatMap(u -> u.getCompetences().stream())
                        .filter(c -> c.type() == TypeCompetence.RECHERCHEE)
                        .collect(
                                Collectors.groupingBy(
                                        c -> c.competence().nom(), Collectors.counting()))
                        .entrySet()
                        .stream()
                        .sorted(
                                Map.Entry.<String, Long>comparingByValue()
                                        .reversed()
                                        .thenComparing(Map.Entry.comparingByKey()))
                        .limit(5)
                        .toList();
        var types =
                echanges.stream()
                        .collect(Collectors.groupingBy(e -> e.type, Collectors.counting()));
        var seances = echanges.stream().flatMap(e -> e.seances.stream()).toList();
        var notes = dao.notes();
        return "Utilisateurs : "
                + users.size()
                + " dont actifs : "
                + users.stream().filter(Utilisateur::actif).count()
                + "\nCompetences : "
                + catalogue.size()
                + " | plus recherchees : "
                + populaires
                + "\nDirects : "
                + types.getOrDefault(TypeEchange.DIRECT, 0L)
                + " | indirects : "
                + types.getOrDefault(TypeEchange.INDIRECT, 0L)
                + "\nSeances terminees : "
                + seances.stream().filter(Seance::estTerminee).count()
                + " | annulees : "
                + seances.stream().filter(Seance::estAnnulee).count()
                + "\nMoyenne des avis : "
                + (notes.isEmpty()
                        ? "aucun avis"
                        : String.format(
                                "%.2f/5",
                                notes.stream()
                                        .collect(Collectors.averagingInt(Integer::intValue))));
    }
}

package controller;

import dao.*;

import model.*;

import service.AdminService;

import view.ConsoleView;

import java.sql.SQLException;
import java.util.List;

public record AdminController(ConsoleView v, AdminService service) {
    private void afficher(AdminDAO.Liste liste, String recherche) throws SQLException {
        var lignes = service.liste(liste, recherche);
        if (lignes.isEmpty()) v.afficher("Aucun resultat");
        else lignes.forEach(v::afficher);
    }

    public boolean action(UtilisateurDAO users, CompetenceDAO skills, List<Echange> demandes)
            throws SQLException {
        v.afficher(
                """
                === SkillSwap - ADMINISTRATION ===
                1 Utilisateurs et comptes  | 2 Catalogue
                3 Echanges                 | 4 Seances
                5 Transactions             | 6 Evaluations
                7 Statistiques generales   | 0 Deconnexion\
                """);
        switch (v.lire("Choix : ")) {
            case "0" -> {
                return false;
            }
            case "1" -> {
                afficher(AdminDAO.Liste.COMPTES, v.lire("Nom ou email (entree pour tous) : "));
                String id = v.lire("ID a modifier (entree pour retour) : ");
                if (!id.isBlank()) {
                    String choix = v.lire("A Activer | D Desactiver | 0 Retour : ");
                    if ("A".equalsIgnoreCase(choix) || "D".equalsIgnoreCase(choix)) {
                        service.activer(Long.parseLong(id), choix.equalsIgnoreCase("A"));
                        v.afficher("Compte mis a jour");
                    }
                }
            }
            case "2" -> {
                afficher(AdminDAO.Liste.CATALOGUE, "");
                String id = v.lire("ID a modifier, 0 ajouter, entree pour retour : ");
                if (!id.isBlank()) {
                    service.catalogue(Long.parseLong(id), v.lire("Nom : "), v.lire("Categorie : "));
                    v.afficher("Catalogue mis a jour");
                }
            }
            case "3" -> afficher(AdminDAO.Liste.ECHANGES, "");
            case "4" -> afficher(AdminDAO.Liste.SEANCES, "");
            case "5" -> afficher(AdminDAO.Liste.TRANSACTIONS, "");
            case "6" -> afficher(AdminDAO.Liste.AVIS, "");
            case "7" ->
                    v.afficher(service.statistiques(users.findAll(), skills.findAll(), demandes));
            default -> v.afficher("Choix invalide");
        }
        return true;
    }
}

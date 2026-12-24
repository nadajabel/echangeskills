package controller;

import dao.*;
import dao.ParcoursDAO.Fiche;

import enums.*;

import model.*;

import service.*;

import view.ConsoleView;

import java.sql.SQLException;
import java.util.*;

final class ParcoursController {
    private final ConsoleView v;
    private final ParcoursDAO dao;
    private final AgentIA ia = new AgentIA();
    private final Map<Long, List<Fiche>> memoire = new HashMap<>();

    ParcoursController(ConsoleView v, JdbcDAO db) {
        this.v = v;
        dao = db == null ? null : new ParcoursDAO(db);
    }

    private int nombre(String texte) {
        return Integer.parseInt(v.lire(texte));
    }

    public void creer(
            Utilisateur u, UtilisateurDAO users, CompetenceDAO skills, ParcoursApprentissage ancien)
            throws SQLException {
        String objectif =
                ancien == null
                        ? v.lire("Objectif (sans donnees personnelles) : ")
                        : ancien.objectif().description();
        if (ancien != null)
            v.afficher(
                    "Adaptation de "
                            + objectif
                            + " : nouveau niveau et nouveau rythme, original conserve.");
        var niveau =
                Niveau.valueOf(
                        v.lire("Niveau (DEBUTANT/INTERMEDIAIRE/AVANCE) : ")
                                .toUpperCase(Locale.ROOT));
        int heures = nombre("Heures/semaine : ");
        String cible = v.lire("Semaines cibles (entree si libre) : ");
        var o =
                new Objectif(
                        objectif, niveau, heures, cible.isBlank() ? null : Integer.valueOf(cible));
        IAClient client = null;
        if (OpenAIClient.configure()
                && v.lire(
                                "Envoyer objectif, niveau, rythme et competences a OpenAI (payant,"
                                        + " o/n) ? ")
                        .equalsIgnoreCase("o")) {
            try {
                client = OpenAIClient.environnement();
            } catch (IllegalArgumentException ex) {
                v.afficher(ex.getMessage());
            }
        }
        var p = ia.generer(o, u.getCompetences(), client);
        if (dao == null) {
            var liste = memoire.computeIfAbsent(u.getId(), k -> new ArrayList<>());
            liste.addFirst(new Fiche(liste.size() + 1, p));
        } else dao.enregistrer(u.getId(), p);
        afficher(p, u, users, skills);
    }

    private void afficher(
            ParcoursApprentissage p, Utilisateur u, UtilisateurDAO users, CompetenceDAO skills) {
        v.afficher(p.resume() + "\n" + p.description());
        var matching = new MatchingService(users);
        for (var e : p.etapes()) {
            v.afficher(e.toString());
            for (String nom : e.competences) {
                var c =
                        skills.findAll().stream()
                                .filter(x -> x.nom().equalsIgnoreCase(nom))
                                .findFirst();
                var resultats = c.map(x -> matching.recommander(u, x)).orElse(List.of());
                if (resultats.isEmpty()) v.afficher("  " + nom + " : aucun enseignant disponible");
                for (var r : resultats)
                    v.afficher(
                            "  "
                                    + nom
                                    + " (ID "
                                    + c.orElseThrow().id()
                                    + ") : "
                                    + r.details(c.orElseThrow())
                                    + " | demande via 5");
            }
        }
    }

    public void consulter(Utilisateur u, UtilisateurDAO users, CompetenceDAO skills)
            throws SQLException {
        var fiches =
                dao == null ? memoire.getOrDefault(u.getId(), List.of()) : dao.lister(u.getId());
        if (fiches.isEmpty()) {
            v.afficher("Aucun parcours");
            return;
        }
        fiches.forEach(f -> v.afficher(f.id() + " - " + f.parcours().resume()));
        long id = Long.parseLong(v.lire("ID parcours : "));
        var p = fiches.stream().filter(f -> f.id() == id).findFirst().orElseThrow().parcours();
        afficher(p, u, users, skills);
        String action =
                v.lire("C Commencer | T Terminer | R Restantes | A Adapter | 0 Retour : ")
                        .toUpperCase(Locale.ROOT);
        if (action.equals("A")) {
            creer(u, users, skills, p);
            return;
        }
        if (action.equals("R")) {
            p.etapes().stream()
                    .filter(e -> e.getStatut() != StatutEtape.TERMINEE)
                    .forEach(System.out::println);
            return;
        }
        if (!List.of("T", "C").contains(action)) return;
        int ordre = nombre("Numero etape : ");
        var e = p.etapes().stream().filter(x -> x.ordre == ordre).findFirst().orElseThrow();
        if (e.getStatut() == StatutEtape.TERMINEE)
            throw new IllegalArgumentException("Etape terminee");
        boolean fin = action.equals("T");
        if (dao != null) dao.avancer(u.getId(), id, ordre, fin);
        if (fin) e.terminer();
        else e.commencer();
        v.afficher("Progression : " + p.calculerProgression() + " %");
    }
}

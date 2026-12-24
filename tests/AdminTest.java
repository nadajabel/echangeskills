import controller.AppController;

import dao.*;

import enums.*;

import model.*;

import service.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class AdminTest extends SmokeTest {
    public static void main(String[] args) throws Exception {
        TestDates.verifierBase();
        try (var db = Connexion.ouvrir()) {
            var dao = new JdbcDAO(db);
            var users = new UtilisateurDAO();
            var skills = new CompetenceDAO();
            var echanges = new ArrayList<Echange>();
            dao.charger(users, skills, echanges);
            var sara = users.findById(1L).orElseThrow();
            check(sara.reputation() == 5.0);
            var omar = users.findById(2L).orElseThrow();
            var chat = new CommunicationService();
            var s = echanges.getFirst().seances.getFirst();
            refuse(() -> chat.evaluer(s, sara, 0, "a"));
            refuse(() -> chat.evaluer(s, sara, 6, "a"));
            refuse(
                    () ->
                            chat.evaluer(
                                    new Seance(omar, sara, s.competence, s.date, 60, 20),
                                    sara,
                                    5,
                                    "a"));
            chat.evaluer(s, sara, 4, "a");
            refuse(() -> chat.evaluer(s, sara, 5, "a"));
            try {
                new AdminService(dao, sara).activer(2, false);
                throw new AssertionError();
            } catch (IllegalArgumentException ok) {
                check(ok.getMessage().contains("refuse"));
            }
            var secret = UUID.randomUUID().toString();
            var auth = new AuthService(users);
            auth.inscrire("Essai", "essai@example.org", secret, dao);
            try {
                auth.inscrire("Essai", "ESSAI@example.org", secret, dao);
                throw new AssertionError();
            } catch (java.sql.SQLException ok) {
                check(ok.getErrorCode() == 1062);
            }
            try (var p =
                    db.prepareStatement(
                            "INSERT INTO utilisateurs(nom,email,mot_de_passe_hash,role)"
                                    + " VALUES('Test','controle@example.org',?,'ADMIN')")) {
                p.setString(1, utils.Passwords.hash(secret));
                p.executeUpdate();
            }
            dao.charger(users, skills, new ArrayList<>());
            var admin = auth.login("controle@example.org", secret).orElseThrow();
            var etudiant = auth.login("essai@example.org", secret).orElseThrow();
            check(etudiant.etudiantActif() && etudiant.getPortefeuille().getSolde() == 40);
            check(auth.login("essai@example.org", "incorrect").isEmpty());
            var service = new AdminService(dao, admin);
            service.activer(etudiant.getId(), false);
            dao.charger(users, skills, new ArrayList<>());
            check(auth.login("essai@example.org", secret).isEmpty());
            service.activer(etudiant.getId(), true);
            dao.renommer(etudiant.getId(), "Essai renomme");
            var date = java.time.LocalDate.now().plusDays(2).atTime(10, 0);
            dao.disponibilite(etudiant.getId(), new Disponibilite(date, date.plusMinutes(90)));
            dao.charger(users, skills, new ArrayList<>());
            var retour = auth.login("essai@example.org", secret).orElseThrow();
            check(
                    retour.getNom().equals("Essai renomme")
                            && retour.getDisponibilites().getFirst().debut().equals(date));
            service.catalogue(0, "Kotlin", "Programmation");
            check(service.liste(AdminDAO.Liste.CATALOGUE, "kotlin").size() == 1);
            check(
                    service.statistiques(users.findAll(), skills.findAll(), echanges)
                            .contains("Seances terminees : 3"));
            var entree = System.in;
            var sortie = System.out;
            var log = new ByteArrayOutputStream();
            try {
                System.setIn(
                        new ByteArrayInputStream(
                                ("controle@example.org\n" + secret + "\n7\n0\n0\n")
                                        .getBytes(StandardCharsets.UTF_8)));
                System.setOut(new PrintStream(log));
                new AppController(dao).run();
            } finally {
                System.setIn(entree);
                System.setOut(sortie);
            }
            check(
                    log.toString().contains("ADMINISTRATION")
                            && log.toString().contains("Utilisateurs : 4"));
        }
        System.out.println("TEST OK - inscription, roles, menu admin, avis et statistiques");
    }
}

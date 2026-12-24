import dao.*;

import enums.*;

import model.*;

import service.*;

import java.time.*;
import java.util.*;

public class MetierTest extends SmokeTest {
    public static void main(String[] args) throws Exception {
        var dao = new UtilisateurDAO();
        var auth = new AuthService(dao);
        for (String nom : List.of("Sara", "Omar", "Amal", "Ali"))
            auth.inscrire(nom, nom + "@test.ma", "exemple-Test!", null);
        var a = dao.findById(1L).orElseThrow();
        var b = dao.findById(2L).orElseThrow();
        var c = dao.findById(3L).orElseThrow();
        var d = dao.findById(4L).orElseThrow();
        check(a.etudiantActif());
        check(auth.login("SARA@test.ma", "incorrect").isEmpty());
        var java = new Competence(1L, "Java", "Dev");
        var py = new Competence(2L, "Python", "Dev");
        a.ajouterCompetence(
                new UtilisateurCompetence(java, Niveau.AVANCE, TypeCompetence.MAITRISEE));
        b.ajouterCompetence(
                new UtilisateurCompetence(java, Niveau.DEBUTANT, TypeCompetence.RECHERCHEE));
        var matin = LocalDate.now().plusDays(1).atTime(9, 0);
        for (var u : List.of(b, c, d)) {
            u.ajouterCompetence(
                    new UtilisateurCompetence(py, Niveau.AVANCE, TypeCompetence.MAITRISEE));
            u.ajouterDisponibilite(new Disponibilite(matin, matin.plusHours(2)));
        }
        c.reputation(4);
        d.reputation(5);
        var svc = new MatchingService(dao);
        var scores = svc.rechercherPartenaires(a, py, true);
        check(
                scores.equals(svc.rechercherPartenaires(a, py, false))
                        && scores.getFirst().score() == 100
                        && scores.getFirst().type() == TypeEchange.DIRECT);
        check(
                scores.get(1).candidat() == d
                        && scores.get(1).type() == TypeEchange.INDIRECT
                        && scores.get(1).score() == 70);
        d.activer(false);
        check(svc.recommander(a, py).size() == 2);
        check(auth.login(d.getEmail(), "exemple-Test!").isEmpty());
        var service = new EchangeService();
        refuse(() -> service.creer(a, a, java, null, TypeEchange.INDIRECT));
        var e = service.creer(a, b, py, null, TypeEchange.INDIRECT);
        refuse(() -> e.repondre(c, true));
        e.repondre(b, true);
        refuse(() -> service.reserver(e, matin));
        a.ajouterDisponibilite(new Disponibilite(matin, matin.plusHours(2)));
        service.reserver(e, matin);
        refuse(() -> service.annuler(e, c));
        refuse(() -> service.confirmer(e, e.seances.getFirst(), c));
        var h1 = utils.Passwords.hash("test");
        var h2 = utils.Passwords.hash("test");
        check(!h1.equals(h2) && utils.Passwords.verify("test", h1));
        System.out.println("TEST OK - authentification, droits, classement et parallelisme");
    }
}

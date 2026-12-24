import enums.*;

import model.*;

import service.*;

import java.time.*;
import java.util.List;

public class SmokeTest {
    static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    static void refuse(Runnable test) {
        try {
            test.run();
            throw new AssertionError("Action acceptee");
        } catch (exception.MetierException | IllegalArgumentException attendu) {
        }
    }

    public static void main(String[] args) throws Exception {
        var a = new Utilisateur(1L, "A", "a", "p", Role.ETUDIANT);
        var b = new Utilisateur(2L, "B", "b", "p", Role.ETUDIANT);
        var c = new Competence(1L, "Java", "Dev");
        var r = new Competence(2L, "SQL", "Dev");
        b.ajouterCompetence(new UtilisateurCompetence(c, Niveau.AVANCE, TypeCompetence.MAITRISEE));
        a.ajouterCompetence(new UtilisateurCompetence(r, Niveau.AVANCE, TypeCompetence.MAITRISEE));
        b.ajouterCompetence(
                new UtilisateurCompetence(r, Niveau.DEBUTANT, TypeCompetence.RECHERCHEE));
        var d = LocalDate.now().plusDays(1).atTime(9, 0);
        for (var u : List.of(a, b)) u.ajouterDisponibilite(new Disponibilite(d, d.plusHours(6)));
        var svc = new EchangeService();
        var e = svc.creer(a, b, c, null, TypeEchange.INDIRECT);
        refuse(() -> svc.reserver(e, d));
        e.repondre(b, true);
        refuse(() -> svc.reserver(e, a, d, 0));
        refuse(() -> svc.reserver(e, a, d, 45));
        refuse(() -> svc.reserver(e, a, d, 150));
        refuse(() -> svc.reserver(e, b, d, 30));
        refuse(() -> svc.reserver(e, d.minusHours(1)));
        svc.reserver(e, d);
        var s = e.seances.getFirst();
        check(a.getPortefeuille().getPointsBloques() == 20);
        refuse(() -> svc.confirmer(e, s, a));
        var autre = svc.creer(a, b, c, null, TypeEchange.INDIRECT);
        autre.repondre(b, true);
        refuse(() -> svc.reserver(autre, d.plusMinutes(30)));
        svc.reserver(autre, a, d.plusHours(1), 30);
        svc.annuler(autre, b);
        refuse(() -> svc.annuler(autre, a));
        check(a.getPortefeuille().getSolde() == 20 && a.getPortefeuille().getPointsBloques() == 20);
        var direct = svc.creer(a, b, c, r, TypeEchange.DIRECT);
        direct.repondre(b, true);
        svc.reserver(direct, d.plusHours(1));
        var apres =
                new EchangeService(
                        List.of(e, direct),
                        Clock.offset(Clock.systemDefaultZone(), Duration.ofDays(2)));
        apres.confirmer(e, s, a);
        check(!s.estTerminee());
        refuse(() -> apres.confirmer(e, s, a));
        apres.confirmer(e, s, b);
        refuse(() -> apres.confirmer(e, s, b));
        check(
                a.getPortefeuille().getSolde() == 20
                        && b.getPortefeuille().getSolde() == 60
                        && s.estTerminee());
        for (var seance : direct.seances) {
            check(direct.getStatut() == Statut.ACCEPTE);
            apres.confirmer(direct, seance, a);
            apres.confirmer(direct, seance, b);
        }
        check(direct.getStatut() == Statut.TERMINE && apres.transactions().size() == 1);
        System.out.println(
                "TEST OK : seances, annulation, double confirmation et transfert unique");
    }
}

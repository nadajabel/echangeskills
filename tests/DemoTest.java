import dao.*;

import model.*;

import service.*;

import java.util.*;

public class DemoTest extends SmokeTest {
    public static void main(String[] args) throws Exception {
        TestDates.verifierBase();
        try (var db = Connexion.ouvrir()) {
            var dao = new JdbcDAO(db);
            var liste = new ArrayList<Echange>();
            dao.charger(new UtilisateurDAO(), new CompetenceDAO(), liste);
            var demo = liste.getLast();
            check(
                    demo.seances.size() == 1
                            && demo.demandeur.getPortefeuille().getPointsBloques() == 20);
            for (boolean sara : List.of(true, false)) {
                dao.transaction(
                        () -> {
                            dao.verrouiller(demo);
                            var etat = new ArrayList<Echange>();
                            dao.charger(new UtilisateurDAO(), new CompetenceDAO(), etat);
                            var e = etat.getLast();
                            var auteur = sara ? e.demandeur : e.destinataire;
                            new EchangeService(etat).confirmer(e, e.seances.getFirst(), auteur);
                            dao.confirmation(e, 1, auteur);
                        });
            }
            var etat = new ArrayList<Echange>();
            dao.charger(new UtilisateurDAO(), new CompetenceDAO(), etat);
            check(
                    etat.getLast().seances.getFirst().estTerminee()
                            && etat.getLast().demandeur.getPortefeuille().getPointsBloques() == 0);
            System.out.println("TEST OK - demonstration historique et confirmations reelles");
        }
    }
}

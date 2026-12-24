import dao.*;

import enums.*;

import model.*;

import service.*;

import java.sql.SQLException;
import java.util.*;

public class ParcoursTest extends SmokeTest {
    public static void main(String[] args) throws Exception {
        TestDates.verifierBase();
        try (var db = Connexion.ouvrir()) {
            var jdbc = new JdbcDAO(db);
            var dao = new ParcoursDAO(jdbc);
            var f = dao.lister(1).getFirst();
            check(f.parcours().etapes().getFirst().competences.contains("HTML/CSS"));
            check(dao.lister(2).isEmpty());
            try {
                dao.avancer(2, f.id(), 3, true);
                throw new AssertionError("Proprietaire");
            } catch (SQLException ok) {
                check(ok.getMessage().equals("Ligne introuvable"));
            }
            var users = new UtilisateurDAO();
            var skills = new CompetenceDAO();
            jdbc.charger(users, skills, new ArrayList<>());
            var match = new MatchingService(users);
            var sara = users.findById(1L).orElseThrow();
            var python = skills.findById(2L).orElseThrow();
            var liste = match.rechercherPartenaires(sara, python, true);
            check(liste.equals(match.rechercherPartenaires(sara, python, false)));
            check(match.recommander(sara, python).getFirst().candidat().getNom().equals("Omar"));
            check(match.recommander(sara, skills.findById(3L).orElseThrow()).isEmpty());
            var o = new Objectif("Python", Niveau.AVANCE, 6, 2);
            check(new ParcoursApprentissage(o, List.of()).calculerProgression() == 0);
            dao.enregistrer(2, new AgentIA().genererParcours(o));
        }
        try (var db = Connexion.ouvrir()) {
            var dao = new ParcoursDAO(new JdbcDAO(db));
            var f = dao.lister(2).getFirst();
            check(f.parcours().objectif().semaines() == 2);
            dao.avancer(2, f.id(), 1, false);
            check(
                    dao.lister(2).getFirst().parcours().etapes().getFirst().getStatut()
                            == StatutEtape.EN_COURS);
            for (var e : f.parcours().etapes()) dao.avancer(2, f.id(), e.ordre, true);
            check(dao.lister(2).getFirst().parcours().calculerProgression() == 100);
        }
        System.out.println("TEST OK - parcours, proprietaire, progression et recommandations");
    }
}

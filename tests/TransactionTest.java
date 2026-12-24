import dao.*;

import enums.*;

import exception.MetierException;

import model.*;

import service.*;

import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

public class TransactionTest extends SmokeTest {
    private static Echange lire(JdbcDAO db, long id, List<Echange> liste) throws SQLException {
        db.charger(new UtilisateurDAO(), new CompetenceDAO(), liste);
        return liste.stream().filter(e -> e.id == id).findFirst().orElseThrow();
    }

    private static boolean reserver(Echange choix, LocalDateTime date, CyclicBarrier depart)
            throws Exception {
        try (var connexion = Connexion.ouvrir()) {
            var dao = new JdbcDAO(connexion);
            depart.await(10, TimeUnit.SECONDS);
            dao.transaction(
                    () -> {
                        dao.verrouiller(choix);
                        var demandes = new ArrayList<Echange>();
                        var e = lire(dao, choix.id, demandes);
                        new EchangeService(demandes).reserver(e, e.demandeur, date, 60);
                        dao.reservation(e);
                    });
            return true;
        } catch (MetierException e) {
            if (!"Solde insuffisant".equals(e.getMessage())) throw e;
            return false;
        }
    }

    private static void annuler(JdbcDAO dao, Echange choix, boolean echec) throws SQLException {
        dao.transaction(
                () -> {
                    dao.verrouiller(choix);
                    var demandes = new ArrayList<Echange>();
                    var e = lire(dao, choix.id, demandes);
                    new EchangeService(demandes).annuler(e, e.destinataire);
                    dao.annulation(e);
                    // Une deuxième écriture identique doit échouer et annuler le premier
                    // remboursement.
                    if (echec) dao.annulation(e);
                });
    }

    public static void main(String[] args) throws Exception {
        TestDates.verifierBase();
        try (var connexion = Connexion.ouvrir()) {
            var dao = new JdbcDAO(connexion);
            var liste = new ArrayList<Echange>();
            var modele = lire(dao, 1, liste);
            var svc = new EchangeService(liste);
            for (int i = 0; i < 2; i++)
                dao.creer(
                        svc.creer(
                                modele.demandeur,
                                modele.destinataire,
                                modele.competence,
                                null,
                                TypeEchange.INDIRECT));
            var choix = new ArrayList<Echange>();
            dao.charger(new UtilisateurDAO(), new CompetenceDAO(), choix);
            var a = choix.get(2);
            var b = choix.get(3);
            for (var e : List.of(a, b)) {
                e.repondre(e.destinataire, true);
                dao.statut(e);
            }
            var d = a.demandeur.getDisponibilites().getFirst().debut();
            var depart = new CyclicBarrier(2);
            try (var pool = Executors.newFixedThreadPool(2)) {
                var fa = pool.submit(() -> reserver(a, d, depart));
                var fb = pool.submit(() -> reserver(b, d.plusHours(1), depart));
                check(fa.get(20, TimeUnit.SECONDS) != fb.get(20, TimeUnit.SECONDS));
                var gagnant = fa.get() ? a : b;
                try {
                    annuler(dao, gagnant, true);
                    throw new AssertionError("Rollback");
                } catch (SQLException ok) {
                    check("Ligne introuvable".equals(ok.getMessage()));
                }
                var avant = lire(dao, gagnant.id, new ArrayList<>());
                check(
                        avant.getStatut() == Statut.ACCEPTE
                                && !avant.seances.getFirst().estAnnulee()
                                && avant.demandeur.getPortefeuille().getSolde() == 0
                                && avant.demandeur.getPortefeuille().getPointsBloques() == 20);
                annuler(dao, gagnant, false);
                try {
                    annuler(dao, gagnant, false);
                    throw new AssertionError("Remboursement en double");
                } catch (MetierException ok) {
                    check(ok.getMessage().contains("Annulation"));
                }
                var apres = lire(dao, gagnant.id, new ArrayList<>());
                check(
                        apres.getStatut() == Statut.ANNULE
                                && apres.seances.getFirst().estAnnulee()
                                && apres.demandeur.getPortefeuille().getSolde() == 20
                                && apres.demandeur.getPortefeuille().getPointsBloques() == 0);
                check(
                        dao.transactions(1).stream()
                                        .filter(t -> t.type() == TypeTransaction.REMBOURSEMENT)
                                        .count()
                                == 1);
            }
        }
        System.out.println("TEST OK - concurrence JDBC, rollback et remboursement unique");
    }
}

import dao.*;

import network.*;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class ReseauTest extends SmokeTest {
    static String jeton(long id) throws Exception {
        try (var c = Connexion.ouvrir()) {
            return new ChatDAO(new JdbcDAO(c)).ticket(id, "demo123");
        }
    }

    static void rejete(int port, String ticket) throws Exception {
        try (var client = new Client(port, ticket, s -> {})) {
            throw new AssertionError("Acces interdit, connexion active : " + client.ouvert());
        } catch (IOException attendu) {
        }
    }

    static Thread demarrer(Server srv) {
        return Thread.startVirtualThread(
                () -> {
                    try {
                        srv.ecouter();
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
    }

    public static void main(String[] args) throws Exception {
        TestDates.verifierBase();
        int port;
        var sara = new LinkedBlockingQueue<String>();
        var omar = new LinkedBlockingQueue<String>();
        try (var serveur = new Server(0)) {
            port = serveur.port();
            demarrer(serveur);
            rejete(port, "1");
            var t = jeton(1);
            try (var a = new Client(port, t, sara::add)) {
                rejete(port, t);
                try (var b = new Client(port, jeton(2), omar::add)) {
                    a.envoyer(2, "Salut");
                    b.envoyer(1, "Bonjour");
                    check("1 : Salut".equals(omar.poll(5, TimeUnit.SECONDS)));
                    check("2 : Bonjour".equals(sara.poll(5, TimeUnit.SECONDS)));
                }
                a.envoyer(2, "hors ligne");
            }
        }
        rejete(port, "absent");
        try (var serveur = new Server(port)) {
            demarrer(serveur);
            try (var b = new Client(port, jeton(2), omar::add);
                    var c = Connexion.ouvrir()) {
                var users = new UtilisateurDAO();
                var dao = new JdbcDAO(c);
                dao.charger(users, new CompetenceDAO(), new ArrayList<>());
                check(
                        b.ouvert()
                                && dao.messages(users, 2).stream()
                                        .anyMatch(
                                                m ->
                                                        m.contenu().equals("hors ligne")
                                                                && m.expediteur().getId() == 1));
            }
        }
        System.out.println("TEST OK - reseau simultane, identite, historique, arret et reprise");
    }
}

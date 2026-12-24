import network.Server;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.*;

public class ConsoleTest extends SmokeTest {
    // Les deux JVM héritent uniquement des paramètres de la base de test pour JDBC.
    private static final class Terminal implements AutoCloseable {
        private final Process process;
        private final PrintWriter entree;
        private final BlockingQueue<String> lignes = new LinkedBlockingQueue<>();

        Terminal(int port, String nom) throws IOException {
            var java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
            var builder =
                    new ProcessBuilder(
                                    java,
                                    "-cp",
                                    System.getProperty("java.class.path"),
                                    "network.Client")
                            .redirectErrorStream(true);
            builder.environment().put("SKILLSWAP_CHAT", "on");
            builder.environment().put("SKILLSWAP_PORT", String.valueOf(port));
            process = builder.start();
            entree = new PrintWriter(process.getOutputStream(), true, StandardCharsets.UTF_8);
            Thread.startVirtualThread(
                    () -> {
                        try (var in = process.inputReader(StandardCharsets.UTF_8)) {
                            in.lines().forEach(lignes::offer);
                        } catch (IOException ex) {
                            throw new UncheckedIOException(ex);
                        }
                    });
            envoyer(nom + "@test.ma", "demo123");
        }

        void envoyer(String... commandes) {
            for (var commande : commandes) entree.println(commande);
        }

        void attendre(String texte) throws InterruptedException {
            long fin = System.nanoTime() + TimeUnit.SECONDS.toNanos(18);
            while (System.nanoTime() < fin) {
                String ligne = lignes.poll(1, TimeUnit.SECONDS);
                if (ligne != null && ligne.contains(texte)) return;
            }
            throw new AssertionError("Sortie attendue : " + texte);
        }

        public void close() {
            envoyer("0", "0");
            entree.close();
            try {
                if (!process.waitFor(5, TimeUnit.SECONDS)) process.destroyForcibly();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
            }
        }
    }

    public static void main(String[] args) throws Exception {
        TestDates.verifierBase();
        try (var serveur = new Server(0)) {
            ReseauTest.demarrer(serveur);
            try (var sara = new Terminal(serveur.port(), "sara");
                    var omar = new Terminal(serveur.port(), "omar")) {
                sara.attendre("Messagerie en direct connectee");
                omar.attendre("Messagerie en direct connectee");
                sara.envoyer("9", "2", "Bonjour en direct");
                omar.attendre("[Prive] Etudiant 1 : Bonjour en direct");
                omar.envoyer("9", "1", "Bien recu");
                sara.attendre("[Prive] Etudiant 2 : Bien recu");
                sara.envoyer("10");
                sara.attendre("Omar : Bien recu");
            }
        }
        System.out.println("TEST OK - deux terminaux JDBC et messagerie en direct");
    }
}

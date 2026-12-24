package network;

import controller.AppController;

import dao.*;

import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

public final class Client implements AutoCloseable {
    private final Socket socket = new Socket();
    private final DataOutputStream out;
    private final BlockingQueue<String> reponses = new ArrayBlockingQueue<>(2);

    public Client(int port, String ticket, Consumer<String> recu) throws IOException {
        try {
            socket.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 1500);
            socket.setSoTimeout(5000);
            out = new DataOutputStream(socket.getOutputStream());
            var in = new DataInputStream(socket.getInputStream());
            out.writeUTF(ticket);
            out.flush();
            if (!in.readUTF().equals("OK")) throw new IOException("Session refusee");
            socket.setSoTimeout(0);
            Thread.startVirtualThread(
                    () -> {
                        try {
                            while (!socket.isClosed()) {
                                String ligne = in.readUTF();
                                if (ligne.startsWith("MESSAGE ")) recu.accept(ligne.substring(8));
                                else reponses.offer(ligne);
                            }
                        } catch (IOException fin) {
                            /* Le prochain envoi vérifiera la connexion. */
                        } finally {
                            reponses.offer("FERME");
                            close();
                        }
                    });
        } catch (IOException ex) {
            close();
            throw ex;
        }
    }

    public boolean ouvert() {
        return !socket.isClosed();
    }

    public synchronized void envoyer(long cible, String texte) throws IOException {
        ChatDAO.verifier(texte);
        try {
            out.writeLong(cible);
            out.writeUTF(texte);
            out.flush();
            String rep = reponses.poll(8, TimeUnit.SECONDS);
            if ("REFUS".equals(rep))
                throw new IllegalArgumentException("Message refuse, verifier les comptes");
            if (!"OK".equals(rep)) throw new IOException("Accuse absent");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            close();
            throw new IOException("Envoi interrompu");
        } catch (IOException e) {
            close();
            throw e;
        }
    }

    public void close() {
        try {
            socket.close();
        } catch (IOException ex) {
            System.err.println("Fermeture du chat interrompue");
        }
    }

    public static void main(String[] args) throws Exception {
        try (var db = Connexion.ouvrir()) {
            new AppController(new JdbcDAO(db)).run();
        }
    }
}

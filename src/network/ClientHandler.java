package network;

import dao.*;

import java.io.*;
import java.net.Socket;
import java.sql.SQLException;
import java.util.concurrent.ConcurrentMap;

final class ClientHandler implements Runnable {
    private final Socket socket;
    private final ConcurrentMap<Long, ClientHandler> enLigne;
    private DataOutputStream out;

    ClientHandler(Socket s, ConcurrentMap<Long, ClientHandler> map) {
        socket = s;
        enLigne = map;
    }

    private synchronized void envoyer(String trame) throws IOException {
        out.writeUTF(trame);
        out.flush();
    }

    private void fermer() {
        try {
            socket.close();
        } catch (IOException e) {
            System.err.println("Connexion deja fermee");
        }
    }

    @Override
    public void run() {
        Long id = null;
        try (socket;
                var in = new DataInputStream(socket.getInputStream())) {
            socket.setSoTimeout(10000);
            out = new DataOutputStream(socket.getOutputStream());
            String ticket = in.readUTF();
            try (var db = Connexion.ouvrir()) {
                id = new ChatDAO(new JdbcDAO(db)).consommer(ticket).orElse(null);
            }
            if (id == null) {
                envoyer("REFUS");
                return;
            }
            socket.setSoTimeout(0);
            synchronized (this) {
                var ancien = enLigne.put(id, this);
                if (ancien != null) ancien.fermer();
                envoyer("OK");
            }
            while (!socket.isClosed()) {
                long cible = in.readLong();
                String texte = in.readUTF();
                // Aucun identifiant d'expéditeur dans la trame. Une connexion JDBC par opération.
                try (var db = Connexion.ouvrir()) {
                    new ChatDAO(new JdbcDAO(db)).envoyer(id, cible, texte);
                } catch (SQLException | IllegalArgumentException ex) {
                    envoyer("REFUS");
                    continue;
                }
                var destinataire = enLigne.get(cible);
                if (destinataire != null) {
                    try {
                        destinataire.envoyer("MESSAGE " + id + " : " + texte);
                    } catch (IOException e) {
                        destinataire.fermer();
                    }
                }
                envoyer("OK");
            }
        } catch (EOFException | java.net.SocketException fin) {
            /* Départ normal ou client interrompu. */
        } catch (IOException | SQLException ex) {
            System.err.println("Messagerie : " + ex.getClass().getSimpleName());
        } finally {
            if (id != null) enLigne.remove(id, this);
        }
    }
}

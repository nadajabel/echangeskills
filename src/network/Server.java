package network;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public final class Server implements AutoCloseable {
    private final ServerSocket serveur;
    private final ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor();
    private final Set<Socket> sockets = ConcurrentHashMap.newKeySet();
    private final ConcurrentMap<Long, ClientHandler> enLigne = new ConcurrentHashMap<>();

    public static int portConfigure() {
        int port = Integer.parseInt(System.getenv().getOrDefault("SKILLSWAP_PORT", "5050"));
        if (port < 1 || port > 65535) throw new IllegalArgumentException("Port TCP invalide");
        return port;
    }

    public Server(int port) throws IOException {
        serveur = new ServerSocket(port, 50, InetAddress.getLoopbackAddress());
    }

    public int port() {
        return serveur.getLocalPort();
    }

    public void ecouter() throws IOException {
        while (!serveur.isClosed()) {
            try {
                Socket s = serveur.accept();
                synchronized (sockets) {
                    if (serveur.isClosed() || sockets.size() >= 100) {
                        s.close();
                        continue;
                    }
                    sockets.add(s);
                    pool.submit(
                            () -> {
                                try {
                                    new ClientHandler(s, enLigne).run();
                                } finally {
                                    sockets.remove(s);
                                }
                            });
                }
            } catch (SocketException e) {
                if (!serveur.isClosed()) throw e;
            }
        }
    }

    public void close() throws IOException {
        serveur.close();
        synchronized (sockets) {
            for (var s : sockets) s.close();
        }
        pool.close();
    }

    private void arreter() {
        try {
            close();
        } catch (IOException e) {
            System.err.println("Fermeture serveur interrompue");
        }
    }

    public static void main(String[] args) throws Exception {
        try (var sql = dao.Connexion.ouvrir()) {
            if (!sql.isValid(3)) throw new IOException("MySQL indisponible");
        }
        try (var service = new Server(portConfigure())) {
            Runtime.getRuntime().addShutdownHook(new Thread(service::arreter));
            System.out.println("SkillSwap - messagerie locale sur le port " + service.port());
            service.ecouter();
        }
    }
}

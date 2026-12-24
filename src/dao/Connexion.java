package dao;

import java.io.IOException;
import java.nio.file.*;
import java.sql.*;
import java.util.Properties;

public final class Connexion {
    private Connexion() {}

    public static Connection ouvrir() throws IOException, SQLException {
        var config = new Properties();
        var fichier = Path.of("resources", "db.properties");
        if (Files.exists(fichier)) {
            try (var lecteur = Files.newBufferedReader(fichier)) {
                config.load(lecteur);
            }
        }
        for (String cle : new String[] {"DB_URL", "DB_USER", "DB_PASSWORD"}) {
            String valeur = System.getenv(cle);
            if (valeur != null) config.setProperty(cle, valeur);
        }
        String url = config.getProperty("DB_URL", "jdbc:mysql://localhost:3306/skillswap");
        String user = config.getProperty("DB_USER", "skillswap_local");
        String password = config.getProperty("DB_PASSWORD", "");
        // Le secret Docker est réservé à la configuration locale par défaut.
        if (password.isEmpty()
                && user.equals("skillswap_local")
                && url.equals("jdbc:mysql://localhost:3306/skillswap")
                && System.getenv("LOCALAPPDATA") != null) {
            var secret = Path.of(System.getenv("LOCALAPPDATA"), "SkillSwap", "mysql", "local.txt");
            password = Files.readString(secret).strip();
        }
        if (password.isEmpty() || user.isBlank())
            throw new IOException("Identifiants MySQL manquants");
        return DriverManager.getConnection(url, user, password);
    }
}

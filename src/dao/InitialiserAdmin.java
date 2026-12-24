package dao;

import service.AuthService;

import utils.Passwords;

import java.util.Arrays;

// Commande locale de provisionnement à exécuter par le responsable de la base, hors menu.
public final class InitialiserAdmin {
    private InitialiserAdmin() {}

    public static void main(String[] args) throws Exception {
        var console = System.console();
        if (console == null) throw new IllegalStateException("Un terminal interactif est requis");
        String nom = AuthService.nomValide(console.readLine("Nom administrateur : "));
        String email = console.readLine("Nouvel email : ").strip();
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || email.length() > 254)
            throw new IllegalArgumentException("Email invalide");
        char[] mot = console.readPassword("Mot de passe administrateur (12 caracteres min.) : ");
        try {
            if (mot.length < 12 || mot.length > 256 || new String(mot).isBlank())
                throw new IllegalArgumentException("Mot de passe invalide");
            try (var c = Connexion.ouvrir()) {
                String hash = Passwords.hash(new String(mot));
                // Verrou de session libéré à la fermeture de la connexion.
                try (var lock = c.prepareStatement("SELECT GET_LOCK('skillswap.premier_admin',5)");
                        var rs = lock.executeQuery()) {
                    if (!rs.next() || rs.getInt(1) != 1)
                        throw new IllegalStateException("Initialisation en cours");
                }
                try (var p =
                        c.prepareStatement(
                                "INSERT INTO utilisateurs(nom,email,mot_de_passe_hash,role) SELECT"
                                    + " ?,?,?,'ADMIN' WHERE NOT EXISTS (SELECT 1 FROM utilisateurs"
                                    + " WHERE role='ADMIN')")) {
                    p.setString(1, nom);
                    p.setString(2, email);
                    p.setString(3, hash);
                    console.printf(
                            p.executeUpdate() == 1
                                    ? "Administrateur cree.%n"
                                    : "Un administrateur existe deja.%n");
                }
            }
        } finally {
            Arrays.fill(mot, ' ');
        }
    }
}

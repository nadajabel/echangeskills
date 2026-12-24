import controller.AppController;

import dao.Connexion;
import dao.JdbcDAO;

import java.io.IOException;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        if (args.length == 0) {
            new AppController().run();
        } else if (args.length == 1 && args[0].equals("--mysql")) {
            try (var connexion = Connexion.ouvrir()) {
                new AppController(new JdbcDAO(connexion)).run();
            } catch (IOException | SQLException e) {
                System.err.println(
                        "MySQL indisponible. Verifiez Docker, Connector/J et les parametres DB_*.");
                if (e instanceof SQLException sql)
                    System.err.println("Etat SQL : " + sql.getSQLState());
                System.exit(1);
            }
        } else {
            System.err.println("Usage : java -cp \"out;lib/*\" Main [--mysql]");
            System.exit(2);
        }
    }
}

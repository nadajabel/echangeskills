import dao.Connexion;

// Ce décalage ne concerne que les réservations créées dans le conteneur jetable.
public class TestDates {
    static void verifierBase() {
        if (!System.getenv()
                        .getOrDefault("DB_URL", "")
                        .matches("jdbc:mysql://127[.]0[.]0[.]1:(?!3306/)[0-9]+/skillswap")
                || !"oui".equals(System.getenv("SKILLSWAP_TEST")))
            throw new IllegalStateException("Base jetable obligatoire");
    }

    public static void main(String[] args) throws Exception {
        verifierBase();
        try (var db = Connexion.ouvrir();
                var p =
                        db.prepareStatement(
                                "UPDATE seances SET date_seance=DATE_SUB(date_seance,INTERVAL 3"
                                        + " DAY) WHERE echange_id IN (1,2)")) {
            if (p.executeUpdate() != 3) throw new AssertionError("Trois seances attendues");
        }
    }
}

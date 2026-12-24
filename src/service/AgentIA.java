package service;

import com.google.gson.*;

import enums.*;

import model.*;

import java.io.IOException;
import java.util.*;

public class AgentIA {
    private static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();

    public ParcoursApprentissage genererParcours(Objectif o) {
        return generer(o, List.of(), null);
    }

    private List<String> noms(List<UtilisateurCompetence> profil, TypeCompetence type) {
        return profil.stream()
                .filter(c -> c.type() == type)
                .map(c -> c.competence().nom())
                .distinct()
                .toList();
    }

    public ParcoursApprentissage generer(
            Objectif o, List<UtilisateurCompetence> profil, IAClient client) {
        var acquis = noms(profil, TypeCompetence.MAITRISEE);
        var souhaits = noms(profil, TypeCompetence.RECHERCHEE);
        String raison = "mode demonstration";
        if (client != null) {
            try {
                var demande = new IAClient.Demande(o, acquis, souhaits);
                if (JSON.toJson(demande)
                        .matches("(?is).*(?:@|mot de passe|password|sk-|solde|iban|[0-9]{8,}).*"))
                    throw new IllegalArgumentException();
                return valider(o, client.generer(demande));
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                raison = "interruption";
            } catch (java.net.http.HttpTimeoutException ex) {
                raison = "delai depasse";
            } catch (IOException ex) {
                raison =
                        switch (String.valueOf(ex.getMessage())) {
                            case "authentification API",
                                    "quota ou limite API",
                                    "reponse incomplete" ->
                                    ex.getMessage();
                            default -> "service indisponible";
                        };
            } catch (RuntimeException ex) {
                raison = "entree sensible ou reponse invalide";
            }
        }
        return local(o, acquis, souhaits, raison);
    }

    private String texte(JsonElement valeur, int max) {
        if (valeur == null || !valeur.isJsonPrimitive() || !valeur.getAsJsonPrimitive().isString())
            throw new IllegalArgumentException();
        var t = valeur.getAsString().strip();
        if (t.isBlank() || t.length() > max || t.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException();
        return t;
    }

    private ParcoursApprentissage valider(Objectif o, String source) {
        if (source.length() > 100000) throw new IllegalArgumentException();
        var page = JSON.fromJson(source, JsonObject.class);
        var lignes = page.getAsJsonArray("etapes");
        if (lignes.size() < 2 || lignes.size() > 12) throw new IllegalArgumentException();
        List<Etape> etapes = new ArrayList<>();
        for (var ligne : lignes) {
            var e = ligne.getAsJsonObject();
            var minutes = e.getAsJsonPrimitive("minutes");
            if (!minutes.isNumber()) throw new IllegalArgumentException();
            int duree = minutes.getAsBigDecimal().intValueExact();
            var noms = new LinkedHashSet<String>();
            for (var n : e.getAsJsonArray("competences")) noms.add(texte(n, 120));
            if (noms.isEmpty() || noms.size() > 10 || duree < 1 || duree > 10080)
                throw new IllegalArgumentException();
            etapes.add(
                    new Etape(
                            etapes.size() + 1,
                            texte(e.get("titre"), 240),
                            StatutEtape.A_FAIRE,
                            List.copyOf(noms),
                            texte(e.get("objectif"), 1000),
                            texte(e.get("exercice"), 2000),
                            duree));
        }
        return new ParcoursApprentissage(
                o,
                etapes,
                texte(page.get("titre"), 240),
                texte(page.get("description"), 1500),
                "API OpenAI");
    }

    private ParcoursApprentissage local(
            Objectif o, List<String> acquis, List<String> souhaits, String raison) {
        var sujet = o.description().toLowerCase(Locale.ROOT);
        var themes = new LinkedHashSet<String>();
        if (sujet.contains("web")) themes.addAll(List.of("HTML/CSS", "JavaScript"));
        else if (sujet.contains("python")) themes.addAll(List.of("Python", "Tests Python"));
        else if (sujet.contains("java") || sujet.contains("programm") || sujet.contains("dev"))
            themes.addAll(List.of("Algorithmique", "Java", "Collections", "SQL", "JDBC"));
        else {
            themes.addAll(souhaits);
            if (themes.isEmpty())
                themes.add(o.description().substring(0, Math.min(o.description().length(), 100)));
        }
        themes.removeIf(t -> acquis.stream().anyMatch(t::equalsIgnoreCase));
        if (themes.isEmpty()) themes.add("Perfectionnement");
        var sujets = themes.stream().limit(10).toList();
        var etapes = new ArrayList<Etape>();
        int minutes =
                Math.clamp(
                        o.heuresParSemaine()
                                * 60
                                * (o.semaines() == null ? 2 : o.semaines())
                                / (sujets.size() + 1),
                        15,
                        10080);
        String action =
                switch (o.niveau()) {
                    case DEBUTANT -> "Reproduire un exemple guide";
                    case INTERMEDIAIRE -> "Combiner deux techniques";
                    case AVANCE -> "Concevoir et justifier une solution autonome";
                };
        for (var t : sujets)
            etapes.add(
                    new Etape(
                            etapes.size() + 1,
                            t,
                            StatutEtape.A_FAIRE,
                            List.of(t),
                            action + " en " + t,
                            "Realiser un exemple de "
                                    + t
                                    + " pour "
                                    + o.description()
                                    + ", puis expliquer le resultat.",
                            minutes));
        etapes.add(
                new Etape(
                        etapes.size() + 1,
                        "Projet final",
                        StatutEtape.A_FAIRE,
                        sujets,
                        "Appliquer les acquis",
                        "Presenter une realisation sur le theme « "
                                + o.description()
                                + " » avec deux criteres de reussite.",
                        minutes));
        return new ParcoursApprentissage(
                o,
                etapes,
                o.description(),
                "Niveau "
                        + o.niveau()
                        + ", "
                        + o.heuresParSemaine()
                        + " h/semaine. Acquis : "
                        + String.join(", ", acquis),
                "LOCAL - " + raison);
    }
}

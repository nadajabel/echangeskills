import com.google.gson.*;
import com.sun.net.httpserver.HttpServer;

import enums.*;

import model.*;

import service.*;

import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

public class IATest {
    public static void main(String[] args) throws Exception {
        var ia = new AgentIA();
        var profil =
                List.of(
                        new UtilisateurCompetence(
                                new Competence(1L, "Java", "Dev"),
                                Niveau.AVANCE,
                                TypeCompetence.MAITRISEE));
        for (var niveau : Niveau.values()) {
            var p = ia.generer(new Objectif("Java", niveau, 3), profil, null);
            SmokeTest.check(
                    p.origine().startsWith("LOCAL")
                            && p.etapes().stream().noneMatch(e -> e.titre.equals("Java"))
                            && p.description().contains(niveau.name()));
        }
        var o = new Objectif("Python", Niveau.DEBUTANT, 4);
        SmokeTest.check(
                ia.genererParcours(o).minutes()
                        != ia.genererParcours(new Objectif("Python", Niveau.DEBUTANT, 8))
                                .minutes());
        for (String invalide : List.of("{", "{}", "{\"etapes\":[]}", "null"))
            SmokeTest.check(ia.generer(o, profil, d -> invalide).origine().startsWith("LOCAL"));
        var serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var code = new java.util.concurrent.atomic.AtomicInteger(200);
        serveur.createContext(
                "/v1/responses",
                e -> {
                    var req = new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    SmokeTest.check(
                            req.contains("json_schema")
                                    && req.contains("Java")
                                    && req.contains("Python")
                                    && !req.contains("email"));
                    var bloc =
                            Map.of(
                                    "titre",
                                    "Python",
                                    "competences",
                                    List.of("Python"),
                                    "objectif",
                                    "Fonctions",
                                    "exercice",
                                    "Tester une fonction",
                                    "minutes",
                                    45);
                    var gson = new Gson();
                    var plan =
                            gson.toJson(
                                    Map.of(
                                            "titre",
                                            "Apprendre",
                                            "description",
                                            "Projet",
                                            "etapes",
                                            List.of(bloc, bloc)));
                    var json =
                            gson.toJson(
                                    Map.of(
                                            "status",
                                            "completed",
                                            "output",
                                            List.of(
                                                    Map.of(
                                                            "type",
                                                            "message",
                                                            "content",
                                                            List.of(
                                                                    Map.of(
                                                                            "type",
                                                                            "output_text",
                                                                            "text",
                                                                            plan))))));
                    if (code.get() == 408)
                        try {
                            Thread.sleep(300);
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                        }
                    var data = json.getBytes(StandardCharsets.UTF_8);
                    e.sendResponseHeaders(code.get(), data.length);
                    try (var out = e.getResponseBody()) {
                        out.write(data);
                    }
                });
        serveur.start();
        int port = serveur.getAddress().getPort();
        var api = OpenAIClient.simulation(port, Duration.ofSeconds(4));
        try {
            SmokeTest.check(ia.generer(o, profil, api).minutes() == 90);
            for (int i : List.of(401, 429, 503, 408)) {
                code.set(i);
                SmokeTest.check(
                        ia.generer(
                                        o,
                                        profil,
                                        i == 408
                                                ? OpenAIClient.simulation(
                                                        port, Duration.ofMillis(100))
                                                : api)
                                .origine()
                                .startsWith("LOCAL"));
            }
        } finally {
            serveur.stop(0);
        }
        SmokeTest.check(ia.generer(o, profil, api).origine().startsWith("LOCAL"));
        System.out.println("TEST OK - IA HTTP simulee, validation et secours");
    }
}

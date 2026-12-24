package service;

import dao.*;

import enums.*;

import model.*;

import java.time.*;
import java.util.*;
import java.util.stream.*;

public class MatchingService {
    private final UtilisateurDAO dao;

    public MatchingService(UtilisateurDAO d) {
        dao = d;
    }

    private boolean reciproque(Utilisateur a, Utilisateur b) {
        return a.getCompetences().stream()
                .filter(c -> c.type() == TypeCompetence.MAITRISEE)
                .anyMatch(c -> b.recherche(c.competence()));
    }

    public static List<Disponibilite> futures(Utilisateur u) {
        var maintenant = LocalDateTime.now();
        // Conserver uniquement les plages où il reste au moins une tranche facturable.
        return u.getDisponibilites().stream()
                .filter(
                        d ->
                                !d.fin().isBefore(maintenant.plusMinutes(30))
                                        && d.contient(d.debut(), 30))
                .sorted(Comparator.comparing(Disponibilite::debut))
                .toList();
    }

    public List<MatchResult> rechercherPartenaires(Utilisateur u, Competence c, boolean parallele) {
        CalculScore calcul =
                (a, b) -> 50 + (reciproque(a, b) ? 30 : 0) + (futures(b).isEmpty() ? 0 : 20);
        var candidats = dao.findAll();
        Stream<Utilisateur> flux = parallele ? candidats.parallelStream() : candidats.stream();
        Comparator<MatchResult> comparateur =
                new Comparator<>() {
                    public int compare(MatchResult a, MatchResult b) {
                        return Integer.compare(b.score(), a.score());
                    }
                };
        return flux.filter(x -> !x.getId().equals(u.getId()) && x.etudiantActif() && x.maitrise(c))
                .map(
                        x ->
                                new MatchResult(
                                        x,
                                        calcul.calculer(u, x),
                                        reciproque(u, x)
                                                ? TypeEchange.DIRECT
                                                : TypeEchange.INDIRECT))
                .sorted(
                        comparateur
                                .thenComparing(
                                        (MatchResult x) -> x.candidat().reputation(),
                                        Comparator.reverseOrder())
                                .thenComparing(x -> x.candidat().getNom()))
                .toList();
    }

    public List<MatchResult> recommander(Utilisateur u, Competence c) {
        return rechercherPartenaires(u, c, true).stream()
                .filter(r -> !futures(r.candidat()).isEmpty())
                .limit(3)
                .toList();
    }

    public Optional<MatchResult> meilleur(List<MatchResult> r) {
        return r.stream().findFirst();
    }

    public Map<TypeEchange, Long> statistiques(List<MatchResult> r) {
        return r.stream().collect(Collectors.groupingBy(MatchResult::type, Collectors.counting()));
    }
}

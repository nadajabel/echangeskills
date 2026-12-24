package service;

import enums.*;

import model.*;

public record MatchResult(Utilisateur candidat, int score, TypeEchange type) {
    public String details(Competence c) {
        var niveau =
                candidat.getCompetences().stream()
                        .filter(
                                x ->
                                        x.competence().equals(c)
                                                && x.type() == TypeCompetence.MAITRISEE)
                        .findFirst()
                        .orElseThrow()
                        .niveau();
        return candidat.getId()
                + " - "
                + candidat.getNom()
                + " : "
                + score
                + "/100 "
                + type
                + " | "
                + niveau
                + " | avis "
                + (candidat.reputation() == 0
                        ? "aucun"
                        : String.format("%.2f/5", candidat.reputation()))
                + " | "
                + MatchingService.futures(candidat);
    }
}

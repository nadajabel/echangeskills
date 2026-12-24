package model;

import enums.StatutEtape;

import java.util.List;

public class Etape {
    public final int ordre, minutes;
    public final String titre, objectif, exercice;
    public final List<String> competences;
    private StatutEtape statut;

    public Etape(int ordre, String titre) {
        this(ordre, titre, StatutEtape.A_FAIRE);
    }

    public Etape(int ordre, String titre, StatutEtape statut) {
        this(ordre, titre, statut, List.of(), "", "", 60);
    }

    public Etape(
            int ordre,
            String titre,
            StatutEtape statut,
            List<String> competences,
            String objectif,
            String exercice,
            int minutes) {
        this.ordre = ordre;
        this.titre = titre;
        this.statut = statut;
        this.competences = List.copyOf(competences);
        this.objectif = objectif;
        this.exercice = exercice;
        this.minutes = minutes;
    }

    public void commencer() {
        if (statut == StatutEtape.TERMINEE) throw new IllegalArgumentException("Etape terminee");
        statut = StatutEtape.EN_COURS;
    }

    public void terminer() {
        statut = StatutEtape.TERMINEE;
    }

    public StatutEtape getStatut() {
        return statut;
    }

    @Override
    public String toString() {
        return ordre
                + ". "
                + titre
                + " "
                + statut
                + " | "
                + minutes
                + " min | "
                + String.join(", ", competences)
                + "\n  Objectif : "
                + objectif
                + "\n  Exercice : "
                + exercice;
    }
}

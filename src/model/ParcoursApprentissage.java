package model;

import enums.StatutEtape;

import java.util.List;

public record ParcoursApprentissage(
        Objectif objectif, List<Etape> etapes, String titre, String description, String origine) {
    public ParcoursApprentissage(Objectif o, List<Etape> e) {
        this(o, e, o.description(), "", "LOCAL");
    }

    public ParcoursApprentissage {
        etapes = List.copyOf(etapes);
    }

    public double calculerProgression() {
        return etapes.isEmpty()
                ? 0
                : 100.0
                        * etapes.stream().filter(e -> e.getStatut() == StatutEtape.TERMINEE).count()
                        / etapes.size();
    }

    public int minutes() {
        return etapes.stream().mapToInt(e -> e.minutes).sum();
    }

    public int semainesEstimees() {
        return Math.ceilDiv(minutes(), 60 * objectif.heuresParSemaine());
    }

    public String resume() {
        return titre
                + " ["
                + origine
                + "] "
                + minutes()
                + " min, "
                + semainesEstimees()
                + " semaine(s) | "
                + Math.round(calculerProgression())
                + " %";
    }
}

package model;

import enums.Niveau;

public record Objectif(String description, Niveau niveau, int heuresParSemaine, Integer semaines) {
    public Objectif(String d, Niveau n, int h) {
        this(d, n, h, null);
    }

    public Objectif {
        if (description.isBlank()
                || description.length() > 500
                || niveau == null
                || heuresParSemaine < 1
                || heuresParSemaine > 168
                || semaines != null && (semaines < 1 || semaines > 520))
            throw new IllegalArgumentException("Objectif invalide");
    }
}

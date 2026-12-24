package model;

import java.time.LocalDateTime;

public record Disponibilite(LocalDateTime debut, LocalDateTime fin) {
    public Disponibilite {
        if (!fin.isAfter(debut)) throw new IllegalArgumentException("La fin doit suivre le debut");
    }

    public boolean contient(LocalDateTime d, int minutes) {
        return minutes > 0 && !d.isBefore(debut) && !d.plusMinutes(minutes).isAfter(fin);
    }
}

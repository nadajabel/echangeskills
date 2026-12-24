package model;

import java.time.LocalDateTime;

public record Evaluation(
        Seance seance,
        Utilisateur auteur,
        Utilisateur destinataire,
        int note,
        String commentaire,
        LocalDateTime date) {
    public Evaluation(Seance s, Utilisateur a, Utilisateur d, int n, String c) {
        this(s, a, d, n, c, LocalDateTime.now());
    }

    public Evaluation {
        if (!seance.estTerminee()
                || !auteur.etudiantActif()
                || auteur == destinataire
                || !seance.participe(auteur)
                || !seance.participe(destinataire))
            throw new IllegalArgumentException("Evaluation interdite");
        if (note < 1 || note > 5) throw new IllegalArgumentException("Note entre 1 et 5");
        if (commentaire == null
                || commentaire.isBlank()
                || commentaire.length() > 2000
                || commentaire.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Commentaire requis (2000 caracteres max.)");
    }
}

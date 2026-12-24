package service;

import model.*;

import java.time.*;
import java.util.*;

public class CommunicationService {
    private final List<Message> messages = new ArrayList<>();
    private final List<Evaluation> evaluations = new ArrayList<>();

    public void envoyer(Utilisateur a, Utilisateur b, String texte) {
        dao.ChatDAO.verifier(texte);
        if (a == b || !a.etudiantActif() || !b.etudiantActif())
            throw new IllegalArgumentException("Destinataire invalide");
        messages.add(new Message(a, b, texte, LocalDateTime.now()));
    }

    public List<Message> lire(Utilisateur u) {
        return messages.stream().filter(m -> m.destinataire() == u || m.expediteur() == u).toList();
    }

    public void evaluer(Seance s, Utilisateur a, int note, String commentaire) {
        if (evaluations.stream().anyMatch(e -> e.seance() == s && e.auteur() == a))
            throw new IllegalArgumentException("Evaluation deja existante");
        var cible = a == s.apprenant ? s.enseignant : s.apprenant;
        evaluations.add(new Evaluation(s, a, cible, note, commentaire));
        cible.reputation(
                evaluations.stream()
                        .filter(e -> e.destinataire() == cible)
                        .mapToInt(Evaluation::note)
                        .average()
                        .orElse(0));
    }
}

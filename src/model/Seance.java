package model;

import exception.MetierException;

import java.time.LocalDateTime;

public class Seance {
    public final Utilisateur enseignant, apprenant;
    public final Competence competence;
    public final LocalDateTime date;
    public final int duree, points;
    private boolean prof, eleve, terminee, annulee;

    public Seance(Utilisateur e, Utilisateur l, Competence c, LocalDateTime d, int m, int p) {
        enseignant = e;
        apprenant = l;
        competence = c;
        date = d;
        duree = m;
        points = p;
    }

    public LocalDateTime fin() {
        return date.plusMinutes(duree);
    }

    public boolean participe(Utilisateur u) {
        return u == enseignant || u == apprenant;
    }

    public boolean aConfirme(Utilisateur u) {
        return u == enseignant ? prof : u == apprenant && eleve;
    }

    public void confirmer(Utilisateur u) {
        if (!participe(u) || annulee || terminee || aConfirme(u))
            throw new MetierException("Confirmation interdite ou deja enregistree");
        if (u == enseignant) prof = true;
        else eleve = true;
    }

    public boolean doubleConfirmation() {
        return prof && eleve;
    }

    public boolean estTerminee() {
        return terminee;
    }

    public boolean estAnnulee() {
        return annulee;
    }

    public void terminer() {
        if (!doubleConfirmation()) throw new MetierException("Confirmations manquantes");
        terminee = true;
    }

    public void annuler() {
        if (annulee || prof || eleve) throw new MetierException("Annulation interdite");
        annulee = true;
    }

    public String statut() {
        return annulee
                ? "ANNULEE"
                : terminee ? "TERMINEE" : prof || eleve ? "UNE CONFIRMATION" : "RESERVEE";
    }

    @Override
    public String toString() {
        return date
                + " - "
                + fin()
                + " | "
                + competence.nom()
                + " | "
                + enseignant.getNom()
                + " -> "
                + apprenant.getNom()
                + " | "
                + points
                + " SP | "
                + statut();
    }
}

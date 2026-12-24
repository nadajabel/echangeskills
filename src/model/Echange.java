package model;

import enums.*;

import exception.*;

import java.util.*;

public class Echange {
    public final Long id;
    public final Utilisateur demandeur, destinataire;
    public final Competence competence, retour;
    public final TypeEchange type;
    private Statut statut = Statut.EN_ATTENTE;
    public final List<Seance> seances = new ArrayList<>();

    public Echange(
            Long id, Utilisateur a, Utilisateur b, Competence c, Competence r, TypeEchange t) {
        this.id = id;
        demandeur = a;
        destinataire = b;
        competence = c;
        retour = r;
        type = t;
    }

    public Statut getStatut() {
        return statut;
    }

    public void repondre(Utilisateur u, boolean oui) {
        if (u != destinataire || statut != Statut.EN_ATTENTE)
            throw new MetierException("Action interdite");
        statut = oui ? Statut.ACCEPTE : Statut.REFUSE;
    }

    public void annuler() {
        statut = Statut.ANNULE;
    }

    public void terminer() {
        statut = Statut.TERMINE;
    }
}

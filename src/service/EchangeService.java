package service;

import enums.*;

import exception.MetierException;

import model.*;

import java.time.*;
import java.util.*;

public class EchangeService {
    private long id;
    private final List<Transaction> transactions = new ArrayList<>();
    private final List<Seance> reservations = new ArrayList<>();
    private final Clock horloge;

    public EchangeService() {
        this(List.of());
    }

    public EchangeService(Collection<Echange> echanges) {
        this(echanges, Clock.systemDefaultZone());
    }

    public EchangeService(Collection<Echange> echanges, Clock horloge) {
        this.horloge = horloge;
        for (Echange e : echanges) {
            id = Math.max(id, e.id);
            reservations.addAll(e.seances);
        }
    }

    private void verifierProfils(
            Utilisateur a, Utilisateur b, Competence c, Competence r, TypeEchange t) {
        if (a == null
                || b == null
                || a.getId().equals(b.getId())
                || !a.etudiantActif()
                || !b.etudiantActif()
                || t == null
                || !b.maitrise(c)
                || (t == TypeEchange.DIRECT
                        ? (r == null || r.equals(c) || !a.maitrise(r) || !b.recherche(r))
                        : r != null)) throw new MetierException("Echange incompatible");
    }

    public Echange creer(Utilisateur a, Utilisateur b, Competence c, Competence r, TypeEchange t) {
        verifierProfils(a, b, c, r, t);
        return new Echange(++id, a, b, c, r, t);
    }

    private void verifier(Utilisateur u, LocalDateTime d, int minutes) {
        if (u.getDisponibilites().stream().noneMatch(x -> x.contient(d, minutes))
                || reservations.stream()
                        .anyMatch(
                                s ->
                                        !s.estAnnulee()
                                                && s.participe(u)
                                                && d.isBefore(s.fin())
                                                && s.date.isBefore(d.plusMinutes(minutes))))
            throw new MetierException("Creneau indisponible");
    }

    private void mouvement(int n, TypeTransaction type, Utilisateur source, Utilisateur cible) {
        transactions.add(
                new Transaction(
                        n, type, source.getNom(), cible.getNom(), LocalDateTime.now(horloge)));
    }

    public void reserver(Echange e, LocalDateTime d) {
        reserver(e, e.demandeur, d, 60);
    }

    public synchronized void reserver(Echange e, Utilisateur auteur, LocalDateTime d, int minutes) {
        if (auteur != e.demandeur || e.getStatut() != Statut.ACCEPTE || !e.seances.isEmpty())
            throw new MetierException("Reservation interdite");
        verifierProfils(e.demandeur, e.destinataire, e.competence, e.retour, e.type);
        if (!d.isAfter(LocalDateTime.now(horloge))
                || minutes <= 0
                || minutes % 30 != 0
                || minutes > 1440)
            throw new MetierException("Date future et duree de 30 a 1440 min par pas de 30");
        int n = e.type == TypeEchange.DIRECT ? 2 : 1;
        for (int i = 0; i < n; i++) {
            var debut = d.plusMinutes((long) i * minutes);
            verifier(e.demandeur, debut, minutes);
            verifier(e.destinataire, debut, minutes);
        }
        int points = n == 1 ? (minutes / 30) * 10 : 0;
        if (points > 0) {
            e.demandeur.getPortefeuille().bloquer(points);
            mouvement(points, TypeTransaction.BLOCAGE, e.demandeur, e.demandeur);
        }
        e.seances.add(new Seance(e.destinataire, e.demandeur, e.competence, d, minutes, points));
        if (n == 2)
            e.seances.add(
                    new Seance(
                            e.demandeur,
                            e.destinataire,
                            e.retour,
                            d.plusMinutes(minutes),
                            minutes,
                            0));
        reservations.addAll(e.seances);
    }

    public synchronized void confirmer(Echange e, Seance s, Utilisateur u) {
        if (e.getStatut() != Statut.ACCEPTE
                || !e.seances.contains(s)
                || !s.participe(u)
                || !u.etudiantActif()) throw new MetierException("Confirmation interdite");
        if (LocalDateTime.now(horloge).isBefore(s.fin()))
            throw new MetierException("Seance pas encore finie");
        s.confirmer(u);
        if (!s.doubleConfirmation()) return;
        if (s.points > 0) {
            s.apprenant.getPortefeuille().debiterBloques(s.points);
            s.enseignant.getPortefeuille().crediter(s.points);
            mouvement(s.points, TypeTransaction.TRANSFERT, s.apprenant, s.enseignant);
        }
        s.terminer();
        if (e.seances.stream().allMatch(Seance::estTerminee)) e.terminer();
    }

    public synchronized void annuler(Echange e, Utilisateur u) {
        var maintenant = LocalDateTime.now(horloge);
        if (e.getStatut() != Statut.ACCEPTE
                || e.seances.isEmpty()
                || !u.etudiantActif()
                || e.seances.stream()
                        .anyMatch(
                                s ->
                                        !s.participe(u)
                                                || !s.date.isAfter(maintenant)
                                                || s.estAnnulee()
                                                || s.aConfirme(s.enseignant)
                                                || s.aConfirme(s.apprenant)))
            throw new MetierException("Annulation autorisee avant la premiere seance seulement");
        for (var s : e.seances) {
            if (s.points > 0) {
                var p = s.apprenant.getPortefeuille();
                p.debiterBloques(s.points);
                p.crediter(s.points);
                mouvement(s.points, TypeTransaction.REMBOURSEMENT, s.apprenant, s.apprenant);
            }
            s.annuler();
        }
        e.annuler();
    }

    public List<Transaction> transactions() {
        return List.copyOf(transactions);
    }
}

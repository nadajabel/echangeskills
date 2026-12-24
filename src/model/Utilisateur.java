package model;

import enums.*;

import utils.Passwords;

import java.util.*;

public class Utilisateur {
    private double reputation;

    public double reputation() {
        return reputation;
    }

    public void reputation(double note) {
        this.reputation = note;
    }

    private boolean actif = true;

    public boolean actif() {
        return actif;
    }

    public boolean etudiantActif() {
        return actif && role == Role.ETUDIANT;
    }

    public void activer(boolean actif) {
        this.actif = actif;
    }

    private final Long id;
    private String nom;
    private final String email, motDePasseHash;
    private final Role role;
    private final List<UtilisateurCompetence> competences = new ArrayList<>();
    private final List<Disponibilite> disponibilites = new ArrayList<>();
    private final Portefeuille portefeuille;

    public Utilisateur(Long id, String nom, String email, String password, Role role) {
        this(id, nom, email, Passwords.hash(password), role, new Portefeuille());
    }

    // Une empreinte lue en base ne doit pas être hachée une deuxième fois.
    public static Utilisateur restaurer(
            Long id, String nom, String email, String hash, Role role, Portefeuille portefeuille) {
        return new Utilisateur(id, nom, email, hash, role, portefeuille);
    }

    private Utilisateur(
            Long id, String nom, String email, String hash, Role role, Portefeuille portefeuille) {
        this.id = id;
        this.nom = nom;
        this.email = email;
        this.motDePasseHash = hash;
        this.role = role;
        this.portefeuille = portefeuille;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public boolean seConnecter(String password) {
        return Passwords.verify(password, motDePasseHash);
    }

    public void modifierProfil(String nom) {
        this.nom = nom;
    }

    public List<UtilisateurCompetence> getCompetences() {
        return List.copyOf(competences);
    }

    public void ajouterCompetence(UtilisateurCompetence c) {
        competences.add(c);
    }

    public List<Disponibilite> getDisponibilites() {
        return List.copyOf(disponibilites);
    }

    public void ajouterDisponibilite(Disponibilite d) {
        disponibilites.add(d);
    }

    public Portefeuille getPortefeuille() {
        return portefeuille;
    }

    public boolean maitrise(Competence c) {
        return competences.stream()
                .anyMatch(x -> x.competence().equals(c) && x.type() == TypeCompetence.MAITRISEE);
    }

    public boolean recherche(Competence c) {
        return competences.stream()
                .anyMatch(x -> x.competence().equals(c) && x.type() == TypeCompetence.RECHERCHEE);
    }
}

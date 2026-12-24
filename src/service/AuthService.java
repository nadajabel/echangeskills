package service;

import dao.*;

import enums.Role;

import model.Utilisateur;

import utils.Passwords;

import java.sql.SQLException;
import java.util.*;

public record AuthService(UtilisateurDAO dao) {
    public Optional<Utilisateur> login(String email, String password) {
        return dao.findAll().stream()
                .filter(Utilisateur::actif)
                .filter(u -> u.getEmail().equalsIgnoreCase(email.strip()))
                .filter(u -> u.seConnecter(password))
                .findFirst();
    }

    public static String nomValide(String nom) {
        if (nom.isBlank() || nom.length() > 120 || nom.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Nom invalide");
        return nom.strip();
    }

    public void inscrire(String nom, String email, String password, JdbcDAO db)
            throws SQLException {
        nom = nomValide(nom);
        email = email.strip().toLowerCase(Locale.ROOT);
        if (email.length() > 254
                || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
                || password.length() < 8
                || password.isBlank()
                || password.length() > 256)
            throw new IllegalArgumentException(
                    "Email valide et mot de passe de 8 a 256 caracteres requis");
        for (var u : dao.findAll())
            if (u.getEmail().equalsIgnoreCase(email))
                throw new IllegalArgumentException("Email deja utilise");
        if (db != null) db.inscrire(nom, email, Passwords.hash(password));
        else {
            long id = dao.findAll().stream().mapToLong(Utilisateur::getId).max().orElse(0) + 1;
            dao.save(id, new Utilisateur(id, nom, email, password, Role.ETUDIANT));
        }
    }
}

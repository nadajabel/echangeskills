package model;

import enums.Role;

public class Administrateur extends Utilisateur {
    public Administrateur(Long id, String nom, String email, String password) {
        super(id, nom, email, password, Role.ADMIN);
    }
}

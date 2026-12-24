package service;

import model.*;

@FunctionalInterface
public interface CalculScore {
    int calculer(Utilisateur demandeur, Utilisateur candidat);
}

package model;

import exception.MetierException;

public class Portefeuille {
    private int solde, pointsBloques;

    public Portefeuille() {
        this(40, 0);
    }

    public Portefeuille(int solde, int pointsBloques) {
        if (solde < 0 || pointsBloques < 0) throw new MetierException("Solde invalide");
        this.solde = solde;
        this.pointsBloques = pointsBloques;
    }

    public int getSolde() {
        return solde;
    }

    public int getPointsBloques() {
        return pointsBloques;
    }

    public void bloquer(int n) {
        if (n <= 0 || solde < n) throw new MetierException("Solde insuffisant");
        solde -= n;
        pointsBloques += n;
    }

    public void debiterBloques(int n) {
        if (n <= 0 || pointsBloques < n) throw new MetierException("Points bloques insuffisants");
        pointsBloques -= n;
    }

    public void crediter(int n) {
        if (n <= 0) throw new MetierException("Montant invalide");
        solde += n;
    }
}

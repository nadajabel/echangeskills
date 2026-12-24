package service;

import model.Objectif;

import java.io.IOException;
import java.util.List;

@FunctionalInterface
public interface IAClient {
    record Demande(Objectif objectif, List<String> maitrisees, List<String> recherchees) {}

    String generer(Demande demande) throws IOException, InterruptedException;
}

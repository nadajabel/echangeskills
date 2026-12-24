package model;

import java.time.*;

public record Message(
        Utilisateur expediteur,
        Utilisateur destinataire,
        String contenu,
        LocalDateTime dateEnvoi) {}

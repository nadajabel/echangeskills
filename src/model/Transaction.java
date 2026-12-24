package model;

import enums.*;

import java.time.*;

public record Transaction(
        int montant, TypeTransaction type, String source, String destination, LocalDateTime date) {}

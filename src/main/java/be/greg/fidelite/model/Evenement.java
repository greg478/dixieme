package be.greg.fidelite.model;

import java.time.LocalDate;

/** Une ligne de l'historique d'un client : un passage ou une récompense. */
public record Evenement(LocalDate date, String libelle) {
}

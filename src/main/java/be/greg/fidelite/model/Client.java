package be.greg.fidelite.model;

import java.time.LocalDate;

public record Client(int id, String codeQr, String nom, String prenom, int points, LocalDate dateInscription, LocalDate derniereVisite) {

    public static final int POINTS_RECOMPENSE = 10;

    public String nomComplet() {
        return prenom + " " + nom;
    }

    public boolean recompenseDisponible() {
        return points >= POINTS_RECOMPENSE;
    }
}

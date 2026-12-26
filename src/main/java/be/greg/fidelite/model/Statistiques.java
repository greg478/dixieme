package be.greg.fidelite.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Les chiffres du tableau de bord. passagesParJour contient les 7 jours de la semaine, dans l'ordre. */
public record Statistiques(int clients, int recompenses, Map<LocalDate, Integer> passagesParJour, List<Client> bientotRecompenses) {

    /** Le total des barres du graphique : les deux chiffres ne peuvent pas se contredire. */
    public int passages() {
        return passagesParJour.values().stream().mapToInt(Integer::intValue).sum();
    }
}

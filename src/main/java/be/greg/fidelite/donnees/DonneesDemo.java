package be.greg.fidelite.donnees;

import java.sql.*;
import java.time.LocalDate;
import java.util.UUID;

public class DonneesDemo {
    private record Fictif(String prenom, String nom, int points, int joursDepuisVisite) {
    }

    private static final Fictif[] CLIENTS = {
            new Fictif("Sarah", "Martin", 7, 1),
            new Fictif("Karim", "Benali", 3, 2),
            new Fictif("Julie", "Lambert", 10, 2),
            new Fictif("Tom", "Peeters", 9, 3),
            new Fictif("Lina", "Costa", 8, 4),
            new Fictif("Hugo", "Dubois", 1, 6),
            new Fictif("Amina", "Diallo", 5, 6),
            new Fictif("Lucas", "Janssens", 4, 8),
            new Fictif("Emma", "Leroy", 6, 10),
            new Fictif("Noah", "Willems", 2, 13)
    };

    public static void ajouterSiVide(Connection connexion) throws SQLException {
        try (Statement st = connexion.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM client")) {
            if (rs.getInt(1) > 0) {
                return;
            }
        }
        // Transaction : soit tout est ajouté, soit rien.
        connexion.setAutoCommit(false);
        try (PreparedStatement client = connexion.prepareStatement("""
                INSERT INTO client (code_qr, nom, prenom, email, points, date_inscription)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING id""");
             PreparedStatement passage = connexion.prepareStatement(
                     "INSERT INTO passage (client_id, date) VALUES (?, ?)")) {
            for (Fictif f : CLIENTS) {
                LocalDate visite = LocalDate.now().minusDays(f.joursDepuisVisite());
                LocalDate premiere = visite.minusDays(5L * (f.points() - 1));
                client.setString(1, UUID.randomUUID().toString());
                client.setString(2, f.nom());
                client.setString(3, f.prenom());
                client.setString(4, (f.prenom() + "." + f.nom()).toLowerCase() + "@example.com");
                client.setInt(5, f.points());
                client.setString(6, premiere.toString());

                int id;
                try (ResultSet cle = client.executeQuery()) {
                    cle.next();
                    id = cle.getInt("id");
                }
                for (int i = 0; i < f.points(); i++) {
                    passage.setInt(1, id);
                    passage.setString(2, premiere.plusDays(5L * i).toString());
                    passage.executeUpdate();
                }
            }
            connexion.commit();
        } catch (SQLException e) {
            connexion.rollback();
            throw e;
        } finally {
            connexion.setAutoCommit(true);
        }
    }

    private DonneesDemo() {
    }
}

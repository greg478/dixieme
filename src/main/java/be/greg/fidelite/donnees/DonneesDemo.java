package be.greg.fidelite.donnees;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Remplit une base vide avec des clients fictifs, pour la vidéo.
 * On simule 6 semaines de commerce, jour après jour : les points, les passages
 * et les récompenses sont donc toujours cohérents entre eux.
 */
public class DonneesDemo {

    private static final int SEMAINES = 6;
    private static final int POINTS_RECOMPENSE = 10;
    /** Le nombre de passages du lundi au dimanche (fermé le dimanche). */
    private static final int[] PASSAGES_PAR_JOUR = {12, 15, 22, 18, 27, 32, 0};
    /** La première cliente est la vedette de la vidéo : elle a toujours 9 points au lancement. */
    private static final int POINTS_VEDETTE = 9;

    private static final String[] NOMS = {
            "Sarah Martin", "Karim Benali", "Julie Lambert", "Tom Peeters", "Lina Costa", "Hugo Dubois",
            "Amina Diallo", "Lucas Janssens", "Emma Leroy", "Noah Willems", "Inès Moreau", "Adam Claes",
            "Chloé Simon", "Yanis Haddad", "Léa Dupont", "Nathan Maes", "Sofia Rossi", "Louis Renard",
            "Fatou Ndiaye", "Arthur Goossens", "Camille Petit", "Mehdi Amrani", "Alice Lemaire", "Jules Mertens",
            "Nora El Idrissi", "Victor Wouters", "Manon Girard", "Elias Nguyen", "Zoé Fontaine", "Samuel Jacobs",
            "Clara Marchal", "Rayan Cherif", "Lucie Denis", "Mathis Hermans", "Maya Santos", "Simon Gérard",
            "Olivia Lambrecht", "Bilal Osman", "Anaïs Collard", "Théo Michiels", "Eva Kowalski", "Gabriel Dumont",
            "Jade Bertrand", "Ismaël Traoré", "Pauline Servais", "Maxime Aerts", "Laura Gomez", "David Mukendi"
    };

    /** Un client pendant la simulation. */
    private static class Fictif {
        int id;
        int points;
        LocalDate inscription;
    }

    public static void remplir(Connection connexion) throws SQLException {
        // Toujours la même graine : on obtient les mêmes clients à chaque lancement.
        Random hasard = new Random(10);
        LocalDate aujourdhui = LocalDate.now();
        LocalDate debut = aujourdhui.minusWeeks(SEMAINES);

        // Transaction : tout est ajouté ou rien, et c'est beaucoup plus rapide.
        connexion.setAutoCommit(false);
        try {
            List<Fictif> clients = ajouterClients(connexion, debut, hasard);
            Fictif vedette = clients.removeFirst();

            for (LocalDate jour = debut; !jour.isAfter(aujourdhui); jour = jour.plusDays(1)) {
                int passages = PASSAGES_PAR_JOUR[jour.getDayOfWeek().getValue() - 1];
                if (passages == 0) {
                    continue;
                }
                // Les anciennes semaines étaient un peu plus calmes.
                if (jour.isBefore(aujourdhui.minusDays(7))) {
                    passages = passages / 2 + hasard.nextInt(passages / 3);
                }
                if (jour.isBefore(aujourdhui) && vedette.points < POINTS_VEDETTE
                        && jour.toEpochDay() % 2 == 0) {
                    passer(connexion, vedette, jour);
                    passages--;
                }
                Collections.shuffle(clients, hasard);
                for (Fictif client : clients) {
                    if (passages > 0 && !client.inscription.isAfter(jour)) {
                        passer(connexion, client, jour);
                        passages--;
                    }
                }
            }
            clients.add(vedette);
            enregistrerPoints(connexion, clients);
            connexion.commit();
        } catch (SQLException e) {
            connexion.rollback();
            throw e;
        } finally {
            connexion.setAutoCommit(true);
        }
    }

    private static List<Fictif> ajouterClients(Connection connexion, LocalDate debut, Random hasard)
            throws SQLException {
        List<Fictif> clients = new ArrayList<>();
        String sql = """
                INSERT INTO client (code_qr, nom, prenom, email, date_inscription)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id""";
        try (PreparedStatement ps = connexion.prepareStatement(sql)) {
            for (int i = 0; i < NOMS.length; i++) {
                String[] parties = NOMS[i].split(" ", 2);
                Fictif client = new Fictif();
                client.inscription = i == 0 ? debut : debut.plusDays(hasard.nextInt(28));
                // Un code fixe pour chaque client : ses cartes marchent encore au prochain lancement.
                String code = UUID.nameUUIDFromBytes(
                        ("demo-" + i).getBytes(StandardCharsets.UTF_8)).toString();
                ps.setString(1, code);
                ps.setString(2, parties[1]);
                ps.setString(3, parties[0]);
                ps.setString(4, "client" + (i + 1) + "@example.com");
                ps.setString(5, client.inscription.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    client.id = rs.getInt("id");
                }
                clients.add(client);
            }
        }
        return clients;
    }

    /** Un passage : +1 point. Un client déjà à 10 reçoit d'abord sa récompense. */
    private static void passer(Connection connexion, Fictif client, LocalDate jour) throws SQLException {
        if (client.points == POINTS_RECOMPENSE) {
            ajouterLigne(connexion, "INSERT INTO recompense (client_id, date) VALUES (?, ?)", client, jour);
            client.points = 0;
        }
        ajouterLigne(connexion, "INSERT INTO passage (client_id, date) VALUES (?, ?)", client, jour);
        client.points++;
    }

    private static void ajouterLigne(Connection connexion, String sql, Fictif client, LocalDate jour)
            throws SQLException {
        try (PreparedStatement ps = connexion.prepareStatement(sql)) {
            ps.setInt(1, client.id);
            ps.setString(2, jour.toString());
            ps.executeUpdate();
        }
    }

    private static void enregistrerPoints(Connection connexion, List<Fictif> clients) throws SQLException {
        try (PreparedStatement ps = connexion.prepareStatement("UPDATE client SET points = ? WHERE id = ?")) {
            for (Fictif client : clients) {
                ps.setInt(1, client.points);
                ps.setInt(2, client.id);
                ps.executeUpdate();
            }
        }
    }

    private DonneesDemo() {
    }
}

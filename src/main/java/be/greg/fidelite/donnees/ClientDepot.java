package be.greg.fidelite.donnees;

import be.greg.fidelite.model.Client;
import be.greg.fidelite.model.Evenement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Toutes les requêtes SQL qui concernent les clients. */
public class ClientDepot {

    private final Connection connection;

    public ClientDepot(Connection connection) {
        this.connection = connection;
    }

    /** Les clients, du passage le plus récent au plus ancien. */
    public List<Client> tous() throws SQLException {
        String sql = """
                SELECT c.*, MAX(p.date) AS derniere_visite
                FROM client c
                LEFT JOIN passage p ON p.client_id = c.id
                GROUP BY c.id
                ORDER BY derniere_visite DESC, c.prenom""";
        List<Client> clients = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                clients.add(lire(rs));
            }
        }
        return clients;
    }

    /** Le client qui a ce QR code, ou null si la carte est inconnue. */
    public Client parCodeQr(String codeQr) throws SQLException {
        String sql = """
                SELECT c.*, MAX(p.date) AS derniere_visite
                FROM client c
                LEFT JOIN passage p ON p.client_id = c.id
                WHERE c.code_qr = ?
                GROUP BY c.id""";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, codeQr);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lire(rs) : null;
            }
        }
    }

    /** Le nombre de passages par jour, depuis une date. Un jour sans passage n'y est pas. */
    public Map<LocalDate, Integer> passagesParJour(LocalDate debut) throws SQLException {
        String sql = """
                SELECT date, COUNT(*) AS nombre
                FROM passage
                WHERE date >= ?
                GROUP BY date""";
        Map<LocalDate, Integer> passages = new HashMap<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, debut.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    passages.put(LocalDate.parse(rs.getString("date")), rs.getInt("nombre"));
                }
            }
        }
        return passages;
    }

    /** Le nombre de récompenses données depuis une date. */
    public int nombreRecompenses(LocalDate debut) throws SQLException {
        String sql = "SELECT COUNT(*) AS nombre FROM recompense WHERE date >= ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, debut.toString());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("nombre");
            }
        }
    }

    /** Transforme la ligne actuelle du résultat en Client. */
    private Client lire(ResultSet rs) throws SQLException {
        String visite = rs.getString("derniere_visite");
        return new Client(
                rs.getInt("id"),
                rs.getString("code_qr"),
                rs.getString("nom"),
                rs.getString("prenom"),
                rs.getInt("points"),
                LocalDate.parse(rs.getString("date_inscription")),
                visite == null ? null : LocalDate.parse(visite));
    }

    /** Enregistre un passage et ajoute 1 point. */
    public void ajouterPoint(int clientId) throws SQLException {
        modifierPoints(clientId,
                "UPDATE client SET points = points + 1 WHERE id = ? AND points < 10",
                "INSERT INTO passage (client_id, date) VALUES (?, ?)");
    }

    /** Enregistre une récompense et remet les points à 0. */
    public void donnerRecompense(int clientId) throws SQLException {
        modifierPoints(clientId,
                "UPDATE client SET points = 0 WHERE id = ? AND points = 10",
                "INSERT INTO recompense (client_id, date) VALUES (?, ?)");
    }

    /** Fait les deux requêtes dans une transaction : les deux réussissent, ou aucune. */
    private void modifierPoints(int clientId, String sqlPoints, String sqlHistorique) throws SQLException {
        connection.setAutoCommit(false);
        try (PreparedStatement points = connection.prepareStatement(sqlPoints);
             PreparedStatement historique = connection.prepareStatement(sqlHistorique)) {
            points.setInt(1, clientId);
            if (points.executeUpdate() != 1) {
                throw new SQLException("Les points de ce client ne permettent pas cette action");
            }
            historique.setInt(1, clientId);
            historique.setString(2, LocalDate.now().toString());
            historique.executeUpdate();
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    /** Ajoute un client et renvoie son id. */
    public int ajouter(String codeQr, String nom, String prenom,
                       String email, String telephone) throws SQLException {
        String sql = """
                INSERT INTO CLIENT (code_qr, nom, prenom, email, telephone, date_inscription)
                VALUES (?,?,?,?,?,?)
                RETURNING id""";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, codeQr);
            ps.setString(2,nom);
            ps.setString(3,prenom);
            ps.setString(4,email);
            ps.setString(5,telephone);
            ps.setString(6,LocalDate.now().toString());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("id");
            }
        }
    }

    /** Les passages et les récompenses d'un client, du plus récent au plus ancien. */
    public List<Evenement> historique(int clientId, int maximum) throws SQLException {
        String sql = """
                SELECT date, '+1 point' AS libelle, 0 AS ordre, id FROM passage WHERE client_id = ?
                UNION ALL
                SELECT date, 'Récompense donnée', 1, id FROM recompense WHERE client_id = ?
                ORDER BY date DESC, ordre DESC, id DESC
                LIMIT ?""";
        List<Evenement> evenements = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            ps.setInt(2, clientId);
            ps.setInt(3, maximum);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    evenements.add(new Evenement(
                            LocalDate.parse(rs.getString("date")), rs.getString("libelle")));
                }
            }
        }
        return evenements;
    }


}

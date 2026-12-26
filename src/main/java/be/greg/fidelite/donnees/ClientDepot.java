package be.greg.fidelite.donnees;

import be.greg.fidelite.model.Client;
import be.greg.fidelite.model.Evenement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ClientDepot {

    private final Connection connection;

    public ClientDepot(Connection connection) {
        this.connection = connection;
    }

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
                String visite = rs.getString("derniere_visite");
                clients.add(new Client(
                        rs.getInt("id"),
                        rs.getString("code_qr"),
                        rs.getString("nom"),
                        rs.getString("prenom"),
                        rs.getInt("points"),
                        LocalDate.parse(rs.getString("date_inscription")),
                        visite == null ? null : LocalDate.parse(visite)));
            }
        }
        return clients;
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

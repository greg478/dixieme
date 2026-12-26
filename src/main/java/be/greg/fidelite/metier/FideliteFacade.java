package be.greg.fidelite.metier;

import be.greg.fidelite.donnees.BaseDeDonnees;
import be.greg.fidelite.donnees.ClientDepot;
import be.greg.fidelite.donnees.DonneesDemo;
import be.greg.fidelite.model.Client;
import be.greg.fidelite.model.Evenement;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class FideliteFacade implements AutoCloseable {

    private final BaseDeDonnees base;
    private final ClientDepot clients;

    public FideliteFacade(String fichier) {
        try {
            base = new BaseDeDonnees(fichier);
            DonneesDemo.ajouterSiVide(base.connection());
            clients = new ClientDepot(base.connection());
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible d'ouvrir la base de données", e);
        }
    }

    public List<Client> clients () {
        try {
            return clients.tous();
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de lire les clients", e);
        }
    }

    public Client creerClient(String nom, String prenom, String email, String telephone) {
        String codeQr = UUID.randomUUID().toString();
        try {
            int id = clients.ajouter(codeQr, nom, prenom, email, telephone);
            return new Client(id, codeQr,nom, prenom, 0, LocalDate.now(), null);
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de créer le client", e);
        }
    }

    public Client trouverParQrCode(String codeQr) {
        try {
            return clients.parCodeQr(codeQr);
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de chercher la carte", e);
        }
    }

    public Client ajouterPoint(Client client) {
        try {
            clients.ajouterPoint(client.id());
            return clients.parCodeQr(client.codeQr());
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible d'ajouter le point", e);
        }
    }

    public Client donnerRecompense(Client client) {
        try {
            clients.donnerRecompense(client.id());
            return clients.parCodeQr(client.codeQr());
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de donner la récompense", e);
        }
    }

    public List<Evenement> historique(Client client, int maximum) {
        try {
            return clients.historique(client.id(),maximum);
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de lir l'historique", e);
        }
    }

    @Override
    public void close() {
        try {
            base.close();
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de fermer la base de données", e);
        }
    }
}

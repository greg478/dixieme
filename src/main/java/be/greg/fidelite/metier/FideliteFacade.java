package be.greg.fidelite.metier;

import be.greg.fidelite.donnees.BaseDeDonnees;
import be.greg.fidelite.donnees.ClientDepot;
import be.greg.fidelite.donnees.DonneesDemo;
import be.greg.fidelite.model.Client;
import be.greg.fidelite.model.Evenement;
import be.greg.fidelite.model.Statistiques;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;

/** Le seul point d'entrée des écrans : ils ne connaissent ni SQL ni SQLite. */
public class FideliteFacade implements AutoCloseable {

    private static final String FICHIER_DEMO = "demo.db";
    private static final int POINTS_BIENTOT = 8;
    private static final int MAXIMUM_BIENTOT = 5;

    private final BaseDeDonnees base;
    private final ClientDepot clients;

    public FideliteFacade(String fichier) {
        try {
            base = new BaseDeDonnees(fichier);
            clients = new ClientDepot(base.connection());
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible d'ouvrir la base de données", e);
        }
    }

    /** Le mode démo : une base à part, recréée à neuf à chaque lancement. */
    public static FideliteFacade demo() {
        try {
            Files.deleteIfExists(Path.of(FICHIER_DEMO));
            FideliteFacade facade = new FideliteFacade(FICHIER_DEMO);
            DonneesDemo.remplir(facade.base.connection());
            return facade;
        } catch (IOException | SQLException e) {
            throw new IllegalStateException("Impossible de préparer la démo", e);
        }
    }

    public List<Client> clients () {
        try {
            return clients.tous();
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de lire les clients", e);
        }
    }

    /** Crée un client avec un QR code unique. L'e-mail et le téléphone peuvent être null. */
    public Client creerClient(String nom, String prenom, String email, String telephone) {
        String codeQr = UUID.randomUUID().toString();
        try {
            int id = clients.ajouter(codeQr, nom, prenom, email, telephone);
            return new Client(id, codeQr,nom, prenom, 0, LocalDate.now(), null);
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de créer le client", e);
        }
    }

    /** Le client qui a ce QR code, ou null si la carte est inconnue. */
    public Client trouverParQrCode(String codeQr) {
        try {
            return clients.parCodeQr(codeQr);
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de chercher la carte", e);
        }
    }

    /** Ajoute 1 point et renvoie le client à jour. */
    public Client ajouterPoint(Client client) {
        try {
            clients.ajouterPoint(client.id());
            return clients.parCodeQr(client.codeQr());
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible d'ajouter le point", e);
        }
    }

    /** Remet les points à 0 et renvoie le client à jour. */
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

    /** Les chiffres de la semaine en cours, du lundi au dimanche. */
    public Statistiques statistiques() {
        LocalDate lundi = LocalDate.now().with(DayOfWeek.MONDAY);
        try {
            Map<LocalDate, Integer> trouves = clients.passagesParJour(lundi);
            Map<LocalDate, Integer> semaine = new LinkedHashMap<>();
            for (int i = 0; i < 7; i++) {
                LocalDate jour = lundi.plusDays(i);
                semaine.put(jour, trouves.getOrDefault(jour,0));
            }
            List<Client> tous = clients.tous();
            List<Client> bientot = tous.stream().filter(c -> c.points() >= POINTS_BIENTOT && !c.recompenseDisponible()).sorted(Comparator.comparingInt(Client::points).reversed()).limit(MAXIMUM_BIENTOT).toList();
            return new Statistiques(tous.size(), clients.nombreRecompenses(lundi), semaine, bientot);
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de calculer les statistiques", e);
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

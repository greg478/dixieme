package be.greg.fidelite.vue;

import be.greg.fidelite.metier.FideliteFacade;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.io.UncheckedIOException;


public class MenuController {

    @FXML private StackPane page;
    @FXML private ToggleButton boutonScan;
    @FXML private ToggleButton boutonNouveau;
    @FXML private ToggleButton boutonClients;
    @FXML private ToggleButton boutonStats;

    private final FideliteFacade facade;

    public MenuController(FideliteFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        ouvrirClients();
    }

    @FXML
    private void ouvrirScan() {
        afficher(boutonScan, aVenir("Scan"));
    }

    @FXML
    private void ouvrirNouveau() {
        afficher(boutonNouveau, charger("nouveau.fxml"));
    }

    @FXML
    private void ouvrirClients() {
        afficher(boutonClients, charger("clients.fxml"));
    }

    @FXML
    private void ouvrirStats() {
        afficher(boutonStats, aVenir("Tableau de bord"));
    }

    private void afficher(ToggleButton bouton, Node contenu) {
        bouton.setSelected(true);
        page.getChildren().setAll(contenu);
    }

    private Node charger(String fichier) {
        FXMLLoader chargeur = new FXMLLoader(getClass().getResource("/be/greg/fidelite/" + fichier));
        // Par défaut JavaFX crée les contrôleurs sans argument : ici on leur donne la façade.
        chargeur.setControllerFactory(this::creerControleur);
        try {
            return chargeur.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de charger " + fichier, e);
        }
    }

    private Object creerControleur(Class<?> type) {
        if (type == ClientsController.class) {
            return new ClientsController(facade, this::ouvrirNouveau);
        }
        if (type == FicheController.class) {
            return new FicheController(facade);
        }
        if (type == NouveauController.class) {
            return new NouveauController(facade);
        }
        throw new IllegalArgumentException("Contrôleur inconnu : " + type);
    }

    private Node aVenir(String titre) {
        Label texte = new Label(titre + " : écran à venir");
        texte.getStyleClass().add("texte-secondaire");
        return texte;
    }
}

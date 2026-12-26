package be.greg.fidelite.vue;

import be.greg.fidelite.metier.FideliteFacade;
import be.greg.fidelite.model.Client;
import be.greg.fidelite.model.Evenement;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.time.format.DateTimeFormatter;

/** Le panneau de droite : les points et l'historique d'un client. */
public class FicheController {

    static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int LIGNES_HISTORIQUE = 8;

    @FXML
    private Label vide;
    @FXML private VBox contenu;
    @FXML private Label nom;
    @FXML private Label inscription;
    @FXML private HBox ronds;
    @FXML private Label points;
    @FXML private Label message;
    @FXML private VBox historique;
    @FXML private VBox actions;
    @FXML private Button boutonQr;

    private final FideliteFacade facade;
    private Client client;

    public FicheController(FideliteFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        afficher(null);
    }

    /** Sur l'écran Scan : un autre texte d'attente et des boutons sous les points. */
    void utiliserPourScan(Button... boutons) {
        vide.setText("En attente d'une carte");
        actions.getChildren().setAll(boutons);
        VBox.setMargin(actions, new Insets(16, 0, 0, 0));
        boutonQr.setVisible(false);
        boutonQr.setManaged(false);
    }

    /** Affiche un client, ou « Sélectionnez un client » si on reçoit null. */
    public void afficher(Client client) {
        this.client = client;
        vide.setVisible(client == null);
        contenu.setVisible(client != null);
        if (client == null) {
            return;
        }
        nom.setText(client.nomComplet());
        inscription.setText("Carte créée le " + client.dateInscription().format(FORMAT_DATE));
        points.setText(client.points() + "/" + Client.POINTS_RECOMPENSE);
        message.setText(texteMessage(client));

        ronds.getChildren().clear();
        for (int i = 0; i < Client.POINTS_RECOMPENSE; i++) {
            Circle rond = new Circle(8.5);
            rond.getStyleClass().add(i < client.points() ? "rond-plein" : "rond-vide");
            ronds.getChildren().add(rond);
        }

        historique.getChildren().clear();
        for (Evenement e : facade.historique(client, LIGNES_HISTORIQUE)) {
            historique.getChildren().add(ligne(e));
        }
    }

    private String texteMessage(Client client) {
        if (client.recompenseDisponible()) {
            return "Récompense disponible";
        }
        int reste = Client.POINTS_RECOMPENSE - client.points();
        return "Encore " + reste + (reste > 1 ? " points" : " point") + " avant la récompense";
    }

    private HBox ligne(Evenement e) {
        Label date = new Label(e.date().format(FORMAT_DATE));
        date.getStyleClass().add("texte-secondaire");
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Label libelle = new Label(e.libelle());
        libelle.getStyleClass().add("texte-moyen");
        return new HBox(date, espace, libelle);
    }

    @FXML
    private void voirQrCode() {
        Dialog<Void> fenetre = new Dialog<>();
        fenetre.initOwner(contenu.getScene().getWindow());
        fenetre.setTitle("Carte de " + client.nomComplet());
        fenetre.getDialogPane().setContent(new ImageView(QrCode.image(client.codeQr(), 300)));
        fenetre.getDialogPane().getButtonTypes().add(new ButtonType("Fermer", ButtonBar.ButtonData.CANCEL_CLOSE));
        fenetre.showAndWait();
    }
}

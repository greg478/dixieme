package be.greg.fidelite.vue;

import be.greg.fidelite.metier.FideliteFacade;
import be.greg.fidelite.model.Client;
import javafx.fxml.FXML;
import javafx.print.PrinterJob;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;

/** L'écran Nouveau : le formulaire à gauche, la carte créée à droite. */
public class NouveauController {

    @FXML private TextField prenom;
    @FXML private TextField nom;
    @FXML private TextField email;
    @FXML private TextField telephone;
    @FXML private Label message;
    @FXML private Button boutonCreer;
    @FXML private Button boutonRecommencer;

    @FXML private Label vide;
    @FXML private VBox carte;
    @FXML private Label carteNom;
    @FXML private Label carteDate;
    @FXML private ImageView carteQr;
    @FXML private VBox zoneImpression;

    private final FideliteFacade facade;
    private Client client;

    public NouveauController(FideliteFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        recommencer();
    }

    @FXML
    private void creer() {
        String erreur = verifier();
        if (erreur != null) {
            afficherMessage(erreur, "message-erreur");
            return;
        }
        client = facade.creerClient(nom.getText().strip(), prenom.getText().strip(),
                ouNull(email.getText()), telephoneComplet());

        carteNom.setText(client.nomComplet());
        carteDate.setText("Carte créée le " + client.dateInscription().format(FicheController.FORMAT_DATE));
        carteQr.setImage(QrCode.image(client.codeQr(), 240));
        afficherMessage("Carte créée", "message-succes");
        afficherEtat(true);
        boutonRecommencer.requestFocus();
    }

    /** Vide le formulaire pour inscrire quelqu'un d'autre. */
    @FXML
    private void recommencer() {
        client = null;
        for (TextField champ : champs()) {
            champ.clear();
        }
        message.setText("");
        afficherEtat(false);
        prenom.requestFocus();
    }

    /** Une fois la carte créée, on bloque le formulaire pour ne pas créer le client deux fois. */
    private void afficherEtat(boolean cree) {
        for (TextField champ : champs()) {
            champ.setDisable(cree);
        }
        boutonCreer.setVisible(!cree);
        boutonRecommencer.setVisible(cree);
        vide.setVisible(!cree);
        carte.setVisible(cree);
    }

    private TextField[] champs() {
        return new TextField[]{prenom, nom, email, telephone};
    }

    /** Renvoie le premier problème trouvé, ou null si tout est bon. */
    private String verifier() {
        if (prenom.getText().isBlank() || nom.getText().isBlank()) {
            return "Le prénom et le nom sont obligatoires.";
        }
        if (!email.getText().isBlank() && !email.getText().strip().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return "L'adresse e-mail n'est pas valide.";
        }
        if (!telephone.getText().isBlank() && !chiffresTelephone().matches("\\d{8,9}")) {
            return "Le téléphone doit avoir 8 ou 9 chiffres après +32.";
        }
        return null;
    }

    /** « 0470 12 34 56 » devient « 470123456 ». */
    private String chiffresTelephone() {
        return telephone.getText().replaceAll("[\\s./-]", "").replaceFirst("^0", "");
    }

    private String telephoneComplet() {
        return telephone.getText().isBlank() ? null : "+32" + chiffresTelephone();
    }

    private static String ouNull(String texte) {
        return texte.isBlank() ? null : texte.strip();
    }

    private void afficherMessage(String texte, String style) {
        message.getStyleClass().removeAll("message-erreur", "message-succes");
        message.getStyleClass().add(style);
        message.setText(texte);
    }

    @FXML
    private void enregistrer() {
        FileChooser choix = new FileChooser();
        choix.setTitle("Enregistrer le QR code");
        choix.setInitialFileName("carte-" + client.id() + ".png");
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("Image PNG", "*.png"));
        File fichier = choix.showSaveDialog(carte.getScene().getWindow());
        if (fichier == null) {
            return; // l'utilisateur a annulé
        }
        try {
            QrCode.enregistrer(client.codeQr(), 600, fichier.toPath());
        } catch (IOException e) {
            alerter("Impossible d'enregistrer le fichier.");
        }
    }

    @FXML
    private void imprimer() {
        PrinterJob impression = PrinterJob.createPrinterJob();
        if (impression == null) {
            alerter("Aucune imprimante trouvée.");
            return;
        }
        if (impression.showPrintDialog(carte.getScene().getWindow())) {
            if (impression.printPage(zoneImpression)) {
                impression.endJob();
            } else {
                alerter("L'impression a échoué.");
            }
        }
    }

    private void alerter(String texte) {
        Alert alerte = new Alert(Alert.AlertType.ERROR, texte);
        alerte.setHeaderText(null);
        alerte.initOwner(carte.getScene().getWindow());
        alerte.showAndWait();
    }
}

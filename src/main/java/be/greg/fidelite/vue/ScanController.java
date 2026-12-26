package be.greg.fidelite.vue;

import be.greg.fidelite.metier.FideliteFacade;
import be.greg.fidelite.model.Client;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

/** L'écran Scan : la caméra à gauche, le client reconnu à droite. */
public class ScanController {

    /** Une carte qui reste devant la caméra n'est comptée qu'une fois. */
    private static final long DELAI_MEME_CARTE_MS = 1500;
    private static final String COCHE = "M0 14l12 12 24-26";
    private static final String CROIX = "M0 0l26 26M26 0l-26 26";

    @FXML private StackPane cadre;
    @FXML private ImageView video;
    @FXML private Region ligne;
    @FXML private SVGPath coins;
    @FXML private StackPane pastille;
    @FXML private SVGPath icone;
    @FXML private Label erreurCamera;
    @FXML private Label titre;
    @FXML private Label aide;
    @FXML private StackPane fiche;
    @FXML private FicheController ficheController;
    @FXML private VBox inconnue;

    private final FideliteFacade facade;
    private final Runnable ouvrirNouveau;
    private final Button boutonPoint = new Button("+ 1 point");
    private final Button boutonRecompense = new Button("Donner la récompense");
    private final Button boutonSuivant = new Button("Client suivant");

    private Camera camera;
    private TranslateTransition animation;
    private Client client;
    private String dernierCode;
    private long dernierPassage;

    public ScanController(FideliteFacade facade, Runnable ouvrirNouveau) {
        this.facade = facade;
        this.ouvrirNouveau = ouvrirNouveau;
    }

    @FXML
    private void initialize() {
        preparer(boutonPoint, "bouton-principal", this::ajouterPoint);
        preparer(boutonRecompense, "bouton-succes", this::donnerRecompense);
        preparer(boutonSuivant, "bouton-secondaire", this::attendre);
        ficheController.utiliserPourScan(boutonPoint, boutonRecompense, boutonSuivant);

        animation = new TranslateTransition(Duration.seconds(2), ligne);
        animation.setFromY(-200);
        animation.setToY(200);
        animation.setAutoReverse(true);
        animation.setCycleCount(Animation.INDEFINITE);
        animation.setInterpolator(Interpolator.EASE_BOTH);

        attendre();
        camera = new Camera(video::setImage, this::carteVue, this::cameraEnErreur);
        camera.demarrer();
    }

    /** Appelée par le menu quand on quitte l'écran. */
    void arreter() {
        animation.stop();
        camera.arreter();
    }

    // --- Les événements ---

    private void carteVue(String code) {
        long maintenant = System.currentTimeMillis();
        boolean memeCarte = code.equals(dernierCode)
                && maintenant - dernierPassage < DELAI_MEME_CARTE_MS;
        dernierCode = code;
        dernierPassage = maintenant;
        if (memeCarte) {
            return;
        }
        client = facade.trouverParQrCode(code);
        if (client == null) {
            afficherInconnue();
        } else {
            afficherReconnue();
        }
    }

    private void ajouterPoint() {
        client = facade.ajouterPoint(client);
        if (client.recompenseDisponible()) {
            afficherReconnue();
        } else {
            afficherClient("Point ajouté", "Merci et à bientôt !", null);
        }
    }

    private void donnerRecompense() {
        client = facade.donnerRecompense(client);
        afficherClient("Récompense donnée", "La carte repart à 0.", null);
    }

    @FXML
    private void creerCarte() {
        ouvrirNouveau.run();
    }

    private void cameraEnErreur(String message) {
        erreurCamera.setText(message);
        erreurCamera.setVisible(true);
        ligne.setVisible(false);
        coins.setVisible(false);
        titre.setText(message);
        aide.setText("Vérifiez qu'elle est branchée et qu'aucune autre application ne l'utilise.");
    }

    // --- Les états de l'écran ---

    @FXML
    private void attendre() {
        client = null;
        ficheController.afficher(null);
        changerEtat("Présentez la carte", "Placez le QR code devant la caméra", null, null);
        ligne.setVisible(true);
        animation.play();
    }

    private void afficherReconnue() {
        if (client.recompenseDisponible()) {
            afficherClient("Récompense atteinte", "10 points : le client a gagné !", boutonRecompense);
        } else {
            afficherClient("Carte reconnue", "Ajoutez le point du passage.", boutonPoint);
        }
    }

    private void afficherClient(String texte, String detail, Button action) {
        ficheController.afficher(client);
        montrer(boutonPoint, action == boutonPoint);
        montrer(boutonRecompense, action == boutonRecompense);
        changerEtat(texte, detail, "reconnue", COCHE);
    }

    private void afficherInconnue() {
        changerEtat("Carte inconnue", "Ce QR code ne correspond à aucun client.", "erreur", CROIX);
        fiche.setVisible(false);
        inconnue.setVisible(true);
    }

    /** Change le texte, la couleur du cadre et l'icône. style et dessin valent null en attente. */
    private void changerEtat(String texte, String detail, String style, String dessin) {
        titre.setText(texte);
        aide.setText(detail);
        cadre.getStyleClass().removeAll("reconnue", "erreur");
        if (style != null) {
            cadre.getStyleClass().add(style);
        }
        boolean attente = dessin == null;
        icone.setContent(attente ? "" : dessin);
        pastille.setVisible(!attente);
        coins.setVisible(attente);
        ligne.setVisible(attente);
        if (!attente) {
            animation.stop();
        }
        fiche.setVisible(true);
        inconnue.setVisible(false);
    }

    private static void preparer(Button bouton, String style, Runnable action) {
        bouton.getStyleClass().add(style);
        bouton.setMaxWidth(Double.MAX_VALUE);
        bouton.setOnAction(e -> action.run());
    }

    private static void montrer(Button bouton, boolean visible) {
        bouton.setVisible(visible);
        bouton.setManaged(visible);
    }
}

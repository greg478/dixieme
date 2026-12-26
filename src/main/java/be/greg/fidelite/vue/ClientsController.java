package be.greg.fidelite.vue;

import be.greg.fidelite.metier.FideliteFacade;
import be.greg.fidelite.model.Client;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.text.Normalizer;

/** L'écran Clients : la recherche, le tableau et la fiche à droite. */
public class ClientsController {
    @FXML
    private TextField recherche;
    @FXML private TableView<Client> tableau;
    @FXML private TableColumn<Client, String> colonneNom;
    @FXML private TableColumn<Client, Client> colonnePoints;
    @FXML private TableColumn<Client, String> colonneVisite;
    @FXML private Label compteur;
    /** Le contrôleur de fiche.fxml, inclus dans clients.fxml avec fx:id="fiche". */
    @FXML private FicheController ficheController;

    private final FideliteFacade facade;
    private final Runnable ouvrirNouveau;

    public ClientsController(FideliteFacade facade, Runnable ouvrirNouveau) {
        this.facade = facade;
        this.ouvrirNouveau = ouvrirNouveau;
    }

    @FXML
    private void initialize() {
        colonneNom.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().nomComplet()));
        colonnePoints.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        colonnePoints.setCellFactory(c -> new CellulePoints());
        colonneVisite.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().derniereVisite() == null ? "Jamais"
                        : c.getValue().derniereVisite().format(FicheController.FORMAT_DATE)));

        FilteredList<Client> visibles =
                new FilteredList<>(FXCollections.observableArrayList(facade.clients()));
        tableau.setItems(visibles);
        tableau.setPlaceholder(new Label("Aucun client trouvé"));
        afficherCompteur(visibles);

        recherche.textProperty().addListener((obs, avant, texte) -> {
            String cherche = simplifier(texte);
            visibles.setPredicate(c -> simplifier(c.nomComplet()).contains(cherche));
            afficherCompteur(visibles);
        });
        tableau.getSelectionModel().selectedItemProperty().addListener(
                (obs, avant, client) -> ficheController.afficher(client));
    }

    private void afficherCompteur(FilteredList<Client> visibles) {
        compteur.setText(visibles.size() + " sur " + visibles.getSource().size() + " clients");
    }

    /** Minuscules et sans accents, pour que « francois » trouve « François ». */
    private static String simplifier(String texte) {
        return Normalizer.normalize(texte.strip().toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    @FXML
    private void nouveauClient() {
        ouvrirNouveau.run();
    }


    private static class CellulePoints extends TableCell<Client, Client> {
        @Override
        protected void updateItem(Client client, boolean vide) {
            super.updateItem(client, vide);
            getStyleClass().remove("points-atteints");
            if (vide || client == null) {
                setText(null);
                return;
            }
            setText(client.points() + "/" + Client.POINTS_RECOMPENSE);
            if (client.recompenseDisponible()) {
                getStyleClass().add("points-atteints");
            }
        }
    }
}

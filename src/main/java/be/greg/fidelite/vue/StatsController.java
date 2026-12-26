package be.greg.fidelite.vue;

import be.greg.fidelite.metier.FideliteFacade;
import be.greg.fidelite.model.Client;
import be.greg.fidelite.model.Statistiques;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Map;

/** L'écran Stats : les chiffres et le graphique de la semaine. */
public class StatsController {

    @FXML private Label nombreClients;
    @FXML private Label nombrePassages;
    @FXML private Label nombreRecompenses;
    @FXML private BarChart<String, Number> graphique;
    @FXML private NumberAxis axeNombres;
    @FXML private VBox bientot;

    private final FideliteFacade facade;

    public StatsController(FideliteFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        Statistiques stats = facade.statistiques();
        nombreClients.setText(String.valueOf(stats.clients()));
        nombrePassages.setText(String.valueOf(stats.passages()));
        nombreRecompenses.setText(String.valueOf(stats.recompenses()));
        remplirGraphique(stats.passagesParJour());
        remplirBientot(stats);
    }

    private void remplirGraphique(Map<LocalDate, Integer> passages) {
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        int maximum = 1;
        for (Map.Entry<LocalDate, Integer> jour : passages.entrySet()) {
            serie.getData().add(new XYChart.Data<>(nomCourt(jour.getKey().getDayOfWeek()), jour.getValue()));
            maximum = Math.max(maximum, jour.getValue());
        }
        // Un peu de place au-dessus de la plus haute barre pour écrire son nombre.
        axeNombres.setUpperBound(maximum * 1.15);
        graphique.getData().add(serie);

        // Les barres n'existent qu'une fois la série ajoutée au graphique.
        for (XYChart.Data<String, Number> donnee : serie.getData()) {
            Label nombre = new Label(donnee.getYValue().toString());
            nombre.getStyleClass().add("nombre-barre");
            nombre.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
            nombre.setTranslateY(-24);
            StackPane barre = (StackPane) donnee.getNode();
            StackPane.setAlignment(nombre, Pos.TOP_CENTER);
            barre.getChildren().add(nombre);
        }
    }

    private void remplirBientot(Statistiques stats) {
        if (stats.bientotRecompenses().isEmpty()) {
            Label vide = new Label("Personne pour l'instant");
            vide.getStyleClass().add("texte-secondaire");
            bientot.getChildren().add(vide);
        }
        for (Client client : stats.bientotRecompenses()) {
            Label nom = new Label(client.nomComplet());
            Region espace = new Region();
            HBox.setHgrow(espace, Priority.ALWAYS);
            Label points = new Label(client.points() + "/" + Client.POINTS_RECOMPENSE);
            points.setMinWidth(Region.USE_PREF_SIZE);
            points.getStyleClass().add("texte-moyen");
            bientot.getChildren().add(new HBox(nom, espace, points));
        }
    }

    private static String nomCourt(DayOfWeek jour) {
        return switch (jour) {
            case MONDAY -> "Lun";
            case TUESDAY -> "Mar";
            case WEDNESDAY -> "Mer";
            case THURSDAY -> "Jeu";
            case FRIDAY -> "Ven";
            case SATURDAY -> "Sam";
            case SUNDAY -> "Dim";
        };
    }
}

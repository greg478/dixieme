package be.greg.fidelite;

import be.greg.fidelite.metier.FideliteFacade;
import be.greg.fidelite.vue.MenuController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {

    private FideliteFacade facade;
    private MenuController menu;

    @Override
    public void start(Stage stage) throws IOException {
        for (String police : new String[]{"400Regular", "500Medium", "600SemiBold"}) {
            Font.loadFont(App.class.getResourceAsStream("polices/Inter_" + police + ".ttf"), 14);
        }
        // Avec l'argument « demo », on utilise les clients fictifs au lieu de la vraie base.
        boolean demo = getParameters().getRaw().contains("demo");
        facade = demo ? FideliteFacade.demo() : new FideliteFacade("fidelite.db");

        FXMLLoader chargeur = new FXMLLoader(App.class.getResource("menu.fxml"));
        chargeur.setControllerFactory(type -> menu = new MenuController(facade));

        Scene scene = new Scene(chargeur.load(), 1280, 800);
        scene.getStylesheets().add(App.class.getResource("style.css").toExternalForm());
        stage.setScene(scene);
        stage.setTitle("Carte de fidélité");
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.show();
    }

    @Override
    public void stop() {
        if (menu != null) {
            menu.fermer();
        }
        if (facade != null) {
            facade.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}

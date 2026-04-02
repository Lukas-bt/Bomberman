package iut.clientside;

import iut.clientside.model.PlayerConfig;
import iut.clientside.network.NetworkManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Point d'entrée principal de l'application cliente JavaFX.
 * Initialise la fenêtre principale (Stage), charge la première vue (Menu Principal) 
 * et lance la connexion initiale au serveur central.
 */
public class HelloApplication extends Application {

    /** Le Stage (fenêtre) principal de l'application. */
    private static Stage primaryStage;

    /**
     * Méthode de démarrage standard de JavaFX.
     * Configure et affiche la fenêtre principale à l'écran.
     * @param stage Le Stage initial fourni par le runtime JavaFX.
     * @throws IOException Si l'interface FXML de base ne peut pas être chargée.
     */
    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("helloView.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1280, 720);
        stage.setTitle("BomberMan");
        stage.setScene(scene);
        stage.setFullScreen(PlayerConfig.getInstance().isFullscreen());
        stage.setFullScreenExitHint("");
        stage.show();
        
        // Connexion immédiate au serveur au démarrage
        NetworkManager.getInstance().connect("localhost", 3003);
    }

    /**
     * Fournit un accès global au Stage principal de l'application (utilisé par d'autres classes pour du redimensionnement).
     * @return La fenêtre principale (Stage).
     */
    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    /**
     * Le point d'entrée standard de l'application (main).
     * @param args Les arguments de la ligne de commande.
     */
    public static void main(String[] args) {
        launch();
    }
}
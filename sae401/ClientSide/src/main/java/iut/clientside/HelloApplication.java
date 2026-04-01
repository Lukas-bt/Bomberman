package iut.clientside;

import iut.clientside.model.PlayerConfig;
import iut.clientside.network.NetworkManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {

    private static Stage primaryStage;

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
        NetworkManager.getInstance().connect("10.42.17.92", 3003);
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        launch();
    }
}
package iut.clientside;

<<<<<<< Updated upstream
=======
import iut.clientside.model.PlayerConfig;
import iut.clientside.network.NetworkManager;
>>>>>>> Stashed changes
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 320, 240);
        stage.setTitle("Hello!");
        stage.setScene(scene);
        stage.show();
        NetworkManager.getInstance().connect("localhost", 3003);
    }

    public static void main(String[] args) {
        launch();
    }
}
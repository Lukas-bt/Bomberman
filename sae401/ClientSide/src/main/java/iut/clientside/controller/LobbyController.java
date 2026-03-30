package iut.clientside.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URL;

public class LobbyController {

    @FXML private StackPane racinePane;
    @FXML private MediaView mediaViewFond;
    @FXML private ListView<String> listeArenes;

    @FXML
    public void initialize() {
        ObservableList<String> items = FXCollections.observableArrayList(
                "Arena-0 (2/5 joueurs)",
                "Arena-1 (0/5 joueurs)",
                "Arena-2 (4/5 joueurs)",
                "Arena-3 (Full)"
        );
        listeArenes.setItems(items);

        listeArenes.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("-fx-background-color: transparent;");
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: white; -fx-background-color: rgba(255,255,255,0.05); -fx-font-weight: bold; -fx-padding: 10;");
                }
            }
        });

        configurerFondVideo();
    }

    private void configurerFondVideo() {
        URL mediaUrl = getClass().getResource("/iut/clientside/media/MainPage.mp4");
        if (mediaUrl != null) {
            Media media = new Media(mediaUrl.toExternalForm());
            MediaPlayer mediaPlayer = new MediaPlayer(media);
            mediaViewFond.setMediaPlayer(mediaPlayer);

            mediaViewFond.setPreserveRatio(true);
            mediaViewFond.fitWidthProperty().bind(racinePane.widthProperty());
            mediaViewFond.fitHeightProperty().bind(racinePane.heightProperty());

            mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            mediaPlayer.play();
        }
    }

    @FXML
    private void rejoindreArene() {
        String selection = listeArenes.getSelectionModel().getSelectedItem();
        if (selection != null && !selection.contains("Full")) {
            System.out.println("Lancement du jeu depuis le Lobby...");
            changerDeScene("/iut/clientside/jeuView.fxml");
        }
    }

    @FXML
    private void retourMenu() {
        changerDeScene("/iut/clientside/helloView.fxml");
    }

    private void changerDeScene(String fxmlPath) {
        try {
            stoperVideo();
            Stage stage = (Stage) racinePane.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));

            // On charge la nouvelle scène
            Scene scene = new Scene(loader.load());
            stage.setScene(scene);

            // CRUCIAL : Si on va vers le jeu, on initialise le clavier sinon ça plante ou on ne bouge pas
            if (fxmlPath.contains("jeuView")) {
                JeuController controller = loader.getController();
                controller.initKeyboard(scene);
            }
        } catch (IOException e) {
            System.err.println("Erreur de transition vers : " + fxmlPath);
            e.printStackTrace();
        }
    }

    private void stoperVideo() {
        if (mediaViewFond != null && mediaViewFond.getMediaPlayer() != null) {
            mediaViewFond.getMediaPlayer().stop();
            mediaViewFond.getMediaPlayer().dispose();
        }
    }
}
package iut.clientside.controller;

import iut.clientside.model.PlayerConfig;
import javafx.application.Platform;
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

    private MediaPlayer mediaPlayer;

    @FXML
    public void initialize() {
        racinePane.setStyle("-fx-background-color: black;");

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
            mediaPlayer = new MediaPlayer(media);
            mediaViewFond.setMediaPlayer(mediaPlayer);

            mediaViewFond.setPreserveRatio(true);
            mediaViewFond.fitWidthProperty().bind(racinePane.widthProperty());
            mediaViewFond.fitHeightProperty().bind(racinePane.heightProperty());

            mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            mediaPlayer.setAutoPlay(true); // Lancement automatique propre
        }
    }

    @FXML
    private void rejoindreArene() {
        String selection = listeArenes.getSelectionModel().getSelectedItem();
        if (selection != null && !selection.contains("Full")) {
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
            Scene scene = new Scene(loader.load());
            stage.setScene(scene);

            Platform.runLater(() -> stage.setFullScreen(PlayerConfig.getInstance().isFullscreen()));

            if (fxmlPath.contains("jeuView")) {
                JeuController controller = loader.getController();
                controller.initKeyboard(scene);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void stoperVideo() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
        }
    }
}
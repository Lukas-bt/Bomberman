package iut.clientside.controller;

import iut.clientside.model.PlayerConfig;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;

import java.io.IOException;

public class EndGameController {

    @FXML private StackPane racinePane;
    @FXML private MediaView mediaViewFond;
    @FXML private Label endMessageLabel;

    private MediaPlayer mediaPlayer;

    @FXML
    public void initialize() {
        racinePane.setStyle("-fx-background-color: black;");
        mediaPlayer = ViewControllerHelper.configurerFondVideo(
                this,
                "/iut/clientside/media/MainPage.mp4",
                mediaViewFond,
                racinePane
        );
    }

    public void setEndGameMessage(String message) {
        if (endMessageLabel != null && message != null && !message.isBlank()) {
            endMessageLabel.setText(message);
        }
    }

    @FXML
    private void retourMenu() {
        try {
            // 🚨 1. L'ÉTAPE CRUCIALE : Dire au serveur qu'on quitte la partie
            String pseudo = iut.clientside.model.PlayerConfig.getInstance().getPseudo();
            iut.clientside.network.NetworkManager.getInstance().send(new iut.messages.PlayerLeaveMessage(pseudo));

            // 2. On arrête la vidéo de fond
            if (mediaPlayer != null) {
                mediaPlayer.stop();
            }

            // 3. On retourne sur l'écran des salons (LobbyView)
            Stage stage = (Stage) racinePane.getScene().getWindow();
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/iut/clientside/lobbyView.fxml"));
            javafx.scene.Scene scene = new javafx.scene.Scene(loader.load());
            stage.setScene(scene);

            // 4. On remet le plein écran si besoin
            javafx.application.Platform.runLater(() -> stage.setFullScreen(iut.clientside.model.PlayerConfig.getInstance().isFullscreen()));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    private void stoperVideo() {
        ViewControllerHelper.stoperVideo(mediaPlayer);
        mediaPlayer = null;
    }
}
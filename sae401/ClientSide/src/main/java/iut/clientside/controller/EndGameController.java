package iut.clientside.controller;

import iut.clientside.model.PlayerConfig;
import iut.clientside.network.NetworkManager;
import iut.messages.PlayerLeaveMessage;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class EndGameController {

    @FXML private StackPane racinePane;
    @FXML private MediaView mediaViewFond;

    private MediaPlayer mediaPlayer;

    @FXML
    public void initialize() {
        racinePane.setStyle("-fx-background-color: black;");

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
    private void retourMenu() {
        try {
            // 1. On dit au serveur qu'on quitte le salon
            String pseudo = PlayerConfig.getInstance().getPseudo();
            NetworkManager.getInstance().send(new PlayerLeaveMessage(pseudo));

            stoperVideo();

            // 2. On change vers lobbyView.fxml
            Stage stage = (Stage) racinePane.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/iut/clientside/lobbyView.fxml"));
            Scene scene = new Scene(loader.load());
            stage.setScene(scene);

            Platform.runLater(() -> stage.setFullScreen(PlayerConfig.getInstance().isFullscreen()));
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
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
            stoperVideo();
            Stage stage = (Stage) racinePane.getScene().getWindow();
            boolean fullscreen = PlayerConfig.getInstance().isFullscreen();
            double targetWidth = Math.max(stage.getWidth(), 1280);
            double targetHeight = Math.max(stage.getHeight(), 720);

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/iut/clientside/helloView.fxml"));
            Scene scene = new Scene(loader.load(), targetWidth, targetHeight);
            stage.setScene(scene);

            if (!fullscreen) {
                stage.setWidth(targetWidth);
                stage.setHeight(targetHeight);
                stage.centerOnScreen();
            }

            Platform.runLater(() -> stage.setFullScreen(fullscreen));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void stoperVideo() {
        ViewControllerHelper.stoperVideo(mediaPlayer);
        mediaPlayer = null;
    }
}
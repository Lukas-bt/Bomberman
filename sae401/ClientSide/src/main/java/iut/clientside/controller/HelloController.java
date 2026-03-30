package iut.clientside.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane; // N'oublie pas cet import !
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class HelloController {

    @FXML
    private StackPane racinePane;

    @FXML
    private MediaView mediaViewFond;

    @FXML
    public void initialize() {
        URL videoUrl = getClass().getResource("/iut/clientside/media/MainPage.mp4");

        if (videoUrl != null) {
            Media media = new Media(videoUrl.toString());
            MediaPlayer mediaPlayer = new MediaPlayer(media);
            mediaViewFond.setMediaPlayer(mediaPlayer);

            mediaViewFond.fitWidthProperty().bind(racinePane.widthProperty());
            mediaViewFond.fitHeightProperty().bind(racinePane.heightProperty());


            mediaViewFond.setPreserveRatio(false);

            mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            mediaPlayer.play();
        } else {
            System.err.println("Erreur : La vidéo fond.mp4 est introuvable au chemin indiqué.");
        }
    }

    @FXML
    protected void quitterJeu() {
        Platform.exit();

        System.exit(0);
    }

    @FXML
    protected void openSettings() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/iut/clientside/settings/Settings.fxml"));
            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle("Paramètres");
            stage.setScene(new Scene(root));

            stage.initModality(Modality.APPLICATION_MODAL);

            stage.showAndWait();

        } catch (IOException e) {
            System.err.println("Erreur : Impossible de charger le menu des paramètres !");
            e.printStackTrace();
        } catch (IllegalStateException e) {
            System.err.println("Le fichier Settings.fxml n'existe pas encore à ce chemin.");
        }
    }
}
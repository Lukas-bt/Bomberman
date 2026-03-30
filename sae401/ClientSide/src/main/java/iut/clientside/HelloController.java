package iut.clientside;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.layout.StackPane; // N'oublie pas cet import !
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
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
}
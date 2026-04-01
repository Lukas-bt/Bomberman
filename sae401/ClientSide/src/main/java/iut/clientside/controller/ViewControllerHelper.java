package iut.clientside.controller;

import javafx.scene.layout.Pane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;

import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ViewControllerHelper {

    private static final Logger LOGGER = Logger.getLogger(ViewControllerHelper.class.getName());

    public static MediaPlayer configurerFondVideo(Object controller, String mediaPath, MediaView mediaView, Pane rootPane) {
        URL mediaUrl = controller.getClass().getResource(mediaPath);
        if (mediaUrl != null) {
            Media media = new Media(mediaUrl.toExternalForm());
            MediaPlayer mediaPlayer = new MediaPlayer(media);
            mediaView.setMediaPlayer(mediaPlayer);

            mediaView.setPreserveRatio(true);
            mediaView.fitWidthProperty().bind(rootPane.widthProperty());
            mediaView.fitHeightProperty().bind(rootPane.heightProperty());

            mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            mediaPlayer.setAutoPlay(true);
            return mediaPlayer;
        } else {
            LOGGER.log(Level.WARNING, "Media not found: " + mediaPath);
        }
        return null;
    }

    public static void stoperVideo(MediaPlayer mediaPlayer) {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
        }
    }
}

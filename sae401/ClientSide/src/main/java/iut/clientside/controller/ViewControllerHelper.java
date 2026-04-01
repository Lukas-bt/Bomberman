package iut.clientside.controller;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.layout.Pane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.util.Duration;

import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ViewControllerHelper {

    private static final Logger LOGGER = Logger.getLogger(ViewControllerHelper.class.getName());
    private static final String FALLBACK_BG = "-fx-background-color: #111111;";

    public static MediaPlayer configurerFondVideo(Object controller, String mediaPath, MediaView mediaView, Pane rootPane) {
        return configurerFondVideo(controller, mediaPath, mediaView, rootPane, 1);
    }

    public static MediaPlayer configurerFondVideo(Object controller, String mediaPath, MediaView mediaView, Pane rootPane, int retriesLeft) {
        stoperVideo(mediaView.getMediaPlayer());
        URL mediaUrl = controller.getClass().getResource(mediaPath);
        if (mediaUrl == null) {
            appliquerFallback(rootPane, mediaView, "Media not found: " + mediaPath);
            return null;
        }

        try {
            Media media = new Media(mediaUrl.toExternalForm());
            MediaPlayer mediaPlayer = new MediaPlayer(media);
            mediaView.setMediaPlayer(mediaPlayer);
            mediaView.setOpacity(0);

            mediaView.setPreserveRatio(false);
            mediaView.fitWidthProperty().bind(rootPane.widthProperty());
            mediaView.fitHeightProperty().bind(rootPane.heightProperty());

            mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            mediaPlayer.setOnReady(() -> {
                mediaView.setOpacity(1);
                rootPane.setStyle(FALLBACK_BG);
                mediaPlayer.play();
            });

            mediaPlayer.setOnError(() -> {
                String detail = mediaPlayer.getError() == null ? "unknown media error" : mediaPlayer.getError().getMessage();
                LOGGER.log(Level.WARNING, "Video load failed: " + detail);
                mediaView.setOpacity(0);
                if (retriesLeft > 0) {
                    PauseTransition retry = new PauseTransition(Duration.millis(350));
                    retry.setOnFinished(e -> Platform.runLater(() -> configurerFondVideo(controller, mediaPath, mediaView, rootPane, retriesLeft - 1)));
                    retry.play();
                } else {
                    appliquerFallback(rootPane, mediaView, "Video fallback activated after retry.");
                }
            });
            return mediaPlayer;
        } catch (Exception ex) {
            appliquerFallback(rootPane, mediaView, "Video init error: " + ex.getMessage());
            return null;
        }
    }

    private static void appliquerFallback(Pane rootPane, MediaView mediaView, String logMessage) {
        LOGGER.log(Level.WARNING, logMessage);
        mediaView.setOpacity(0);
        rootPane.setStyle(FALLBACK_BG);
    }

    public static void stoperVideo(MediaPlayer mediaPlayer) {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
        }
    }
}

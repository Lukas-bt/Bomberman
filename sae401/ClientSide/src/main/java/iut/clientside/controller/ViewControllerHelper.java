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

/**
 * Fournit des méthodes utilitaires pour la configuration des vues.
 * Notamment utilisé pour gérer le lecteur vidéo d'arrière-plan dans diverses vues de l'application.
 */
public class ViewControllerHelper {

    private static final Logger LOGGER = Logger.getLogger(ViewControllerHelper.class.getName());
    private static final String FALLBACK_BG = "-fx-background-color: #111111;";

    /**
     * Configure et lit une vidéo de fond pour une vue donnée.
     * @param controller Le contrôleur appelant.
     * @param mediaPath Le chemin (dans les ressources) vers le fichier vidéo.
     * @param mediaView Le composant MediaView affichant la vidéo.
     * @param rootPane Le conteneur parent utilisé pour appliquer un fond de remplacement si besoin.
     * @return Le MediaPlayer créé ou null s'il échoue.
     */
    public static MediaPlayer configurerFondVideo(Object controller, String mediaPath, MediaView mediaView, Pane rootPane) {
        return configurerFondVideo(controller, mediaPath, mediaView, rootPane, 1);
    }

    /**
     * Configure et lit une vidéo de fond avec la possibilité de retenter en cas d'échec.
     * @param controller Le contrôleur appelant.
     * @param mediaPath Le chemin vers le fichier vidéo.
     * @param mediaView Le composant MediaView affichant la vidéo.
     * @param rootPane Le conteneur parent.
     * @param retriesLeft Le nombre de tentatives restantes en cas d'erreur de lecteur.
     * @return Le MediaPlayer créé ou null s'il échoue.
     */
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

    /**
     * Applique un style par défaut au conteneur si la vidéo ne peut pas être chargée.
     * @param rootPane Le conteneur parent de la vidéo.
     * @param mediaView La vue vidéo à masquer.
     * @param logMessage Le message d'erreur à journaliser.
     */
    private static void appliquerFallback(Pane rootPane, MediaView mediaView, String logMessage) {
        LOGGER.log(Level.WARNING, logMessage);
        mediaView.setOpacity(0);
        rootPane.setStyle(FALLBACK_BG);
    }

    /**
     * Arrête et libère les ressources d'un lecteur vidéo donné.
     * @param mediaPlayer Le lecteur vidéo à stopper.
     */
    public static void stoperVideo(MediaPlayer mediaPlayer) {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
        }
    }
}

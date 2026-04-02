package iut.clientside.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.util.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Gère l'animation côté client des entités (joueurs, bots, effets) en utilisant une séquence d'images.
 * Permet de charger des sprites et de les animer dans une {@link ImageView} via une {@link Timeline}.
 */
public class AnimationClient {
    
    /** Liste des images (frames) constituant l'animation. */
    private final List<Image> frames = new ArrayList<>();
    
    /** Vue dans laquelle l'animation s'affichera. */
    private final ImageView view;
    
    /** La timeline gérant la boucle d'animation. */
    private Timeline timeline;
    
    /** L'index de l'image (frame) actuellement affichée. */
    private int currentFrame = 0;

    /**
     * Constructeur de l'animation. Charge les images depuis les ressources et prépare la ligne de temps.
     * @param view L'{@link ImageView} qui affichera l'animation.
     * @param folderPath Le chemin vers le dossier contenant les sprites.
     * @param filePrefix Le préfixe du nom des fichiers images.
     * @param nbFrames Le nombre total d'images (frames) à charger pour l'animation.
     */
    public AnimationClient(ImageView view, String folderPath, String filePrefix, int nbFrames) {
        this.view = view;
        for (int i = 0; i < nbFrames; i++) {
            String fullPath = folderPath + filePrefix + i + ".png";
            var resource = getClass().getResourceAsStream(fullPath);
            if (resource != null) {
                frames.add(new Image(resource));
            } else {
                System.err.println("Sprite manquant : " + fullPath);
            }
        }
        preparerTimeline();
    }

    /**
     * Initialise et prépare la {@link Timeline} pour gérer le défilement fluide des images
     * de l'animation avec un intervalle de temps défini (150ms).
     */
    private void preparerTimeline() {
        timeline = new Timeline(new KeyFrame(Duration.millis(150), e -> {
            if (!frames.isEmpty()) {
                view.setImage(frames.get(currentFrame));
                currentFrame = (currentFrame + 1) % frames.size();
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
    }

    /**
     * Démarre (ou reprend) la lecture de l'animation.
     */
    public void play() { timeline.play(); }
    
    /**
     * Met en pause (ou arrête) la lecture de l'animation.
     */
    public void stop() { timeline.stop(); }
}
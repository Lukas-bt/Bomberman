package iut.clientside.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.util.Duration;
import java.util.HashMap;
import java.util.Map;

public class AnimationJoueur {
    private final ImageView view;
    private final String baseFolder;
    private final Map<String, Image[]> animations = new HashMap<>();
    private Timeline timeline;
    private int currentFrame = 0;
    private String currentState = "S";

    public AnimationJoueur(ImageView view, int idPersonnage) {
        this.view = view;
        this.baseFolder = "/iut/clientside/output/characters/" + idPersonnage + "/";
        chargerToutesLesAnimations();
        demarrer();
    }

    private void chargerToutesLesAnimations() {
        String[] etats = {"S", "N", "E", "W", "D", "V", "R"};
        for (String etat : etats) {
            Image[] frames = new Image[3];
            for (int i = 0; i < 3; i++) {
                String path = baseFolder + etat + "_" + i + ".png";
                var resource = getClass().getResourceAsStream(path);
                if (resource != null) {
                    frames[i] = new Image(resource);
                }
            }
            animations.put(etat, frames);
        }
    }

    public void changerEtat(String nouvelEtat) {
        if (animations.containsKey(nouvelEtat) && !nouvelEtat.equals(currentState)) {
            this.currentState = nouvelEtat;
            this.currentFrame = 0;
        }
    }

    private void demarrer() {
        timeline = new Timeline(new KeyFrame(Duration.millis(150), e -> {
            Image[] currentAnim = animations.get(currentState);
            if (currentAnim != null && currentAnim[currentFrame] != null) {
                view.setImage(currentAnim[currentFrame]);
                currentFrame = (currentFrame + 1) % 3;
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }
}
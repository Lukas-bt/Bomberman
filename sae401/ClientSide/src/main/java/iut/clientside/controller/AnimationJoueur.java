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
    private boolean stateLocked = false;

    public AnimationJoueur(ImageView view, int idPersonnage) {
        this.view = view;
        this.baseFolder = "/iut/clientside/output/characters/" + idPersonnage + "/";
        chargerToutesLesAnimations();
        demarrer();
    }

    private void chargerToutesLesAnimations() {
        String[] etats = {"S", "N", "E", "W", "D", "V", "R"};
        for (String etat : etats) {
            java.util.List<Image> frameList = new java.util.ArrayList<>();
            for (int i = 0; i < 64; i++) {
                String path = baseFolder + etat + "_" + i + ".png";
                var resource = getClass().getResourceAsStream(path);
                if (resource == null) {
                    break;
                }
                frameList.add(new Image(resource));
            }
            if (!frameList.isEmpty()) {
                animations.put(etat, frameList.toArray(new Image[0]));
            }
        }
    }

    public void changerEtat(String nouvelEtat) {
        if (stateLocked) {
            return;
        }
        if (animations.containsKey(nouvelEtat) && !nouvelEtat.equals(currentState)) {
            this.currentState = nouvelEtat;
            this.currentFrame = 0;
        }
    }

    public void jouerAnimationMort(Runnable onFinished) {
        stateLocked = true;
        currentState = "D";
        currentFrame = 0;

        stopTimeline();

        Image[] deathAnim = animations.get("D");
        if (deathAnim == null || deathAnim.length == 0) {
            if (onFinished != null) {
                onFinished.run();
            }
            return;
        }

        Timeline deathTimeline = new Timeline();
        for (int i = deathAnim.length - 1; i >= 0; i--) {
            final int frameIndex = i;
            final int keyFrameIndex = deathAnim.length - 1 - i;
            deathTimeline.getKeyFrames().add(new KeyFrame(Duration.millis(130.0 * (keyFrameIndex + 1)), e -> {
                if (deathAnim[frameIndex] != null) {
                    view.setImage(deathAnim[frameIndex]);
                }
            }));
        }

        deathTimeline.setOnFinished(e -> {
            if (onFinished != null) {
                onFinished.run();
            }
        });
        timeline = deathTimeline;
        timeline.play();
    }

    private void demarrer() {
        stopTimeline();
        timeline = new Timeline(new KeyFrame(Duration.millis(150), e -> {
            Image[] currentAnim = animations.get(currentState);
            if (currentAnim != null && currentAnim.length > 0 && currentAnim[currentFrame] != null) {
                view.setImage(currentAnim[currentFrame]);
                currentFrame = (currentFrame + 1) % currentAnim.length;
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    private void stopTimeline() {
        if (timeline != null) {
            timeline.stop();
        }
    }
}
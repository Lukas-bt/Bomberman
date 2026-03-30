package iut.clientside.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.util.Duration;
import java.util.ArrayList;
import java.util.List;

public class AnimationClient {
    private final List<Image> frames = new ArrayList<>();
    private final ImageView view;
    private Timeline timeline;
    private int currentFrame = 0;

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

    private void preparerTimeline() {
        timeline = new Timeline(new KeyFrame(Duration.millis(150), e -> {
            if (!frames.isEmpty()) {
                view.setImage(frames.get(currentFrame));
                currentFrame = (currentFrame + 1) % frames.size();
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
    }

    public void play() { timeline.play(); }
    public void stop() { timeline.stop(); }
}
package iut.clientside.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.util.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Gère l'animation visuelle d'un joueur dans le jeu (déplacements, victoire, mort)
 * en combinant le chargement de sprites et leur enchaînement dynamique via une {@link Timeline}.
 */
public class AnimationJoueur {
    
    /** Vue graphique du joueur. */
    private final ImageView view;
    
    /** Dossier de base où sont stockés les sprites du personnage. */
    private final String baseFolder;
    
    /** Dictionnaire associant un état (ex: "S", "N", "D") à un tableau d'images (frames) pour son animation. */
    private final Map<String, Image[]> animations = new HashMap<>();
    
    /** La timeline gérant la boucle d'animation. */
    private Timeline timeline;
    
    /** L'index de la frame en cours de lecture. */
    private int currentFrame = 0;
    
    /** L'état d'animation actuel du joueur (par défaut "S" pour Sud). */
    private String currentState = "S";
    
    /** Indique si l'état du joueur est verrouillé (ex: pendant l'animation de mort). */
    private boolean stateLocked = false;

    /**
     * Initialise et charge les animations pour un joueur spécifique.
     * @param view L'{@link ImageView} qui affichera le personnage.
     * @param idPersonnage L'identifiant (index) du personnage pour charger le bon dossier de sprites.
     */
    public AnimationJoueur(ImageView view, int idPersonnage) {
        this.view = view;
        this.baseFolder = "/iut/clientside/output/characters/" + idPersonnage + "/";
        chargerToutesLesAnimations();
        demarrer();
    }

    /**
     * Pré-charge depuis les ressources toutes les séquences d'animations d'états
     * directionnels ("S", "N", "E", "W", "D", "V", "R").
     * Limité à un maximum de 64 images par état.
     */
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

    /**
     * Change l'état actuel de l'animation du joueur, si ce dernier n'est pas verrouillé.
     * @param nouvelEtat Le nouvel état défini (par ex: "N" pour Nord).
     */
    public void changerEtat(String nouvelEtat) {
        if (stateLocked) {
            return;
        }
        if (animations.containsKey(nouvelEtat) && !nouvelEtat.equals(currentState)) {
            this.currentState = nouvelEtat;
            this.currentFrame = 0;
        }
    }

    /**
     * Joue l'animation spécifique de mort ("D") en modifiant la `Timeline`.
     * Pendant cette animation, l'état devient verrouillé.
     * @param onFinished L'action optionnelle exécutée à la toute fin de l'animation de mort.
     */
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

    /**
     * Tente de stopper la Timeline courante puis initialise une boucle illimitée de mise à jour des frames.
     * Cette méthode anime les mouvements normaux. La frame avance de 1 toutes les 150 ms.
     */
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

    /**
     * Stoppe purement la Timeline en cours pour suspendre le défilement de l'animation.
     */
    private void stopTimeline() {
        if (timeline != null) {
            timeline.stop();
        }
    }
}
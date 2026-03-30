package iut.clientside.controller;

import iut.Direction;
import iut.clientside.ClientManager;
import iut.clientside.model.PlayerConfig;
import iut.messages.*;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.util.Duration;

import java.net.URL;

public class JeuController implements iut.clientside.Client.MessageHandler {

    @FXML private GridPane plateauGrid;
    @FXML private Label labelScore;
    @FXML private Label labelTemps;
    @FXML private Label labelPseudo;

    private final int NB_COLONNES = 15;
    private final int NB_LIGNES = 13;
    private final int TAILLE_TUILE = 48;

    private Image imgSolHerbe;
    private Image imgMurIndestructible;

    private ImageView joueurView;
    private AnimationJoueur animationPerso;
    private int tempsRestant = 180;
    private int playerX = 0;
    private int playerY = 0;

    @FXML
    public void initialize() {
        labelPseudo.setText(PlayerConfig.getInstance().getPseudo());

        // Set this as message handler
        ClientManager.setHandler(this);

        chargerSprites();
        genererPlateauTest();
        creerJoueur();
        demarrerChrono();
    }

    @Override
    public void handleMessage(Message message) {
        Platform.runLater(() -> {
            switch (message.getType()) {
                case BOMB_EXPLODED:
                    // Handle bomb explosion
                    break;
                // Add other cases
            }
        });
    }

    private void updatePlayerPosition(int x, int y) {
        GridPane.setColumnIndex(joueurView, x);
        GridPane.setRowIndex(joueurView, y);
        playerX = x;
        playerY = y;
    }

    private void chargerSprites() {
        try {
            URL solUrl = getClass().getResource("/iut/clientside/output/ground/ground_01.png");
            URL murUrl = getClass().getResource("/iut/clientside/output/walls/block_01.png");

            if (solUrl != null) imgSolHerbe = new Image(solUrl.toExternalForm());
            if (murUrl != null) imgMurIndestructible = new Image(murUrl.toExternalForm());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void genererPlateauTest() {
        for (int y = 0; y < NB_LIGNES; y++) {
            for (int x = 0; x < NB_COLONNES; x++) {
                ImageView viewTuile = new ImageView();

                if (x % 2 != 0 && y % 2 != 0) {
                    viewTuile.setImage(imgMurIndestructible);
                } else {
                    viewTuile.setImage(imgSolHerbe);
                }

                viewTuile.setFitWidth(TAILLE_TUILE);
                viewTuile.setFitHeight(TAILLE_TUILE);
                plateauGrid.add(viewTuile, x, y);
            }
        }
    }

    private void creerJoueur() {
        joueurView = new ImageView();
        joueurView.setFitWidth(TAILLE_TUILE);
        joueurView.setFitHeight(TAILLE_TUILE);

        String selected = PlayerConfig.getInstance().getSelectedSprite();
        int idPerso;
        try {
            idPerso = Integer.parseInt(selected);
        } catch (NumberFormatException e) {
            idPerso = 0;
        }

        animationPerso = new AnimationJoueur(joueurView, idPerso);
        plateauGrid.add(joueurView, playerX, playerY);
    }

    private void demarrerChrono() {
        Timeline chrono = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (tempsRestant > 0) {
                tempsRestant--;
                int mins = tempsRestant / 60;
                int secs = tempsRestant % 60;
                labelTemps.setText(String.format("Temps: %d:%02d", mins, secs));
            }
        }));
        chrono.setCycleCount(Timeline.INDEFINITE);
        chrono.play();
    }

    private void poserBombeGraphique() {
        ImageView bombeView = new ImageView();
        bombeView.setFitWidth(TAILLE_TUILE);
        bombeView.setFitHeight(TAILLE_TUILE);

        plateauGrid.add(bombeView, playerX, playerY);
        bombeView.toFront();

        String folder = "/iut/clientside/output/bomb/";
        AnimationClient anim = new AnimationClient(bombeView, folder, "B2_", 11);
        anim.play();

        // Send bomb placed message
        String playerId = PlayerConfig.getInstance().getPseudo();
        BombPlacedMessage bombMsg = new BombPlacedMessage(playerId, playerX, playerY);
        ClientManager.sendMessage(bombMsg);

        System.out.println("BOMBE POSÉE VISUELLEMENT : " + folder + "B2_0.png");
    }

    public void initKeyboard(Scene scene) {
        scene.setOnKeyPressed(event -> {
            int newX = playerX;
            int newY = playerY;
            String direction = "";
            switch (event.getCode()) {
                case Z, UP:
                    newY = Math.max(0, playerY - 1);
                    direction = "N";
                    break;
                case S, DOWN:
                    newY = Math.min(NB_LIGNES - 1, playerY + 1);
                    direction = "S";
                    break;
                case Q, LEFT:
                    newX = Math.max(0, playerX - 1);
                    direction = "W";
                    break;
                case D, RIGHT:
                    newX = Math.min(NB_COLONNES - 1, playerX + 1);
                    direction = "E";
                    break;
                case SPACE:
                    poserBombeGraphique();
                    return;
                default:
                    return;
            }
            // Update position locally
            updatePlayerPosition(newX, newY);
            animationPerso.changerEtat(direction);

            // Send move message
            Direction dir;
            if ("N".equals(direction)) {
                dir = Direction.UP;
            } else if ("S".equals(direction)) {
                dir = Direction.DOWN;
            } else if ("W".equals(direction)) {
                dir = Direction.LEFT;
            } else if ("E".equals(direction)) {
                dir = Direction.RIGHT;
            } else {
                dir = Direction.UP;
            }
            String playerId = PlayerConfig.getInstance().getPseudo();
            MoveMessage moveMsg = new MoveMessage(playerId, dir);
            ClientManager.sendMessage(moveMsg);
        });
    }
}
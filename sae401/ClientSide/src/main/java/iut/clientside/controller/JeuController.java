package iut.clientside.controller;

import iut.Direction;
import iut.clientside.Client;
import iut.clientside.ClientManager;
import iut.clientside.model.PlayerConfig;
import iut.clientside.network.NetworkManager;
import iut.clientside.network.NetworkObserver;
import iut.messages.*;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.util.Duration;

import java.net.URL;

public class JeuController implements NetworkObserver {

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
        NetworkManager.getInstance().addObserver(this);

        chargerSprites();
        genererPlateauTest();
        creerJoueur();
        demarrerChrono();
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

        int x = GridPane.getColumnIndex(joueurView);
        int y = GridPane.getRowIndex(joueurView);

        plateauGrid.add(bombeView, playerX, playerY);
        bombeView.toFront();

        String folder = "/iut/clientside/output/bomb/";
        AnimationClient anim = new AnimationClient(bombeView, folder, "B2_", 11);
        anim.play();

        // Send bomb placed message
        String playerId = PlayerConfig.getInstance().getPseudo();
        BombPlacedMessage bombMsg = new BombPlacedMessage(playerId, playerX, playerY);
        NetworkManager.getInstance().send(bombMsg);

        System.out.println("BOMBE POSÉE VISUELLEMENT : " + folder + "B2_0.png");
    }

    public void initKeyboard(Scene scene) {
        scene.setOnKeyPressed(event -> {
            int newX = playerX;
            int newY = playerY;
            String direction = "";
            switch (event.getCode()) {
                case Z, UP    -> animationPerso.changerEtat("N");
                case S, DOWN  -> animationPerso.changerEtat("S");
                case Q, LEFT  -> animationPerso.changerEtat("W");
                case D, RIGHT -> animationPerso.changerEtat("E");
                case SPACE    -> poserBombeGraphique();
                default -> {}
            }
        });
    }

    @Override
    public void onMessageReceived(Message message) {
        Platform.runLater(() -> {
            switch (message.getType()) {
                case BOMB_EXPLODED -> {
                    if (message instanceof BombExplodedMessage bombMsg) {
                        applyBombExplosionState(bombMsg);
                    }
                }
                default -> {
                }
            }
        });
    }

    private void applyBombExplosionState(BombExplodedMessage bombMsg) {
        for (GridPosition destroyedWall : bombMsg.getDestroyedWalls()) {
            setGroundTile(destroyedWall.getX(), destroyedWall.getY());
        }

        highlightFireCells(bombMsg);

        System.out.println(
                "Explosion sync @(" + bombMsg.getX() + ", " + bombMsg.getY() + ")"
                        + " | feu=" + bombMsg.getFireCells().size()
                        + " | murs=" + bombMsg.getDestroyedWalls().size()
                        + " | touchés=" + bombMsg.getAffectedPlayerIds()
                        + " | morts=" + bombMsg.getDeadPlayerIds()
        );
    }

    private void highlightFireCells(BombExplodedMessage bombMsg) {
        for (GridPosition fireCell : bombMsg.getFireCells()) {
            Node tile = getNodeAt(fireCell.getX(), fireCell.getY());
            if (tile != null) {
                tile.setStyle("-fx-effect: dropshadow(gaussian, rgba(255,120,0,0.9), 25, 0.6, 0, 0);");
            }
        }

        Timeline clearEffectTimeline = new Timeline(new KeyFrame(Duration.millis(450), event -> {
            for (GridPosition fireCell : bombMsg.getFireCells()) {
                Node tile = getNodeAt(fireCell.getX(), fireCell.getY());
                if (tile != null) {
                    tile.setStyle("");
                }
            }
        }));
        clearEffectTimeline.setCycleCount(1);
        clearEffectTimeline.play();
    }

    private void setGroundTile(int x, int y) {
        Node node = getNodeAt(x, y);
        if (node instanceof ImageView imageView) {
            imageView.setImage(imgSolHerbe);
        }
    }

    private Node getNodeAt(int column, int row) {
        for (Node node : plateauGrid.getChildren()) {
            Integer nodeCol = GridPane.getColumnIndex(node);
            Integer nodeRow = GridPane.getRowIndex(node);
            int currentCol = nodeCol == null ? 0 : nodeCol;
            int currentRow = nodeRow == null ? 0 : nodeRow;

            if (currentCol == column && currentRow == row) {
                return node;
            }
        }
        return null;
    }
}
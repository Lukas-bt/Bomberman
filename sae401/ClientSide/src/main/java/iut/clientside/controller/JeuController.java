package iut.clientside.controller;

import iut.*;
import iut.clientside.ClientManager;
import iut.clientside.model.PlayerConfig;
import iut.clientside.model.SoloGameConfig;
import iut.messages.*;
import javafx.application.Platform;
import javafx.animation.AnimationTimer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;

import iut.Content;
import iut.Map;
import iut.PerfectMapFactory;
import iut.PerfectMapWithBreakeableWallFactory;
import iut.Cell;

public class JeuController {

    @FXML private GridPane plateauGrid;
    @FXML private Label labelScore;
    @FXML private Label labelTemps;
    @FXML private Label labelPseudo;

    private final int NB_COLONNES = 15;
    private final int NB_LIGNES = 13;
    private final int TAILLE_TUILE = 48;

    private Image imgSolHerbe;
    private Image imgMurIndestructible;
    private Image imgMurCassable;
    private Map gameMap;

    private ImageView joueurView;
    private AnimationJoueur animationPerso;
    private int tempsRestant = 180;
    private double playerX = 0;
    private double playerY = 0;
    private double velocityX = 0;
    private double velocityY = 0;
    private String currentDirection = "";
    private int sendCounter = 0;

    private AnimationTimer movementTimer;
    private Timeline chrono;

    private int spawnCellX = 1;
    private int spawnCellY = 1;

    @FXML
    public void initialize() {
        SoloGameConfig soloConfig = SoloGameConfig.getInstance();
        labelPseudo.setText(PlayerConfig.getInstance().getPseudo());
        tempsRestant = soloConfig.getDurationMinutes() * 60;

        chargerSprites();
        genererPlateauProcedural();
        creerJoueur();
        startMovementTimer();
        demarrerChrono();
    }

    private void chargerSprites() {
        try {
            URL solUrl = getClass().getResource("/iut/clientside/output/ground/ground_01.png");
            URL murUrl = getClass().getResource("/iut/clientside/output/walls/block_01.png");
            URL murCassableUrl = getClass().getResource("/iut/clientside/output/walls/block_02.png");

            if (solUrl != null) imgSolHerbe = new Image(solUrl.toExternalForm());
            if (murUrl != null) imgMurIndestructible = new Image(murUrl.toExternalForm());
            if (murCassableUrl != null) imgMurCassable = new Image(murCassableUrl.toExternalForm());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void genererPlateauProcedural() {
        PerfectMapWithBreakeableWallFactory factory = new PerfectMapWithBreakeableWallFactory();
        gameMap = factory.createMap(NB_LIGNES / 2, NB_COLONNES / 2);
        gameMap.generateLabyrinthByAldousBroder();
        SoloGameConfig soloConfig = SoloGameConfig.getInstance();

        if (soloConfig.getMapType() == SoloGameConfig.MapTypeOption.WITH_BREAKABLE_WALLS) {
            PerfectMapWithBreakeableWallFactory factory = new PerfectMapWithBreakeableWallFactory();
            gameMap = factory.createAndGenerateMapByRandomPathMerging(NB_LIGNES / 2, NB_COLONNES / 2);
        } else {
            PerfectMapFactory factory = new PerfectMapFactory();
            gameMap = factory.createAndGenerateMapByRandomPathMerging(NB_LIGNES / 2, NB_COLONNES / 2);
        }

        // Convertir la map en visuels
        var mapData = gameMap.getMap();
        for (int y = 0; y < mapData.size() && y < NB_LIGNES; y++) {
            var row = mapData.get(y);
            for (int x = 0; x < row.size() && x < NB_COLONNES; x++) {
                Cell cell = row.get(x);
                ImageView viewTuile = new ImageView();

                // Choisir l'image selon le contenu
                switch (cell.getContent()) {
                    case WALL -> viewTuile.setImage(imgMurIndestructible);
                    case EMPTY -> viewTuile.setImage(imgSolHerbe);
                    case BREAKABLE_WALL -> viewTuile.setImage(imgMurCassable);
                    default -> viewTuile.setImage(imgSolHerbe);
                }

                viewTuile.setFitWidth(TAILLE_TUILE);
                viewTuile.setFitHeight(TAILLE_TUILE);
                plateauGrid.add(viewTuile, x, y);
            }
        }
    }

    private void findValidSpawnPosition() {
        if (gameMap != null) {
            var mapData = gameMap.getMap();
            boolean found = false;
            for (int y = 1; y < mapData.size() - 1 && y < NB_LIGNES; y++) {
                var row = mapData.get(y);
                for (int x = 1; x < row.size() - 1 && x < NB_COLONNES; x++) {
                    Cell cell = row.get(x);
                    if (cell.getContent() == Content.EMPTY) {
                        spawnCellX = x;
                        spawnCellY = y;
                        playerX = x * TAILLE_TUILE;
                        playerY = y * TAILLE_TUILE;
                        found = true;
                        break;
                    }
                }
                if (found) break;
            }
            if (!found) {
                for (int y = 1; y < mapData.size() - 1 && y < NB_LIGNES; y++) {
                    var row = mapData.get(y);
                    for (int x = 1; x < row.size() - 1 && x < NB_COLONNES; x++) {
                        Cell cell = row.get(x);
                        if (cell.getContent() == Content.EMPTY) {
                            spawnCellX = x;
                            spawnCellY = y;
                            playerX = x * TAILLE_TUILE;
                            playerY = y * TAILLE_TUILE;
                            found = true;
                            break;
                        }
                    }
                    if (found) break;
                }
            }
            if (!found) {
                spawnCellX = NB_COLONNES / 2;
                spawnCellY = NB_LIGNES / 2;
                playerX = spawnCellX * TAILLE_TUILE;
                playerY = spawnCellY * TAILLE_TUILE;
            }
            return;
        }
        spawnCellX = NB_COLONNES / 2;
        spawnCellY = NB_LIGNES / 2;
        playerX = spawnCellX * TAILLE_TUILE;
        playerY = spawnCellY * TAILLE_TUILE;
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
        findValidSpawnPosition();
        plateauGrid.add(joueurView, 0, 0);
        joueurView.setTranslateX(playerX);
        joueurView.setTranslateY(playerY);
        joueurView.toFront();
    }

    private void demarrerChrono() {
        chrono = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (tempsRestant > 0) {
                tempsRestant--;
                int mins = tempsRestant / 60;
                int secs = tempsRestant % 60;
                labelTemps.setText(String.format("Temps: %d:%02d", mins, secs));
            } else {
                finDePartie();
            }
        }));
        chrono.setCycleCount(Timeline.INDEFINITE);
        chrono.play();
    }

    private void finDePartie() {
        if (movementTimer != null) movementTimer.stop();
        if (chrono != null) chrono.stop();

        try {
            Stage stage = (Stage) plateauGrid.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/iut/clientside/endGameView.fxml"));
            Scene scene = new Scene(loader.load());
            stage.setScene(scene);

            Platform.runLater(() -> stage.setFullScreen(PlayerConfig.getInstance().isFullscreen()));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void poserBombeGraphique() {
        if (tempsRestant <= 0) return;

        int bombX = (int)((playerX + TAILLE_TUILE / 2) / TAILLE_TUILE);
        int bombY = (int)((playerY + TAILLE_TUILE / 2) / TAILLE_TUILE);

        ImageView bombeView = new ImageView();
        bombeView.setFitWidth(TAILLE_TUILE);
        bombeView.setFitHeight(TAILLE_TUILE);

        plateauGrid.add(bombeView, bombX, bombY);
        bombeView.toFront();

        String folder = "/iut/clientside/output/bomb/";
        AnimationClient anim = new AnimationClient(bombeView, folder, "B2_", 11);
        anim.play();

        // Send bomb placed message
        String playerId = PlayerConfig.getInstance().getPseudo();
        BombPlacedMessage bombMsg = new BombPlacedMessage(playerId, bombX, bombY);
        ClientManager.sendMessage(bombMsg);
    }

    public void initKeyboard(Scene scene) {
        scene.setOnKeyPressed(event -> {
            if (tempsRestant <= 0) return;

            switch (event.getCode()) {
                case Z, UP -> {
                    velocityY = -2;
                    currentDirection = "N";
                    animationPerso.changerEtat("N");
                }
                case S, DOWN -> {
                    velocityY = 2;
                    currentDirection = "S";
                    animationPerso.changerEtat("S");
                }
                case Q, LEFT -> {
                    velocityX = -2;
                    currentDirection = "W";
                    animationPerso.changerEtat("W");
                }
                case D, RIGHT -> {
                    velocityX = 2;
                    currentDirection = "E";
                    animationPerso.changerEtat("E");
                }
                case SPACE -> poserBombeGraphique();
                default -> {}
            }
        });
        scene.setOnKeyReleased(event -> {
            switch (event.getCode()) {
                case Z, UP, S, DOWN -> velocityY = 0;
                case Q, LEFT, D, RIGHT -> velocityX = 0;
            }
        });
    }

    private void startMovementTimer() {
        movementTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                updateMovement();
            }
        };
        movementTimer.start();
    }

    private void updateMovement() {
        if (velocityX == 0 && velocityY == 0) return;

        double newX = playerX + velocityX;
        double newY = playerY + velocityY;

        if (newX < 0 || newX >= NB_COLONNES * TAILLE_TUILE || newY < 0 || newY >= NB_LIGNES * TAILLE_TUILE) {
            return;
        }

        double marginX = 10;
        double marginYTop = 15;
        double marginYBot = 5;

        int leftCell = (int) ((newX + marginX) / TAILLE_TUILE);
        int rightCell = (int) ((newX + TAILLE_TUILE - marginX - 1) / TAILLE_TUILE);
        int topCell = (int) ((newY + marginYTop) / TAILLE_TUILE);
        int bottomCell = (int) ((newY + TAILLE_TUILE - marginYBot - 1) / TAILLE_TUILE);

        if (isSolid(leftCell, topCell) || isSolid(rightCell, topCell) ||
                isSolid(leftCell, bottomCell) || isSolid(rightCell, bottomCell)) {
            return;
        }

        playerX = newX;
        playerY = newY;

        joueurView.setTranslateX(playerX);
        joueurView.setTranslateY(playerY);

        sendCounter++;
        if (sendCounter % 10 == 0) {
            Direction dir = switch (currentDirection) {
                case "N" -> Direction.NORTH;
                case "S" -> Direction.SOUTH;
                case "W" -> Direction.WEST;
                case "E" -> Direction.EAST;
                default -> Direction.NORTH;
            };
            String playerId = PlayerConfig.getInstance().getPseudo();
            int cellX = (int)((playerX + TAILLE_TUILE / 2) / TAILLE_TUILE);
            int cellY = (int)((playerY + TAILLE_TUILE / 2) / TAILLE_TUILE);
            MoveMessage moveMsg = new MoveMessage(playerId, cellX, cellY, dir);
            ClientManager.sendMessage(moveMsg);
        }
    }

    private boolean isSolid(int x, int y) {
        if (gameMap != null && y >= 0 && y < gameMap.getMap().size() && x >= 0 && x < gameMap.getMap().get(y).size()) {
            Content content = gameMap.getMap().get(y).get(x).getContent();
            return content == Content.WALL || content == Content.BREAKABLE_WALL;
        }
        return true;
    }
}

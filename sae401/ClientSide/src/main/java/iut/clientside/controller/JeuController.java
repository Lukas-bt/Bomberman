package iut.clientside.controller;

import iut.*;
import iut.clientside.model.PlayerConfig;
import iut.clientside.model.SoloGameConfig;
import iut.clientside.model.OnlineGameConfig;
import iut.messages.*;
import javafx.application.Platform;
import javafx.animation.AnimationTimer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.geometry.Pos;
import javafx.scene.layout.Region;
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
    private Label joueurNameLabel;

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
        plateauGrid.getChildren().clear();

        double mapWidth = NB_COLONNES * TAILLE_TUILE;
        double mapHeight = NB_LIGNES * TAILLE_TUILE;

        plateauGrid.setMinSize(mapWidth, mapHeight);
        plateauGrid.setPrefSize(mapWidth, mapHeight);
        plateauGrid.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        plateauGrid.setAlignment(Pos.TOP_LEFT);

        boolean online = this instanceof JeuOnlineController;

        boolean withBreakableWalls;
        Long forcedSeed = null;

        if (online) {
            OnlineGameConfig onlineConfig = OnlineGameConfig.getInstance();
            withBreakableWalls = onlineConfig.isWithBreakableWalls();
            forcedSeed = onlineConfig.getMapSeed();
        } else {
            SoloGameConfig soloConfig = SoloGameConfig.getInstance();
            withBreakableWalls = soloConfig.getMapType() == SoloGameConfig.MapTypeOption.WITH_BREAKABLE_WALLS;
        }

        if (withBreakableWalls) {
            PerfectMapWithBreakeableWallFactory factory = new PerfectMapWithBreakeableWallFactory();
            gameMap = factory.createMap(NB_LIGNES / 2, NB_COLONNES / 2);
        } else {
            PerfectMapFactory factory = new PerfectMapFactory();
            gameMap = factory.createMap(NB_LIGNES / 2, NB_COLONNES / 2);
        }

        if (forcedSeed != null) {
            gameMap.setSeed(forcedSeed);
        }

        gameMap.generateLabyrinthByRandomPathMerging();

        var mapData = gameMap.getMap();
        for (int y = 0; y < mapData.size() && y < NB_LIGNES; y++) {
            var row = mapData.get(y);
            for (int x = 0; x < row.size() && x < NB_COLONNES; x++) {
                Cell cell = row.get(x);
                ImageView viewTuile = new ImageView();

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
        if (this instanceof JeuOnlineController) {
            OnlineGameConfig onlineConfig = OnlineGameConfig.getInstance();

            if (onlineConfig.getSpawnCellX() > 0 && onlineConfig.getSpawnCellY() > 0) {
                spawnCellX = onlineConfig.getSpawnCellX();
                spawnCellY = onlineConfig.getSpawnCellY();
                playerX = spawnCellX * TAILLE_TUILE;
                playerY = spawnCellY * TAILLE_TUILE;
                return;
            }
        }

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

    protected Label createPlayerNameLabel(String pseudo) {
        Label label = new Label(pseudo);
        label.setMouseTransparent(true);
        label.setManaged(false);
        label.setStyle(
                "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-font-size: 14px;" +
                        "-fx-background-color: rgba(0,0,0,0.45);" +
                        "-fx-background-radius: 8;" +
                        "-fx-padding: 2 6 2 6;"
        );
        return label;
    }

    protected void placerSprite(ImageView view, double x, double y) {
        view.relocate(x, y);
        view.toFront();
    }

    protected void placerPseudo(Label label, double x, double y) {
        label.applyCss();
        label.autosize();
        double labelX = x + (TAILLE_TUILE - label.getWidth()) / 2.0;
        double labelY = y - 22;
        label.relocate(labelX, labelY);
        label.toFront();
    }

    private void creerJoueur() {
        joueurView = new ImageView();
        joueurView.setManaged(false);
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

        joueurNameLabel = createPlayerNameLabel(PlayerConfig.getInstance().getPseudo());

        plateauGrid.getChildren().add(joueurView);
        plateauGrid.getChildren().add(joueurNameLabel);

        placerSprite(joueurView, playerX, playerY);
        placerPseudo(joueurNameLabel, playerX, playerY);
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
        onBombPlaced(playerId, bombX, bombY);

        System.out.println("BOMBE POSÉE VISUELLEMENT : " + folder + "B2_0.png");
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

    protected void applyBombExplosionState(BombExplodedMessage bombMsg) {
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

        placerSprite(joueurView, playerX, playerY);

        if (joueurNameLabel != null) {
            placerPseudo(joueurNameLabel, playerX, playerY);
        }

        Direction dir = switch (currentDirection) {
            case "N" -> Direction.NORTH;
            case "S" -> Direction.SOUTH;
            case "W" -> Direction.WEST;
            case "E" -> Direction.EAST;
            default -> Direction.NORTH;
        };

        String playerId = PlayerConfig.getInstance().getPseudo();
        int pixelX = (int) Math.round(playerX);
        int pixelY = (int) Math.round(playerY);

        onPlayerMove(playerId, pixelX, pixelY, dir);
    }

    protected void onBombPlaced(String playerId, int bombX, int bombY) {
    }

    protected void onPlayerMove(String playerId, int pixelX, int pixelY, Direction direction) {
    }

    protected void envoyerPositionCourante() {
        Direction dir = switch (currentDirection) {
            case "N" -> Direction.NORTH;
            case "S" -> Direction.SOUTH;
            case "W" -> Direction.WEST;
            case "E" -> Direction.EAST;
            default -> Direction.SOUTH;
        };

        String playerId = PlayerConfig.getInstance().getPseudo();
        int pixelX = (int) Math.round(playerX);
        int pixelY = (int) Math.round(playerY);

        onPlayerMove(playerId, pixelX, pixelY, dir);
    }

    private boolean isSolid(int x, int y) {
        if (gameMap != null && y >= 0 && y < gameMap.getMap().size() && x >= 0 && x < gameMap.getMap().get(y).size()) {
            Content content = gameMap.getMap().get(y).get(x).getContent();
            return content == Content.WALL || content == Content.BREAKABLE_WALL;
        }
        return true;
    }

    protected GridPane getPlateauGrid() {
        return plateauGrid;
    }

    protected int getTileSize() {
        return TAILLE_TUILE;
    }
}

package iut.clientside.controller;

import iut.Cell;
import iut.Content;
import iut.Direction;
import iut.Map;
import iut.PerfectMapFactory;
import iut.PerfectMapWithBreakeableWallFactory;
import iut.clientside.model.PlayerConfig;
import iut.clientside.model.SoloGameConfig;
import iut.messages.BombExplodedMessage;
import iut.messages.GridPosition;
import javafx.application.Platform;
import javafx.animation.AnimationTimer;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.geometry.Point2D;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;


public abstract class JeuController {

    private enum EndGameCause {
        TIME_UP,
        PLAYER_DEAD
    }

    private static final class ActiveBomb {
        private final int x;
        private final int y;
        private final ImageView view;
        private final Timeline fuseTimeline;
        private boolean exploded;

        private ActiveBomb(int x, int y, ImageView view, Timeline fuseTimeline) {
            this.x = x;
            this.y = y;
            this.view = view;
            this.fuseTimeline = fuseTimeline;
            this.exploded = false;
        }
    }

    @FXML private GridPane plateauGrid;
    @FXML private Label labelScore;
    @FXML private Label labelTemps;
    @FXML private Label labelPseudo;
    @FXML private Label labelVies;

    private final int NB_COLONNES = 15;
    private final int NB_LIGNES = 13;
    private final int TAILLE_TUILE = 48;
    private static final double COLLISION_MARGIN_X = 10;
    private static final double COLLISION_MARGIN_Y_TOP = 15;
    private static final double COLLISION_MARGIN_Y_BOT = 5;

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
    private int playerLives = 3;
    private boolean deathSequenceRunning = false;
    private boolean endScreenDisplayed = false;
    private EndGameCause endGameCause = EndGameCause.TIME_UP;
    private final java.util.Map<String, ActiveBomb> activeBombs = new HashMap<>();
    private String passThroughBombKey;

    private AnimationTimer movementTimer;
    private Timeline chrono;

    private int spawnCellX = 1;
    private int spawnCellY = 1;

    @FXML
    public void initialize() {
        SoloGameConfig soloConfig = SoloGameConfig.getInstance();
        labelPseudo.setText(PlayerConfig.getInstance().getPseudo());
        tempsRestant = soloConfig.getDurationMinutes() * 60;
        playerLives = soloConfig.getPlayerLives();
        labelVies.setText("Vies: " + playerLives);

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
                finDePartie(EndGameCause.TIME_UP);
            }
        }));
        chrono.setCycleCount(Timeline.INDEFINITE);
        chrono.play();
    }

    private String buildEndMessage(EndGameCause cause) {
        return cause == EndGameCause.PLAYER_DEAD
                ? "Vous êtes mort !"
                : "Le temps de jeu est écoulé !";
    }

    void finDePartie(EndGameCause cause) {
        if (endScreenDisplayed) {
            return;
        }
        endScreenDisplayed = true;
        endGameCause = cause;

        if (movementTimer != null) movementTimer.stop();
        if (chrono != null) chrono.stop();

        try {
            Stage stage = (Stage) plateauGrid.getScene().getWindow();
            double targetWidth = Math.max(stage.getWidth(), 1280);
            double targetHeight = Math.max(stage.getHeight(), 720);
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/iut/clientside/endGameView.fxml"));
            Parent root = loader.load();
            EndGameController controller = loader.getController();
            if (controller != null) {
                controller.setEndGameMessage(buildEndMessage(endGameCause));
            }
            Scene scene = new Scene(root, targetWidth, targetHeight);
            stage.setScene(scene);

            Platform.runLater(() -> stage.setFullScreen(PlayerConfig.getInstance().isFullscreen()));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    void finDePartie() {
        finDePartie(endGameCause);
    }

    private String toBombKey(int x, int y) {
        return x + ":" + y;
    }

    private boolean hasActiveBombAt(int x, int y) {
        ActiveBomb bomb = activeBombs.get(toBombKey(x, y));
        return bomb != null && !bomb.exploded;
    }

    private void triggerBombExplosion(int x, int y) {
        String key = toBombKey(x, y);
        ActiveBomb bomb = activeBombs.get(key);
        if (bomb == null || bomb.exploded) {
            return;
        }

        bomb.exploded = true;
        activeBombs.remove(key);
        if (key.equals(passThroughBombKey)) {
            passThroughBombKey = null;
        }
        bomb.fuseTimeline.stop();
        exploserBombe(bomb);
    }

    private void poserBombeGraphique() {
        if (tempsRestant <= 0) return;

        int bombX = (int)((playerX + TAILLE_TUILE / 2) / TAILLE_TUILE);
        int bombY = (int)((playerY + TAILLE_TUILE / 2) / TAILLE_TUILE);

        if (hasActiveBombAt(bombX, bombY)) {
            return;
        }

        ImageView bombeView = new ImageView();
        bombeView.setFitWidth(TAILLE_TUILE);
        bombeView.setFitHeight(TAILLE_TUILE);

        plateauGrid.add(bombeView, bombX, bombY);
        bombeView.toFront();

        String folder = "/iut/clientside/output/bomb/";
        AnimationClient anim = new AnimationClient(bombeView, folder, "B2_", 11);
        anim.play();
        SoundEffectManager.playBombPlaced();

        Timeline explosionTimeline = new Timeline(new KeyFrame(Duration.seconds(2), e -> triggerBombExplosion(bombX, bombY)));
        ActiveBomb activeBomb = new ActiveBomb(bombX, bombY, bombeView, explosionTimeline);
        String bombKey = toBombKey(bombX, bombY);
        activeBombs.put(bombKey, activeBomb);
        // Le joueur peut sortir de la case de sa bombe juste après la pose.
        passThroughBombKey = bombKey;
        explosionTimeline.play();

        // Send bomb placed message
        String playerId = PlayerConfig.getInstance().getPseudo();
        onBombPlaced(playerId, bombX, bombY);

        System.out.println("BOMBE POSÉE VISUELLEMENT : " + folder + "B2_0.png");
    }

    private void exploserBombe(ActiveBomb bomb) {
        plateauGrid.getChildren().remove(bomb.view);
        SoundEffectManager.playBombExplosion();
        List<ImageView> explosionViews = new ArrayList<>();
        List<GridPosition> fireCells = new ArrayList<>();
        Set<String> chainedBombKeys = new LinkedHashSet<>();

        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                if (Math.abs(i) + Math.abs(j) <= 1) {
                    int x = bomb.x + i;
                    int y = bomb.y + j;

                    if (x >= 0 && x < NB_COLONNES && y >= 0 && y < NB_LIGNES) {
                        Content cellContent = gameMap.getMap().get(y).get(x).getContent();
                        if (cellContent == Content.WALL) {
                            continue;
                        }

                        fireCells.add(new GridPosition(x, y));
                        if (cellContent == Content.BREAKABLE_WALL) {
                            gameMap.getMap().get(y).get(x).setContent(Content.EMPTY);
                            Node node = getNodeAt(x, y);
                            if (node instanceof ImageView) {
                                ((ImageView) node).setImage(imgSolHerbe);
                            }
                        }

                        ImageView explosionView = new ImageView();
                        explosionView.setFitWidth(TAILLE_TUILE);
                        explosionView.setFitHeight(TAILLE_TUILE);
                        plateauGrid.add(explosionView, x, y);
                        explosionViews.add(explosionView);

                        AnimationClient anim = new AnimationClient(explosionView, "/iut/clientside/output/explosions/", "explosion_0_", 14);
                        anim.play();

                        if (!(x == bomb.x && y == bomb.y) && hasActiveBombAt(x, y)) {
                            chainedBombKeys.add(toBombKey(x, y));
                        }
                    }
                }
            }
        }

        checkPlayerCollision(fireCells);

        Timeline clearExplosionTimeline = new Timeline(new KeyFrame(Duration.seconds(0.5), e -> {
            for (ImageView explosionView : explosionViews) {
                plateauGrid.getChildren().remove(explosionView);
            }
        }));
        clearExplosionTimeline.play();

        for (String chainedBombKey : chainedBombKeys) {
            String[] parts = chainedBombKey.split(":", 2);
            int chainX = Integer.parseInt(parts[0]);
            int chainY = Integer.parseInt(parts[1]);
            triggerBombExplosion(chainX, chainY);
        }
    }

    protected void checkPlayerCollision(List<GridPosition> fireCells) {
        if (deathSequenceRunning) {
            return;
        }

        int playerCellX = (int) ((playerX + TAILLE_TUILE / 2) / TAILLE_TUILE);
        int playerCellY = (int) ((playerY + TAILLE_TUILE / 2) / TAILLE_TUILE);

        for (GridPosition fireCell : fireCells) {
            if (fireCell.getX() == playerCellX && fireCell.getY() == playerCellY) {
                playerLives--;
                labelVies.setText("Vies: " + playerLives);
                if (playerLives <= 0) {
                    lancerSequenceMort();
                }
                break;
            }
        }
    }

    private void lancerSequenceMort() {
        if (deathSequenceRunning || endScreenDisplayed) {
            return;
        }

        deathSequenceRunning = true;
        velocityX = 0;
        velocityY = 0;
        SoundEffectManager.playPlayerDeath();

        if (movementTimer != null) {
            movementTimer.stop();
        }
        if (chrono != null) {
            chrono.stop();
        }

        animationPerso.jouerAnimationMort(this::jouerTransitionMortVersFin);
    }

    private void jouerTransitionMortVersFin() {
        Scene scene = plateauGrid.getScene();
        if (scene == null) {
            finDePartie(EndGameCause.PLAYER_DEAD);
            return;
        }

        Parent root = scene.getRoot();
        if (!(root instanceof Pane paneRoot)) {
            finDePartie(EndGameCause.PLAYER_DEAD);
            return;
        }

        Point2D playerCenterInScene = joueurView.localToScene(joueurView.getFitWidth() / 2.0, joueurView.getFitHeight() / 2.0);
        Point2D playerCenterInRoot = paneRoot.sceneToLocal(playerCenterInScene);

        Pane overlayPane = new Pane();
        overlayPane.setManaged(false);
        overlayPane.setMouseTransparent(true);
        overlayPane.setPrefSize(scene.getWidth(), scene.getHeight());
        overlayPane.setMinSize(scene.getWidth(), scene.getHeight());
        overlayPane.setMaxSize(scene.getWidth(), scene.getHeight());

        paneRoot.getChildren().add(overlayPane);
        overlayPane.toFront();

        double startRadius = Math.hypot(scene.getWidth(), scene.getHeight());
        double finalRadius = TAILLE_TUILE * 0.7;
        DoubleProperty radiusProperty = new SimpleDoubleProperty(startRadius);

        Runnable refreshMask = () -> {
            Rectangle fullScreenRect = new Rectangle(scene.getWidth(), scene.getHeight());
            Circle hole = new Circle(playerCenterInRoot.getX(), playerCenterInRoot.getY(), radiusProperty.get());
            Shape mask = Shape.subtract(fullScreenRect, hole);
            mask.setFill(Color.BLACK);
            overlayPane.getChildren().setAll(mask);
        };

        radiusProperty.addListener((obs, oldValue, newValue) -> refreshMask.run());
        refreshMask.run();

        Timeline irisOutTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, e -> radiusProperty.set(startRadius)),
                new KeyFrame(Duration.seconds(1.1), e -> radiusProperty.set(finalRadius))
        );

        irisOutTimeline.setOnFinished(e -> {
            PauseTransition holdOnDeath = new PauseTransition(Duration.seconds(1.6));
            holdOnDeath.setOnFinished(event -> finDePartie(EndGameCause.PLAYER_DEAD));
            holdOnDeath.play();
        });
        irisOutTimeline.play();
    }

    public void initKeyboard(Scene scene) {
        scene.setOnKeyPressed(event -> {
            if (tempsRestant <= 0 || deathSequenceRunning) return;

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
            if (deathSequenceRunning) {
                velocityX = 0;
                velocityY = 0;
                return;
            }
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
            if (isSolidWall(fireCell.getX(), fireCell.getY())) {
                continue;
            }
            Node tile = getNodeAt(fireCell.getX(), fireCell.getY());
            if (tile != null) {
                tile.setStyle("-fx-effect: dropshadow(gaussian, rgba(255,120,0,0.9), 25, 0.6, 0, 0);");
            }
        }

        Timeline clearEffectTimeline = new Timeline(new KeyFrame(Duration.millis(450), event -> {
            for (GridPosition fireCell : bombMsg.getFireCells()) {
                if (isSolidWall(fireCell.getX(), fireCell.getY())) {
                    continue;
                }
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

        updatePassThroughBombState();

        double newX = playerX + velocityX;
        double newY = playerY + velocityY;

        if (newX < 0 || newX >= NB_COLONNES * TAILLE_TUILE || newY < 0 || newY >= NB_LIGNES * TAILLE_TUILE) {
            return;
        }

        int leftCell = (int) ((newX + COLLISION_MARGIN_X) / TAILLE_TUILE);
        int rightCell = (int) ((newX + TAILLE_TUILE - COLLISION_MARGIN_X - 1) / TAILLE_TUILE);
        int topCell = (int) ((newY + COLLISION_MARGIN_Y_TOP) / TAILLE_TUILE);
        int bottomCell = (int) ((newY + TAILLE_TUILE - COLLISION_MARGIN_Y_BOT - 1) / TAILLE_TUILE);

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
            onPlayerMove(playerId, cellX, cellY, dir);
        }
    }

    protected void onBombPlaced(String playerId, int bombX, int bombY) {
    }

    protected void onPlayerMove(String playerId, int cellX, int cellY, Direction direction) {
    }

    private boolean isSolid(int x, int y) {
        if (gameMap != null && y >= 0 && y < gameMap.getMap().size() && x >= 0 && x < gameMap.getMap().get(y).size()) {
            Content content = gameMap.getMap().get(y).get(x).getContent();
            if (content == Content.WALL || content == Content.BREAKABLE_WALL) {
                return true;
            }

            String bombKey = toBombKey(x, y);
            if (hasActiveBombAt(x, y)) {
                return !bombKey.equals(passThroughBombKey);
            }
            return false;
        }
        return true;
    }

    private void updatePassThroughBombState() {
        if (passThroughBombKey == null) {
            return;
        }

        ActiveBomb passThroughBomb = activeBombs.get(passThroughBombKey);
        if (passThroughBomb == null || passThroughBomb.exploded) {
            passThroughBombKey = null;
            return;
        }

        double hitboxLeft = playerX + COLLISION_MARGIN_X;
        double hitboxRight = playerX + TAILLE_TUILE - COLLISION_MARGIN_X;
        double hitboxTop = playerY + COLLISION_MARGIN_Y_TOP;
        double hitboxBottom = playerY + TAILLE_TUILE - COLLISION_MARGIN_Y_BOT;

        double bombLeft = passThroughBomb.x * TAILLE_TUILE;
        double bombRight = bombLeft + TAILLE_TUILE;
        double bombTop = passThroughBomb.y * TAILLE_TUILE;
        double bombBottom = bombTop + TAILLE_TUILE;

        boolean stillOverlappingBomb = hitboxRight > bombLeft
                && hitboxLeft < bombRight
                && hitboxBottom > bombTop
                && hitboxTop < bombBottom;

        if (!stillOverlappingBomb) {
            // Des que la hitbox ne chevauche plus la case, la bombe redevient bloquante.
            passThroughBombKey = null;
        }
    }

    private boolean isSolidWall(int x, int y) {
        if (gameMap != null && y >= 0 && y < gameMap.getMap().size() && x >= 0 && x < gameMap.getMap().get(y).size()) {
            return gameMap.getMap().get(y).get(x).getContent() == Content.WALL;
        }
        return true;
    }


}
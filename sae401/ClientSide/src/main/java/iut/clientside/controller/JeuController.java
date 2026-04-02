package iut.clientside.controller;

import iut.Cell;
import iut.Content;
import iut.Direction;
import iut.Map;
import iut.PerfectMapFactory;
import iut.PerfectMapWithBreakeableWallFactory;
import iut.Game;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.Entites.Bomb;
import iut.Entites.AI.AggressiveStrategy;
import iut.Entites.AI.SafeStrategy;
import iut.Entites.AI.StealerStrategy;
import iut.Entites.AI.QLearningStrategy;
import iut.clientside.model.SoloGameConfig;
import iut.PowerUpType;
import iut.clientside.model.PlayerConfig;
import iut.messages.*;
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
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.geometry.Point2D;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.geometry.Pos;
import javafx.scene.layout.Region;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;


public abstract class JeuController {

    private enum EndGameCause {
        TIME_UP,
        PLAYER_DEAD,
        PLAYER_WIN
    }

    private static final class ActiveBomb {
        private final int x;
        private final int y;
        private final int radius;
        private final ImageView view;
        private final Timeline fuseTimeline;
        private boolean exploded;

        private ActiveBomb(int x, int y, int radius, ImageView view, Timeline fuseTimeline) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.view = view;
            this.fuseTimeline = fuseTimeline;
            this.exploded = false;
        }
    }

    @FXML private GridPane plateauGrid;
    @FXML private Label labelScore;
    @FXML private Label labelTemps;
    @FXML private Label labelPseudo;
    private Label joueurNameLabel;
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
    private boolean deathAnimationCompleted = false;
    private boolean endScreenDisplayed = false;
    private Pane deathOverlayPane;
    private EndGameCause endGameCause = EndGameCause.TIME_UP;
    private final java.util.Map<String, ActiveBomb> activeBombs = new HashMap<>();
    private final java.util.Map<String, Node> activePowerUpViews = new HashMap<>();
    private final java.util.Map<String, PowerUpType> localPowerUps = new HashMap<>();
    private String passThroughBombKey;
    private int playerSpeedStat = 10;
    private int playerBombRadius = 1;
    private int playerBombCountMax = 1;
    private double playerBombTimer = 2.0;
    private int activeLocalBombCount = 0;
    private static final double LOCAL_POWER_UP_DROP_CHANCE = 0.35;

    protected AnimationTimer movementTimer;
    protected Timeline chrono;

    private int spawnCellX = 1;
    private int spawnCellY = 1;

    // === Gestion des bots ===
    private Game gameEngine;
    private Player joueur; // Le joueur humain comme Player dans le game engine
    private List<Player> bots;
    private List<ImageView> botViews;
    private List<AnimationJoueur> botAnimations;
    private List<Integer> botStrategyCounters; // Compteur pour exécuter stratégie moins souvent
    private Set<Integer> deadBotIndices = new HashSet<>(); // Indices des bots morts
    private java.util.Map<iut.Entites.Bomb, ImageView> activeBombViews = new java.util.HashMap<>(); // Suivi des bombes visuelles
    private java.util.Map<iut.Entites.Bomb, Player> activeBombOwners = new java.util.HashMap<>(); // Propriétaires des bombes
    private java.util.Map<String, Runnable> pendingExplosions = new java.util.HashMap<>(); // Suivi pour explosions en chaîne

    @FXML
    public void initialize() {
        // Initialiser la taille des cellules pour que l'IA (BotGridUtils, getCoordonatesByPixel)
        // utilise la même taille de tuile que l'affichage visuel
        Cell.length = TAILLE_TUILE;
        Cell.width  = TAILLE_TUILE;

        SoloGameConfig soloConfig = SoloGameConfig.getInstance();
        labelPseudo.setText(PlayerConfig.getInstance().getPseudo());
        tempsRestant = getConfiguredDurationMinutes() * 60;
        playerLives = getConfiguredPlayerLives();
        String coeurs = "❤ ".repeat(Math.max(0, playerLives)).trim();
        labelVies.setText(coeurs.isEmpty() ? "💀" : coeurs);
        refreshPowerUpHud();

        chargerSprites();
        genererPlateauProcedural();
        creerJoueur();
        creerBots();
        startMovementTimer();
        demarrerChrono();
    }

    protected int getConfiguredDurationMinutes() {
        return 3;
    }

    protected int getConfiguredPlayerLives() {
        return 3;
    }

    protected boolean useBreakableWalls() {
        return true;
    }

    protected Long getForcedMapSeed() {
        return null;
    }

    protected int[] getConfiguredSpawnCell() {
        return null;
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

        boolean withBreakableWalls = useBreakableWalls();
        Long forcedSeed = getForcedMapSeed();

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
        int[] configuredSpawn = getConfiguredSpawnCell();
        if (configuredSpawn != null && configuredSpawn.length == 2) {
            if (configuredSpawn[0] > 0 && configuredSpawn[1] > 0) {
                spawnCellX = configuredSpawn[0];
                spawnCellY = configuredSpawn[1];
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

        placerSprite(joueurView, playerX, playerY);
        placerPseudo(joueurNameLabel, playerX, playerY);

        plateauGrid.getChildren().addAll(joueurView, joueurNameLabel);
    }

    /**
     * Crée les bots configurés dans SoloGameConfig
     */
    private void creerBots() {
        SoloGameConfig soloConfig = SoloGameConfig.getInstance();
        bots = new ArrayList<>();
        botViews = new ArrayList<>();
        botAnimations = new ArrayList<>();
        botStrategyCounters = new ArrayList<>();
        gameEngine = new Game(gameMap);

        // Créer le joueur humain comme Player dans le game engine (ID 0)
        joueur = new Player(0, PlayerConfig.getInstance().getPseudo(), (int)playerX, (int)playerY, gameMap);
        joueur.setState(PlayerState.STOPPED);
        gameEngine.addPlayer(joueur);

        // Récupérer le nombre de bots à créer
        int botCountToCreate = soloConfig.getBotCount();
        if (botCountToCreate <= 0) {
            return; // Pas de bots à créer
        }

        // Récupérer les configurations des bots
        List<SoloGameConfig.BotConfig> botConfigs = soloConfig.getBotConfigs();

        // Sprites disponibles (0-34 sauf 6 et 9)
        int[] availableSprites = {0, 1, 2, 3, 4, 5, 7, 8, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34};

        int botId = 1; // Le joueur humain est l'ID 0

        // Obtenir les vraies dimensions de la map
        ArrayList<ArrayList<Cell>> mapData = gameMap.getMap();
        int mapHeight = mapData.size();
        int mapWidth = mapData.isEmpty() ? 0 : mapData.get(0).size();

        // Positions cibles pour les 3 bots dans les 3 autres coins
        // Format: {centerX, centerY}
        int[][] cornerTargets = {
            {mapWidth - 2, 1},           // Coin haut-droit
            {1, mapHeight - 2},             // Coin bas-gauche
            {mapWidth - 2, mapHeight - 2} // Coin bas-droit
        };

        // Créer seulement le nombre de bots demandé
        for (int botIndex = 0; botIndex < botCountToCreate && botIndex < botConfigs.size(); botIndex++) {
            SoloGameConfig.BotConfig config = botConfigs.get(botIndex);

            // Trouver une position de spawn valide près du coin cible
            int[] target = cornerTargets[botIndex];
            int targetX = target[0];
            int targetY = target[1];

            int botSpawnCellX = 1;
            int botSpawnCellY = 1;
            boolean foundValidSpawn = false;

            // Chercher une cellule valide (pas de mur) en spirale autour du coin cible
            for (int radius = 0; radius <= 4 && !foundValidSpawn; radius++) {
                for (int dx = -radius; dx <= radius && !foundValidSpawn; dx++) {
                    for (int dy = -radius; dy <= radius && !foundValidSpawn; dy++) {
                        // Chercher seulement les cellules à la bordure du carré (spirale)
                        if (Math.abs(dx) != radius && Math.abs(dy) != radius) {
                            continue;
                        }

                        int x = targetX + dx;
                        int y = targetY + dy;

                        if (x >= 1 && x < mapWidth - 1 && y >= 1 && y < mapHeight - 1) {
                            try {
                                // Accéder directement à la map par les coordonnées de case
                                Cell cell = mapData.get(y).get(x);
                                if (cell != null && cell.getContent() == Content.EMPTY) {
                                    botSpawnCellX = x;
                                    botSpawnCellY = y;
                                    foundValidSpawn = true;
                                }
                            } catch (Exception e) {
                                // Ignorer les exceptions et continuer la recherche
                            }
                        }
                    }
                }
            }

            int botPixelX = botSpawnCellX * TAILLE_TUILE;
            int botPixelY = botSpawnCellY * TAILLE_TUILE;

            // Créer le joueur bot avec la stratégie correspondante
            Player bot = new Player(botId, "Bot_" + botId, botPixelX, botPixelY, gameMap);
            bot.setBotDifficulty(config.getDifficulty());
            bot.setStockBombeMax(2);
            bot.setStockBombe(2);
            bot.setState(PlayerState.STOPPED);

            // Assigner la stratégie selon le type
            assignBotStrategy(bot, config.getType());

            bots.add(bot);
            botStrategyCounters.add(0); // Initialiser le compteur à 0 pour ce bot
            gameEngine.addPlayer(bot);

            // Créer la vue du bot avec animation - sprite aléatoire
            ImageView botView = new ImageView();
            botView.setFitWidth(TAILLE_TUILE);
            botView.setFitHeight(TAILLE_TUILE);

            // Choisir un sprite aléatoire pour le bot
            int randomSpriteId = availableSprites[(int)(Math.random() * availableSprites.length)];
            AnimationJoueur botAnimation = new AnimationJoueur(botView, randomSpriteId);
            botAnimations.add(botAnimation);

            // Ajouter à la GridPane
            plateauGrid.add(botView, 0, 0);
            botView.setTranslateX(botPixelX);
            botView.setTranslateY(botPixelY);
            botView.toFront();

            botViews.add(botView);

            // Incrémenter l'ID pour le prochain bot
            botId++;
        }
    }

    /**
     * Assigne la stratégie d'IA au bot selon son type
     */
    private void assignBotStrategy(Player bot, SoloGameConfig.BotTypeOption type) {
        switch (type) {
            case AGGRESSIVE:
                bot.setStrategy(new AggressiveStrategy());
                break;
            case SAFE:
                bot.setStrategy(new SafeStrategy());
                break;
            case STEALER:
                bot.setStrategy(new StealerStrategy());
                break;
            case Q_LEARNING:
                bot.setStrategy(new QLearningStrategy(bot.getName()));
                break;
            case RANDOM:
                // Choisir une stratégie aléatoire
                int random = (int)(Math.random() * 4);
                switch (random) {
                    case 0 -> bot.setStrategy(new AggressiveStrategy());
                    case 1 -> bot.setStrategy(new SafeStrategy());
                    case 2 -> bot.setStrategy(new StealerStrategy());
                    case 3 -> bot.setStrategy(new QLearningStrategy(bot.getName()));
                }
                break;
        }
    }

    private void demarrerChrono() {
        chrono = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (tempsRestant > 0) {
                tempsRestant--;
                int mins = tempsRestant / 60;
                int secs = tempsRestant % 60;
                labelTemps.setText(String.format("%d:%02d", mins, secs));
            } else {
                finDePartie(EndGameCause.TIME_UP);
            }
        }));
        chrono.setCycleCount(Timeline.INDEFINITE);
        chrono.play();
    }

    private String buildEndMessage(EndGameCause cause) {
        return switch (cause) {
            case PLAYER_DEAD -> "Vous êtes mort !";
            case PLAYER_WIN -> "Vous avez gagné !";
            case TIME_UP -> "Le temps de jeu est écoulé !";
        };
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
        if (!isServerAuthoritativeBombs()) {
            activeLocalBombCount = Math.max(0, activeLocalBombCount - 1);
        }
        bomb.fuseTimeline.stop();
        exploserBombe(bomb);
    }

    private void poserBombeGraphique() {
        if (tempsRestant <= 0) return;

        int bombX = (int)((playerX + TAILLE_TUILE / 2) / TAILLE_TUILE);
        int bombY = (int)((playerY + TAILLE_TUILE / 2) / TAILLE_TUILE);

        // Eviter de poser plusieurs bombes sur la même case
        if (gameMap.getMap().get(bombY).get(bombX).getContent() == Content.BOMB) {
            return;
        }
        gameMap.getMap().get(bombY).get(bombX).setContent(Content.BOMB);

        String playerId = PlayerConfig.getInstance().getPseudo();
        onBombPlaced(playerId, bombX, bombY);

        // En multi online, on laisse le serveur gérer l'apparition + l'explosion
        if (isServerAuthoritativeBombs()) {
            return;
        }

        if (hasActiveBombAt(bombX, bombY) || activeLocalBombCount >= playerBombCountMax) {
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

        Timeline explosionTimeline = new Timeline(new KeyFrame(Duration.seconds(playerBombTimer), e -> triggerBombExplosion(bombX, bombY)));
        ActiveBomb activeBomb = new ActiveBomb(bombX, bombY, playerBombRadius, bombeView, explosionTimeline);
        String bombKey = toBombKey(bombX, bombY);
        activeBombs.put(bombKey, activeBomb);
        activeLocalBombCount++;
        // Le joueur peut sortir de la case de sa bombe juste après la pose.
        passThroughBombKey = bombKey;
        explosionTimeline.play();

        System.out.println("BOMBE POSÉE VISUELLEMENT : " + folder + "B2_0.png");
    }

    /**
     * Affiche visuellement une bombe posée par un bot
     */
    private void afficherBombeBot(Bomb bomb) {
        if (activeBombViews.containsKey(bomb)) {
            return; // Déjà affichée
        }

        int bombX = bomb.getPosX() / TAILLE_TUILE;
        int bombY = bomb.getPosY() / TAILLE_TUILE;

        gameMap.getMap().get(bombY).get(bombX).setContent(Content.BOMB);

        SoundEffectManager.playBombPlaced();

        ImageView bombeView = new ImageView();
        bombeView.setFitWidth(TAILLE_TUILE);
        bombeView.setFitHeight(TAILLE_TUILE);

        plateauGrid.add(bombeView, bombX, bombY);
        bombeView.toFront();

        String folder = "/iut/clientside/output/bomb/";
        AnimationClient anim = new AnimationClient(bombeView, folder, "B2_", 11);
        anim.play();

        activeBombViews.put(bomb, bombeView);

        String key = bombX + ":" + bombY;
        Runnable explodeAction = () -> {
            pendingExplosions.remove(key);
            exploserBombeBot(bomb, bombX, bombY, bombeView);
        };
        pendingExplosions.put(key, explodeAction);

        // Programmer l'explosion (2 secondes)
        Timeline explosionTimeline = new Timeline(new KeyFrame(Duration.seconds(2), e -> {
            if (pendingExplosions.containsKey(key)) {
                explodeAction.run();
            }
        }));
        explosionTimeline.play();
    }

    /**
     * Gère l'explosion d'une bombe de bot
     */
    private void exploserBombeBot(Bomb bomb, int bombX, int bombY, ImageView bombeView) {
        plateauGrid.getChildren().remove(bombeView);
        activeBombViews.remove(bomb);

        SoundEffectManager.playBombExplosion();

        List<ImageView> explosionViews = new ArrayList<>();
        List<GridPosition> fireCells = new ArrayList<>();

        int radius = bomb.getRadius();

        // Explosion en croix selon le rayon de la bombe
        for (int i = -radius; i <= radius; i++) {
            // Horizontal
            int x = bombX + i;
            int y = bombY;
            if (x >= 0 && x < NB_COLONNES && y >= 0 && y < NB_LIGNES) {
                Content cellContent = gameMap.getMap().get(y).get(x).getContent();
                if (cellContent != Content.WALL) {
                    fireCells.add(new GridPosition(x, y));
                    if (cellContent == Content.BREAKABLE_WALL) {
                        gameMap.getMap().get(y).get(x).setContent(Content.EMPTY);
                        Node node = getNodeAt(x, y);
                        if (node instanceof ImageView) {
                            ((ImageView) node).setImage(imgSolHerbe);
                        }
                    } else if (cellContent == Content.BOMB) {
                        String key = x + ":" + y;
                        if (pendingExplosions.containsKey(key)) {
                            Runnable action = pendingExplosions.remove(key);
                            Platform.runLater(action);
                        }
                    }

                    ImageView explosionView = new ImageView();
                    explosionView.setFitWidth(TAILLE_TUILE);
                    explosionView.setFitHeight(TAILLE_TUILE);
                    plateauGrid.add(explosionView, x, y);
                    explosionViews.add(explosionView);

                    AnimationClient animExp = new AnimationClient(explosionView, "/iut/clientside/output/explosions/", "explosion_0_", 14);
                    animExp.play();
                }
            }

            // Vertical
            x = bombX;
            y = bombY + i;
            if (i != 0 && x >= 0 && x < NB_COLONNES && y >= 0 && y < NB_LIGNES) {
                Content cellContent = gameMap.getMap().get(y).get(x).getContent();
                if (cellContent != Content.WALL) {
                    fireCells.add(new GridPosition(x, y));
                    if (cellContent == Content.BREAKABLE_WALL) {
                        gameMap.getMap().get(y).get(x).setContent(Content.EMPTY);
                        Node node = getNodeAt(x, y);
                        if (node instanceof ImageView) {
                            ((ImageView) node).setImage(imgSolHerbe);
                        }
                    } else if (cellContent == Content.BOMB) {
                        String key = x + ":" + y;
                        if (pendingExplosions.containsKey(key)) {
                            Runnable action = pendingExplosions.remove(key);
                            Platform.runLater(action);
                        }
                    }

                    ImageView explosionView = new ImageView();
                    explosionView.setFitWidth(TAILLE_TUILE);
                    explosionView.setFitHeight(TAILLE_TUILE);
                    plateauGrid.add(explosionView, x, y);
                    explosionViews.add(explosionView);

                    AnimationClient animExp = new AnimationClient(explosionView, "/iut/clientside/output/explosions/", "explosion_0_", 14);
                    animExp.play();
                }
            }
        }

        checkPlayerCollision(fireCells);
        // Note : checkPlayerCollision gère déjà les bots (santé + mort), ne pas rappeler checkBotCollision

        Timeline clearExplosionTimeline = new Timeline(new KeyFrame(Duration.seconds(0.5), e -> {
            for (ImageView explosionView : explosionViews) {
                plateauGrid.getChildren().remove(explosionView);
            }
        }));
        clearExplosionTimeline.play();
    }


    private void exploserBombe(ActiveBomb bomb) {
        plateauGrid.getChildren().remove(bomb.view);
        SoundEffectManager.playBombExplosion();

        // Nettoie la case centrale de la bombe locale.
        if (bomb.y >= 0 && bomb.y < NB_LIGNES && bomb.x >= 0 && bomb.x < NB_COLONNES) {
            gameMap.getMap().get(bomb.y).get(bomb.x).setContent(Content.EMPTY);
        }

        List<ImageView> explosionViews = new ArrayList<>();
        List<GridPosition> fireCells = new ArrayList<>();
        List<GridPosition> destroyedWalls = new ArrayList<>();
        Set<String> chainedBombKeys = new LinkedHashSet<>();

        addExplosionCell(bomb.x, bomb.y, bomb, fireCells, destroyedWalls, explosionViews, chainedBombKeys);

        int[][] directions = {
                {0, -1},
                {0, 1},
                {-1, 0},
                {1, 0}
        };

        for (int[] dir : directions) {
            for (int step = 1; step <= bomb.radius; step++) {
                int x = bomb.x + dir[0] * step;
                int y = bomb.y + dir[1] * step;

                if (x < 0 || x >= NB_COLONNES || y < 0 || y >= NB_LIGNES) {
                    break;
                }

                Content cellContent = gameMap.getMap().get(y).get(x).getContent();
                if (cellContent == Content.WALL) {
                    break;
                }

                addExplosionCell(x, y, bomb, fireCells, destroyedWalls, explosionViews, chainedBombKeys);

                if (cellContent == Content.BREAKABLE_WALL) {
                    break;
                }
            }
        }

        checkPlayerCollision(fireCells);

        Timeline clearExplosionTimeline = new Timeline(new KeyFrame(Duration.seconds(0.5), e -> {
            for (ImageView explosionView : explosionViews) {
                plateauGrid.getChildren().remove(explosionView);
            }
            if (!isServerAuthoritativeBombs()) {
                for (GridPosition destroyedWall : destroyedWalls) {
                    maybeSpawnLocalPowerUp(destroyedWall.getX(), destroyedWall.getY());
                }
                checkLocalPowerUpPickup();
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

    private void addExplosionCell(int x, int y, ActiveBomb bomb, List<GridPosition> fireCells,
                                  List<GridPosition> destroyedWalls, List<ImageView> explosionViews,
                                  Set<String> chainedBombKeys) {
        Content cellContent = gameMap.getMap().get(y).get(x).getContent();
        if (cellContent == Content.WALL) {
            return;
        }

        fireCells.add(new GridPosition(x, y));
        if (cellContent == Content.BREAKABLE_WALL) {
            gameMap.getMap().get(y).get(x).setContent(Content.EMPTY);
            Node node = getNodeAt(x, y);
            if (node instanceof ImageView) {
                ((ImageView) node).setImage(imgSolHerbe);
            }
            destroyedWalls.add(new GridPosition(x, y));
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

    private void maybeSpawnLocalPowerUp(int x, int y) {
        if (Math.random() > LOCAL_POWER_UP_DROP_CHANCE) {
            return;
        }

        PowerUpType type = PowerUpType.randomType();
        localPowerUps.put(toBombKey(x, y), type);
        showPowerUp(x, y, type);
    }

    private void checkLocalPowerUpPickup() {
        if (isServerAuthoritativeBombs() || deathSequenceRunning) {
            return;
        }

        String key = toBombKey(getPlayerCellX(), getPlayerCellY());
        PowerUpType type = localPowerUps.remove(key);
        if (type == null) {
            return;
        }

        removePowerUp(getPlayerCellX(), getPlayerCellY());
        applyLocalPowerUp(type);
    }

    protected void handlePowerUpSpawned(PowerUpSpawnedMessage msg) {
        showPowerUp(msg.getX(), msg.getY(), msg.getPowerUpType());
    }

    protected void handlePowerUpCollected(PowerUpCollectedMessage msg) {
        removePowerUp(msg.getX(), msg.getY());

        String myId = PlayerConfig.getInstance().getPseudo();
        if (!myId.equals(msg.getPlayerId())) {
            return;
        }

        playerSpeedStat = msg.getSpeed();
        playerBombRadius = msg.getBombRadius();
        playerBombCountMax = msg.getBombCountMax();
        playerBombTimer = msg.getBombTimer();
        refreshPowerUpHud();
    }

    private void applyLocalPowerUp(PowerUpType type) {
        switch (type) {
            case SPEED -> playerSpeedStat = Math.min(playerSpeedStat + 2, 20);
            case BOMB_TIMER -> playerBombTimer = Math.max(0.8, playerBombTimer - 0.25);
            case BOMB_RADIUS -> playerBombRadius = Math.min(playerBombRadius + 1, 8);
            case BOMB_COUNT -> playerBombCountMax = Math.min(playerBombCountMax + 1, 8);
        }
        refreshPowerUpHud();
    }

    private void refreshPowerUpHud() {
        if (labelScore == null) {
            return;
        }

        labelScore.setText(String.format("💣 %d   🔥 %d   ⚡ %d   ⏱ %.2fs", playerBombCountMax, playerBombRadius, playerSpeedStat, playerBombTimer));
    }

    private void showPowerUp(int x, int y, PowerUpType type) {
        String key = toBombKey(x, y);
        removePowerUp(x, y);

        String imagePath = switch (type) {
            case BOMB_COUNT -> "/iut/clientside/media/PowerUp_BombePlus1.png";
            case BOMB_RADIUS -> "/iut/clientside/media/PowerUp_ZoneBombe.png";
            case SPEED -> "/iut/clientside/media/PowerUp_Vitesse.png";
            case BOMB_TIMER -> "/iut/clientside/media/PowerUp_TimeBombe.png";
        };

        URL url = getClass().getResource(imagePath);
        ImageView powerUpView = new ImageView();
        powerUpView.setFitWidth(TAILLE_TUILE);
        powerUpView.setFitHeight(TAILLE_TUILE);
        powerUpView.setPreserveRatio(true);
        powerUpView.setMouseTransparent(true);

        if (url != null) {
            powerUpView.setImage(new Image(url.toExternalForm()));
        }

        plateauGrid.add(powerUpView, x, y);
        powerUpView.toFront();
        activePowerUpViews.put(key, powerUpView);
    }

    private void removePowerUp(int x, int y) {
        Node node = activePowerUpViews.remove(toBombKey(x, y));
        if (node != null) {
            plateauGrid.getChildren().remove(node);
        }
    }

    private int getPlayerCellX() {
        return (int) ((playerX + TAILLE_TUILE / 2) / TAILLE_TUILE);
    }

    private int getPlayerCellY() {
        return (int) ((playerY + TAILLE_TUILE / 2) / TAILLE_TUILE);
    }

    private double getCurrentMovementStep() {
        return Math.max(1.5, playerSpeedStat / 5.0);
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
                String coeurs = "❤ ".repeat(Math.max(0, playerLives)).trim();
                labelVies.setText(coeurs.isEmpty() ? "💀" : coeurs);
                if (playerLives <= 0) {
                    lancerSequenceMort();
                }
                break;
            }
        }

        // Vérifier aussi les bots
        if (bots != null && gameEngine != null) {
            for (int i = 0; i < bots.size(); i++) {
                Player bot = bots.get(i);
                if (bot.getState() != PlayerState.DEAD) {
                    int botCellX = (int) ((bot.getPosX() + TAILLE_TUILE / 2) / TAILLE_TUILE);
                    int botCellY = (int) ((bot.getPosY() + TAILLE_TUILE / 2) / TAILLE_TUILE);

                    for (GridPosition fireCell : fireCells) {
                        if (fireCell.getX() == botCellX && fireCell.getY() == botCellY) {
                            // Le bot est touché par le feu !
                            // Réduire sa santé via le game engine
                            bot.setHealth(bot.getHealth() - 1);

                            // Mettre à jour l'état du bot si mort
                            if (bot.getHealth() <= 0) {
                                bot.setState(PlayerState.DEAD);
                                lancerAnimationMortBot(i);
                                verifierVictoire();
                            }
                            break;
                        }
                    }
                }
            }
        }
    }


    private void lancerSequenceMort() {
        if (deathSequenceRunning || endScreenDisplayed) {
            return;
        }

        deathSequenceRunning = true;
        deathAnimationCompleted = false;
        velocityX = 0;
        velocityY = 0;
        SoundEffectManager.playPlayerDeath();

        if (movementTimer != null) {
            movementTimer.stop();
        }
        if (chrono != null) {
            chrono.stop();
        }

        onLocalPlayerEliminated();
        animationPerso.jouerAnimationMort(this::onDeathAnimationFinished);
    }

    private void onDeathAnimationFinished() {
        deathAnimationCompleted = true;

        if (shouldShowLoseScreenAfterDeathAnimation()) {
            jouerTransitionMortVersFin();
        } else {
            onDeathAnimationCompletedWithoutEndScreen();
        }
    }

    private void jouerTransitionMortVersFin() {
        Scene scene = plateauGrid.getScene();
        if (scene == null) {
            onLocalPlayerDeathSequenceFinished();
            return;
        }

        Parent root = scene.getRoot();
        if (!(root instanceof Pane paneRoot)) {
            onLocalPlayerDeathSequenceFinished();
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
        deathOverlayPane = overlayPane;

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
            PauseTransition holdOnDeath = new PauseTransition(Duration.seconds(getDeathTransitionHoldDurationSeconds()));
            holdOnDeath.setOnFinished(event -> onLocalPlayerDeathSequenceFinished());
            holdOnDeath.play();
        });
        irisOutTimeline.play();
    }

    protected double getDeathTransitionHoldDurationSeconds() {
        return 1.6;
    }

    protected void clearDeathOverlay() {
        if (deathOverlayPane == null) {
            return;
        }

        Parent parent = deathOverlayPane.getParent();
        if (parent instanceof Pane paneParent) {
            paneParent.getChildren().remove(deathOverlayPane);
        }
        deathOverlayPane = null;
    }

    protected void onLocalPlayerDeathSequenceFinished() {
        clearDeathOverlay();
        finDePartie(EndGameCause.PLAYER_DEAD);
    }

    public void initKeyboard(Scene scene) {
        scene.setOnKeyPressed(event -> {
            if (tempsRestant <= 0 || deathSequenceRunning || endScreenDisplayed) return;

            double moveStep = getCurrentMovementStep();

            switch (event.getCode()) {
                case Z, UP -> {
                    velocityY = -moveStep;
                    currentDirection = "N";
                    animationPerso.changerEtat("N");
                }
                case S, DOWN -> {
                    velocityY = moveStep;
                    currentDirection = "S";
                    animationPerso.changerEtat("S");
                }
                case Q, LEFT -> {
                    velocityX = -moveStep;
                    currentDirection = "W";
                    animationPerso.changerEtat("W");
                }
                case D, RIGHT -> {
                    velocityX = moveStep;
                    currentDirection = "E";
                    animationPerso.changerEtat("E");
                }
                case SPACE -> poserBombeGraphique();
                default -> {}
            }
        });
        scene.setOnKeyReleased(event -> {
            if (deathSequenceRunning || endScreenDisplayed) {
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
                if (!isServerAuthoritativeBombs()) {
                    checkLocalPowerUpPickup();
                }
                updateMovement();
                updateBots();
            }
        };
        movementTimer.start();
    }

    protected void applyBombExplosionState(BombExplodedMessage bombMsg) {
        // La case d'origine de la bombe doit redevenir traversable.
        if (gameMap != null
                && bombMsg.getY() >= 0
                && bombMsg.getY() < gameMap.getMap().size()
                && bombMsg.getX() >= 0
                && bombMsg.getX() < gameMap.getMap().get(bombMsg.getY()).size()) {

            gameMap.getMap().get(bombMsg.getY()).get(bombMsg.getX()).setContent(Content.EMPTY);
        }

        for (GridPosition destroyedWall : bombMsg.getDestroyedWalls()) {
            if (gameMap != null
                    && destroyedWall.getY() >= 0
                    && destroyedWall.getY() < gameMap.getMap().size()
                    && destroyedWall.getX() >= 0
                    && destroyedWall.getX() < gameMap.getMap().get(destroyedWall.getY()).size()) {

                gameMap.getMap()
                        .get(destroyedWall.getY())
                        .get(destroyedWall.getX())
                        .setContent(Content.EMPTY);
            }

            setGroundTile(destroyedWall.getX(), destroyedWall.getY());
        }

        highlightFireCells(bombMsg);

        String myId = PlayerConfig.getInstance().getPseudo();

        if (!deathSequenceRunning && bombMsg.getAffectedPlayerIds().contains(myId)) {
            if (bombMsg.getDeadPlayerIds().contains(myId)) {
                playerLives = 0;
            } else {
                playerLives = Math.max(0, playerLives - 1);
            }

            String coeurs = "❤ ".repeat(Math.max(0, playerLives)).trim();
            labelVies.setText(coeurs.isEmpty() ? "💀" : coeurs);

            if (playerLives <= 0) {
                lancerSequenceMort();
            }
        }

        System.out.println(
                "Explosion sync @(" + bombMsg.getX() + ", " + bombMsg.getY() + ")"
                        + " | feu=" + bombMsg.getFireCells().size()
                        + " | murs=" + bombMsg.getDestroyedWalls().size()
                        + " | touchés=" + bombMsg.getAffectedPlayerIds()
                        + " | morts=" + bombMsg.getDeadPlayerIds()
        );
    }

    private void highlightFireCells(BombExplodedMessage bombMsg) {
        List<ImageView> explosionViews = new ArrayList<>();
        List<AnimationClient> explosionAnims = new ArrayList<>();

        for (GridPosition fireCell : bombMsg.getFireCells()) {
            if (isSolidWall(fireCell.getX(), fireCell.getY())) {
                continue;
            }

            ImageView explosionView = new ImageView();
            explosionView.setFitWidth(TAILLE_TUILE);
            explosionView.setFitHeight(TAILLE_TUILE);
            explosionView.setMouseTransparent(true);

            // IMPORTANT : surtout pas de setManaged(false) ici
            plateauGrid.add(explosionView, fireCell.getX(), fireCell.getY());
            explosionView.toFront();

            AnimationClient anim = new AnimationClient(
                    explosionView,
                    "/iut/clientside/output/explosions/",
                    "explosion_0_",
                    14
            );
            anim.play();

            explosionViews.add(explosionView);
            explosionAnims.add(anim);
        }

        Timeline clearExplosionTimeline = new Timeline(
                new KeyFrame(Duration.millis(500), event -> {
                    for (AnimationClient anim : explosionAnims) {
                        anim.stop();
                    }
                    plateauGrid.getChildren().removeAll(explosionViews);
                })
        );
        clearExplosionTimeline.setCycleCount(1);
        clearExplosionTimeline.play();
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

            if (nodeCol == null || nodeRow == null) {
                continue;
            }

            if (nodeCol == column && nodeRow == row) {
                return node;
            }
        }
        return null;
    }

    /**
     * Système de mouvement tile-based pour les bots.
     *
     * Principe : le bot se déplace case par case. Il ne décide de sa prochaine
     * direction QUE lorsqu'il est exactement aligné sur une case (posX % TAILLE_TUILE == 0
     * ET posY % TAILLE_TUILE == 0). Entre deux cases, il continue dans sa direction
     * courante sans aucune vérification supplémentaire, ce qui est garanti correct
     * puisque la destination a été validée à l'étape précédente.
     *
     * Cette approche élimine totalement le passage à travers les murs.
     */
    private void updateBots() {
        if (bots == null || bots.isEmpty() || gameEngine == null || botAnimations == null) return;

        for (int i = 0; i < bots.size(); i++) {
            Player bot = bots.get(i);
            if (bot.getState() == PlayerState.DEAD) continue;

            int posX = bot.getPosX();
            int posY = bot.getPosY();
            int speed = getBotSpeed(bot);

            // ── Aligné sur une case → décider la prochaine direction ──────────
            boolean onGrid = (posX % TAILLE_TUILE == 0) && (posY % TAILLE_TUILE == 0);
            if (onGrid) {

                // 1) Exécuter la stratégie (met à jour bot.getDirection())
                try {
                    if (bot.getStrategy() != null) {
                        bot.getStrategy().execute(bot, gameEngine);
                    }
                } catch (Exception e) {
                    System.err.println("Exception dans la stratégie du bot " + bot.getName() + " : " + e.getMessage());
                    e.printStackTrace();
                }

                // TRÈS IMPORTANT : Annuler tout déplacement physique que la méthode `deplacer` du Player
                // a pu faire depuis la stratégie pour forcer le bot à utiliser le tile-movement du Controller.
                bot.setPosX(posX);
                bot.setPosY(posY);

                // 2) Poser une bombe si demandé
                if (bot.isWantsToPutBomb()) {
                    Bomb bomb = bot.putBomb();
                    if (bomb != null) {
                        gameEngine.getBombs().add(bomb);
                        activeBombOwners.put(bomb, bot);
                        afficherBombeBot(bomb);
                    }
                    bot.setWantsToPutBomb(false);
                }

                // 3) Valider la direction : la case cible doit être libre (pas mur ni bombe)
                int cellX = posX / TAILLE_TUILE;
                int cellY = posY / TAILLE_TUILE;
                String chosenDir = bot.getDirection();

                if (!isDirectionWalkable(chosenDir, cellX, cellY)) {
                    // La stratégie a donné une direction bloquée → chercher une alternative aléatoire
                    List<String> candidates = new ArrayList<>(List.of("N", "S", "E", "W"));
                    Collections.shuffle(candidates, new Random());
                    String alt = null;
                    for (String d : candidates) {
                        if (isDirectionWalkable(d, cellX, cellY)) {
                            alt = d;
                            break;
                        }
                    }
                    if (alt == null) continue; // complètement cerné → reste sur place
                    bot.setDirection(alt);
                }
            }

            // ── Appliquer le déplacement dans la direction courante ────────────
            int dx = 0, dy = 0;
            switch (bot.getDirection()) {
                case "N" -> dy = -speed;
                case "S" -> dy =  speed;
                case "W" -> dx = -speed;
                case "E" -> dx =  speed;
                default  -> { continue; }   // aucune direction valide
            }

            double newBotX = posX + dx;
            double newBotY = posY + dy;

            if (checkEntityCollision(newBotX, newBotY, posX, posY)) {
                // S'il y a un joueur ou autre bot, le bot attend
                continue;
            }

            bot.setPosX((int)newBotX);
            bot.setPosY((int)newBotY);
        }

        // ── Mettre à jour les vues ─────────────────────────────────────────────
        for (int i = 0; i < bots.size() && i < botViews.size() && i < botAnimations.size(); i++) {
            Player bot        = bots.get(i);
            ImageView botView = botViews.get(i);
            AnimationJoueur botAnim = botAnimations.get(i);

            if (bot.getState() == PlayerState.DEAD) {
                if (!deadBotIndices.contains(i)) lancerAnimationMortBot(i);
            } else {
                botView.setTranslateX(bot.getPosX());
                botView.setTranslateY(bot.getPosY());
                switch (bot.getDirection()) {
                    case "N" -> botAnim.changerEtat("N");
                    case "S" -> botAnim.changerEtat("S");
                    case "E" -> botAnim.changerEtat("E");
                    case "W" -> botAnim.changerEtat("W");
                }
            }
        }
    }

    /**
     * Vérifie si un bot peut se déplacer dans la direction donnée depuis sa case actuelle.
     * Bloque sur les murs (solides) et les cases occupées par une bombe.
     */
    private boolean isDirectionWalkable(String dir, int cellX, int cellY) {
        int nx = cellX, ny = cellY;
        switch (dir) {
            case "N" -> ny--;
            case "S" -> ny++;
            case "W" -> nx--;
            case "E" -> nx++;
            default  -> { return false; }
        }
        return !isSolid(nx, ny) && !isBombCell(nx, ny);
    }

    /** Retourne vrai si la case (cellX, cellY) contient une bombe. */
    private boolean isBombCell(int cellX, int cellY) {
        if (gameMap == null) return false;
        var rows = gameMap.getMap();
        if (cellY < 0 || cellY >= rows.size()) return false;
        var row = rows.get(cellY);
        if (cellX < 0 || cellX >= row.size()) return false;
        return row.get(cellX).getContent() == Content.BOMB;
    }

    /**
     * Vitesse de déplacement du bot en pixels par frame, selon la difficulté.
     * Toutes les valeurs divisent exactement TAILLE_TUILE (48) → le bot
     * atterrit toujours exactement sur une case.
     *   EASY   → 1 px/frame  (48 frames / case ≈ 0,8 s)
     *   MEDIUM → 2 px/frame  (24 frames / case ≈ 0,4 s)
     *   HARD   → 3 px/frame  (16 frames / case ≈ 0,27 s)
     */
    private int getBotSpeed(Player bot) {
        if (bot.getBotDifficulty() == null) return 2;
        return switch (bot.getBotDifficulty()) {
            case EASY   -> 1;
            case MEDIUM -> 2;
            case HARD   -> 3;
        };
    }

    /**
     * Lance l'animation de mort d'un bot et le supprime du plateau
     */
    private void lancerAnimationMortBot(int botIndex) {
        if (botIndex < 0 || botIndex >= bots.size() || botIndex >= botAnimations.size() || botIndex >= botViews.size()) {
            return;
        }

        deadBotIndices.add(botIndex);
        AnimationJoueur botAnim = botAnimations.get(botIndex);
        ImageView botView = botViews.get(botIndex);

        // Jouer l'animation de mort
        botAnim.changerEtat("DEAD");

        // Après 1 seconde, enlever le bot du plateau
        Timeline removeBotTimeline = new Timeline(new KeyFrame(Duration.seconds(1.0), e -> {
            plateauGrid.getChildren().remove(botView);
        }));
        removeBotTimeline.play();
    }

    /**
     * Vérifie si le joueur est le dernier en vie = Victoire !
     */
    private void verifierVictoire() {
        if (bots == null || bots.isEmpty()) {
            return;
        }

        // Compter les bots vivants
        long botsVivants = bots.stream()
            .filter(bot -> bot.getState() != PlayerState.DEAD)
            .count();

        // Si aucun bot vivant et joueur vivant = Victoire !
        if (botsVivants == 0 && playerLives > 0) {
            lancerSequenceVictoire();
        }
    }

    /**
     * Lance la séquence de victoire quand tous les bots sont morts
     */
    protected void lancerSequenceVictoire() {
        if (endScreenDisplayed) {
            return;
        }

        if (movementTimer != null) {
            movementTimer.stop();
        }
        if (chrono != null) {
            chrono.stop();
        }

        endScreenDisplayed = true;

        // Afficher un message de victoire après 2 secondes
        Timeline victoryTimeline = new Timeline(new KeyFrame(Duration.seconds(2.0), e -> {
            afficherEcranVictoire();
        }));
        victoryTimeline.play();
    }

    /**
     * Affiche l'écran de victoire
     */
    private void afficherEcranVictoire() {
        Scene scene = plateauGrid.getScene();
        if (scene == null) {
            return;
        }

        Parent root = scene.getRoot();
        if (!(root instanceof Pane paneRoot)) {
            return;
        }

        // Créer une pane globale pour l'écran de victoire (assombri)
        Pane victoryPane = new Pane();
        // setManaged(false) pour qu'il se superpose au-dessus sans casser le layout du parent
        victoryPane.setManaged(false);
        victoryPane.setStyle("-fx-background-color: rgba(0, 0, 0, 0.85);");

        // S'assurer que le pane prend toute la place de la fenêtre
        victoryPane.layoutXProperty().bind(paneRoot.layoutXProperty().negate());
        victoryPane.layoutYProperty().bind(paneRoot.layoutYProperty().negate());
        victoryPane.prefWidthProperty().bind(scene.widthProperty());
        victoryPane.prefHeightProperty().bind(scene.heightProperty());

        // Boite intérieure pour le cadre stylisé
        javafx.scene.layout.VBox innerBox = new javafx.scene.layout.VBox(25);
        innerBox.setAlignment(javafx.geometry.Pos.CENTER);
        innerBox.setStyle("-fx-background-color: linear-gradient(to bottom right, #FFD700, #FFA500); " +
                "-fx-padding: 40 60; " +
                "-fx-background-radius: 20; " +
                "-fx-border-color: white; " +
                "-fx-border-width: 4; " +
                "-fx-border-radius: 20; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 15, 0, 0, 10);");
        innerBox.setMaxWidth(450);

        // Label de victoire principal
        Label victoryLabel = new Label("🏆VICTOIRE");
        victoryLabel.setStyle("-fx-font-size: 44px; -fx-text-fill: #2C3E50; -fx-font-weight: bold; -fx-font-family: 'Arial Black';");

        // Sous-titre
        Label subtitleLabel = new Label("Tous les adversaires sont vaincus !");
        subtitleLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: #2C3E50; -fx-font-weight: bold;");

        // Bouton retour au menu
        javafx.scene.control.Button returnButton = new javafx.scene.control.Button("Retour au Menu");
        String btnBaseStyle = "-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 12px 30px; -fx-background-color: #2C3E50; -fx-text-fill: white; -fx-background-radius: 12; -fx-cursor: hand;";
        String btnHoverStyle = "-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 12px 30px; -fx-background-color: #1A252F; -fx-text-fill: gold; -fx-background-radius: 12; -fx-cursor: hand;";

        returnButton.setStyle(btnBaseStyle);
        returnButton.setOnMouseEntered(e -> returnButton.setStyle(btnHoverStyle));
        returnButton.setOnMouseExited(e -> returnButton.setStyle(btnBaseStyle));
        returnButton.setOnAction(e -> retournerAuMenu());

        innerBox.getChildren().addAll(victoryLabel, subtitleLabel, returnButton);
        victoryPane.getChildren().add(innerBox);

        // Centrage manuel de la boite via des bindings
        innerBox.layoutXProperty().bind(scene.widthProperty().subtract(innerBox.widthProperty()).divide(2));
        innerBox.layoutYProperty().bind(scene.heightProperty().subtract(innerBox.heightProperty()).divide(2));

        // Animation d'apparition (Scale + Fade)
        innerBox.setScaleX(0.5);
        innerBox.setScaleY(0.5);
        innerBox.setOpacity(0);

        javafx.animation.FadeTransition ft = new javafx.animation.FadeTransition(javafx.util.Duration.seconds(0.6), innerBox);
        ft.setToValue(1);

        javafx.animation.ScaleTransition st = new javafx.animation.ScaleTransition(javafx.util.Duration.seconds(0.6), innerBox);
        st.setToX(1.0);
        st.setToY(1.0);
        st.setInterpolator(javafx.animation.Interpolator.EASE_OUT);

        paneRoot.getChildren().add(victoryPane);
        ft.play();
        st.play();

        // Ajout d'animation de pulse sur le label
        javafx.animation.ScaleTransition pulse = new javafx.animation.ScaleTransition(javafx.util.Duration.seconds(1.2), victoryLabel);
        pulse.setByX(0.1);
        pulse.setByY(0.1);
        pulse.setCycleCount(javafx.animation.Animation.INDEFINITE);
        pulse.setAutoReverse(true);
        pulse.play();
    }

    /**
     * Retourne au menu principal
     */
    private void retournerAuMenu() {
        try {
            // Arrêter les timers
            if (movementTimer != null) {
                movementTimer.stop();
            }
            if (chrono != null) {
                chrono.stop();
            }

            // Charger la scène du menu avec gestion d'erreur
            FXMLLoader loader = new FXMLLoader();
            URL resource = getClass().getResource("/iut/clientside/helloView.fxml");

            if (resource == null) {
                System.err.println("FXML non trouvé: /iut/clientside/helloView.fxml");
                // Charger simplement une scène vide comme fallback
                Scene emptyScene = new Scene(new Pane(), 800, 600);
                Stage stage = (Stage) plateauGrid.getScene().getWindow();
                stage.setScene(emptyScene);
                return;
            }

            loader.setLocation(resource);
            Parent menuRoot = loader.load();
            Scene menuScene = new Scene(menuRoot);

            // Changer de scène
            Stage stage = (Stage) plateauGrid.getScene().getWindow();
            stage.setScene(menuScene);
        } catch (IOException e) {
            System.err.println("Erreur lors du retour au menu: " + e.getMessage());
            e.printStackTrace();
        }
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

        if (isSolidForEntity(leftCell, topCell, playerX, playerY) || isSolidForEntity(rightCell, topCell, playerX, playerY) ||
                isSolidForEntity(leftCell, bottomCell, playerX, playerY) || isSolidForEntity(rightCell, bottomCell, playerX, playerY)) {
            return;
        }

        if (checkEntityCollision(newX, newY, playerX, playerY)) {
            return;
        }

        playerX = newX;
        playerY = newY;


        // Synchroniser avec le Game engine
        if (joueur != null) {
            joueur.setPosX((int)playerX);
            joueur.setPosY((int)playerY);
        }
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

    protected void onLocalPlayerEliminated() {
    }

    protected boolean shouldShowLoseScreenAfterDeathAnimation() {
        return true;
    }

    protected void onDeathAnimationCompletedWithoutEndScreen() {
    }

    protected boolean isDeathSequenceRunning() {
        return deathSequenceRunning;
    }

    protected boolean isDeathAnimationCompleted() {
        return deathAnimationCompleted;
    }

    protected void afficherEcranDefaite() {
        finDePartie(EndGameCause.PLAYER_DEAD);
    }

    protected void afficherEcranVictoire() {
        finDePartie(EndGameCause.PLAYER_WIN);
    }

    protected void lancerTransitionMortVersEcranDeFin() {
        jouerTransitionMortVersFin();
    }

    protected boolean isServerAuthoritativeBombs() {
        return false;
    }

    protected GridPane getPlateauGrid() {
        return plateauGrid;
    }

    protected int getTileSize() {
        return TAILLE_TUILE;
    }

    private boolean isSolidForEntity(int x, int y, double entityX, double entityY) {
        if (gameMap != null && y >= 0 && y < gameMap.getMap().size() && x >= 0 && x < gameMap.getMap().get(y).size()) {
            Content content = gameMap.getMap().get(y).get(x).getContent();
            if (content == Content.WALL || content == Content.BREAKABLE_WALL) return true;
            if (content == Content.BOMB) {
                double marginX = 10;
                double marginYTop = 15;
                double marginYBot = 5;
                int oldLeftCell = (int) ((entityX + marginX) / TAILLE_TUILE);
                int oldRightCell = (int) ((entityX + TAILLE_TUILE - marginX - 1) / TAILLE_TUILE);
                int oldTopCell = (int) ((entityY + marginYTop) / TAILLE_TUILE);
                int oldBottomCell = (int) ((entityY + TAILLE_TUILE - marginYBot - 1) / TAILLE_TUILE);

                boolean alreadyInside = (x >= oldLeftCell && x <= oldRightCell) && (y >= oldTopCell && y <= oldBottomCell);
                return !alreadyInside;
            }
            return false;
        }
        return true;
    }

    private boolean checkEntityCollision(double newX, double newY, double myX, double myY) {
        double marginX = 10;
        double marginYTop = 15;
        double marginYBot = 5;
        double hLeft = newX + marginX;
        double hRight = newX + TAILLE_TUILE - marginX;
        double hTop = newY + marginYTop;
        double hBot = newY + TAILLE_TUILE - marginYBot;

        if (bots != null) {
            for (Player bot : bots) {
                if (bot.getState() == PlayerState.DEAD) continue;
                if (bot.getPosX() == myX && bot.getPosY() == myY) continue;
                double bLeft = bot.getPosX() + marginX;
                double bRight = bot.getPosX() + TAILLE_TUILE - marginX;
                double bTop = bot.getPosY() + marginYTop;
                double bBot = bot.getPosY() + TAILLE_TUILE - marginYBot;
                if (hLeft < bRight && hRight > bLeft && hTop < bBot && hBot > bTop) return true;
            }
        }

        if (joueur != null && (myX != playerX || myY != playerY)) {
            if (joueur.getState() != PlayerState.DEAD) {
                double pLeft = playerX + marginX;
                double pRight = playerX + TAILLE_TUILE - marginX;
                double pTop = playerY + marginYTop;
                double pBot = playerY + TAILLE_TUILE - marginYBot;
                if (hLeft < pRight && hRight > pLeft && hTop < pBot && hBot > pTop) return true;
            }
        }
        return false;
    }

    private boolean isSolidWall(int x, int y) {
        if (gameMap != null && y >= 0 && y < gameMap.getMap().size() && x >= 0 && x < gameMap.getMap().get(y).size()) {
            return gameMap.getMap().get(y).get(x).getContent() == Content.WALL;
        }
        return true;
    }

        if (movementTimer != null) {
            movementTimer.stop();
        }
        if (chrono != null) {
            chrono.stop();
        }

        animationPerso.changerEtat("V");

        PauseTransition pause = new PauseTransition(Duration.seconds(2));
        pause.setOnFinished(e -> finDePartie());
        pause.play();
    }
}

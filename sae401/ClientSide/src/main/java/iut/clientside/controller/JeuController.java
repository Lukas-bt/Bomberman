package iut.clientside.controller;

import iut.Cell;
import iut.Content;
import iut.Direction;
import iut.Map;
import iut.PerfectMapFactory;
import iut.PerfectMapWithBreakeableWallFactory;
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
import java.util.List;
import java.util.Set;


public abstract class JeuController implements iut.clientside.network.NetworkObserver {
    private enum EndGameCause {
        TIME_UP,
        PLAYER_DEAD,
        PLAYER_WIN
    }

    /** Entité interne représentant une bombe active sur le terrain. */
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

    @FXML private javafx.scene.control.ListView<String> chatListView;
    @FXML private javafx.scene.control.TextField chatInputField;



    // Sécurité pour ne pas bouger le perso en écrivant
    private boolean isTyping = false;

    private final int NB_COLONNES = 15;
    private final int NB_LIGNES = 13;
    private final int TAILLE_TUILE = 48;
    
    // Marges de collision (hitbox du joueur)
    private static final double COLLISION_MARGIN_X = 10;
    private static final double COLLISION_MARGIN_Y_TOP = 15;
    private static final double COLLISION_MARGIN_Y_BOT = 5;

    // Ressources graphiques (sprites) du terrain
    private Image imgSolHerbe;
    private Image imgMurIndestructible;
    private Image imgMurCassable;
    
    /** Carte mathématique (matrice) actuelle chargée. */
    private Map gameMap;

    // Gestion du joueur local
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
    
    // Suivi d'état et d'interface
    private boolean deathSequenceRunning = false;
    private boolean deathAnimationCompleted = false;
    private boolean endScreenDisplayed = false;
    private Pane deathOverlayPane;
    private EndGameCause endGameCause = EndGameCause.TIME_UP;
    
    // Collections et inventaires internes
    private final java.util.Map<String, ActiveBomb> activeBombs = new HashMap<>();
    private final java.util.Map<String, Node> activePowerUpViews = new HashMap<>();
    private final java.util.Map<String, PowerUpType> localPowerUps = new HashMap<>();
    private String passThroughBombKey;
    
    // Statistiques des power-ups
    private int playerSpeedStat = 10;
    private int playerBombRadius = 1;
    private int playerBombCountMax = 1;
    private double playerBombTimer = 2.0;
    private int activeLocalBombCount = 0;
    private static final double LOCAL_POWER_UP_DROP_CHANCE = 0.35;

    // Moteurs temps et rendu
    private AnimationTimer movementTimer;
    private Timeline chrono;

    // Position de réapparition
    private int spawnCellX = 1;
    private int spawnCellY = 1;

    /**
     * Initialise l'interface, les données du joueur, le HUD, génère la carte
     * et démarre les horloges (chronomètre, mouvements).
     */
    @FXML
    public void initialize() {
        labelPseudo.setText(PlayerConfig.getInstance().getPseudo());
        tempsRestant = getConfiguredDurationMinutes() * 60;
        playerLives = getConfiguredPlayerLives();
        String coeurs = "❤ ".repeat(Math.max(0, playerLives)).trim();
        labelVies.setText(coeurs.isEmpty() ? "💀" : coeurs);
        refreshPowerUpHud();

        chargerSprites();
        genererPlateauProcedural();
        creerJoueur();
        startMovementTimer();
        demarrerChrono();

        // 🚨 LES LIGNES MANQUANTES POUR LE CHAT SONT ICI :
        iut.clientside.network.NetworkManager.getInstance().addObserver(this);

        if (chatInputField != null) {
            // Envoyer le message avec la touche Entrée
            chatInputField.setOnAction(e -> envoyerMessageChat());

            // Empêcher le perso de bouger quand on clique sur le chat
            chatInputField.focusedProperty().addListener((obs, oldVal, newVal) -> {
                isTyping = newVal;
                if (newVal) {
                    velocityX = 0;
                    velocityY = 0;
                }
            });
        }
    }

    /** Permet aux sous-classes de forcer la durée spécifique par mode de jeu. */
    protected int getConfiguredDurationMinutes() {
        return 3;
    }

    /** Permet aux sous-classes de définir le capital de vies initial. */
    protected int getConfiguredPlayerLives() {
        return 3;
    }

    /** Détermine si la carte doit contenir des murs destructibles. */
    protected boolean useBreakableWalls() {
        return true;
    }

    /** Obtient la seed (graine) imposée pour générer la carte. Null en mode solo. */
    protected Long getForcedMapSeed() {
        return null;
    }

    /** 
     * Définit la cellule de réapparition [x,y] à utiliser. 
     * Null si dynamique. 
     */
    protected int[] getConfiguredSpawnCell() {
        return null;
    }

    /**
     * Charge les images des éléments de la carte (sol, murs, murs cassables).
     */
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

    /**
     * Génère de manière procédurale les murs de la carte selon les algorithmes fournis,
     * puis instancie les `ImageView` dans la `plateauGrid`.
     */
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


    /**
     * Recherche une position valide pour que le personnage apparaisse (sans mur).
     * Si aucune position valide, prend le milieu du plateau.
     */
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

    /**
     * Crée l'étiquette (Label) flottante affichant le pseudo du joueur.
     * @param pseudo Le pseudo à afficher.
     * @return Le Label configuré.
     */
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

    /**
     * Place graphiquement le sprite d'une entité à des coordonnées précises.
     * @param view L'imageView du sprite.
     * @param x Coordonnée X en pixels.
     * @param y Coordonnée Y en pixels.
     */
    protected void placerSprite(ImageView view, double x, double y) {
        view.relocate(x, y);
        view.toFront();
    }

    /**
     * Centre le label pseudo juste au-dessus des coordonnées du sprite.
     * @param label Le label contenant le pseudo.
     * @param x Coordonnée X de base de l'entité.
     * @param y Coordonnée Y de base de l'entité.
     */
    protected void placerPseudo(Label label, double x, double y) {
        label.applyCss();
        label.autosize();
        double labelX = x + (TAILLE_TUILE - label.getWidth()) / 2.0;
        double labelY = y - 22;
        label.relocate(labelX, labelY);
        label.toFront();
    }

    /**
     * Initialise l'affichage et l'animation du joueur local. 
     * Récupère le skin sélectionné, le place sur la carte et ajoute son nom au-dessus.
     */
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

    /**
     * Lance le compte à rebours de fin de partie.
     * À l'expiration du temps, déclenche la méthode de fin du jeu correspondante.
     */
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

    /**
     * Construit le message adapté selon la cause de fin du jeu.
     * @param cause La condition ayant menée à l'arrêt de la partie.
     * @return Le message correspondant.
     */
    private String buildEndMessage(EndGameCause cause) {
        return switch (cause) {
            case PLAYER_DEAD -> "Vous êtes mort !";
            case PLAYER_WIN -> "Vous avez gagné !";
            case TIME_UP -> "Le temps de jeu est écoulé !";
        };
    }

    /**
     * Stoppe alors la logique de jeu (chrono, mouvement) et bascule vers la scène de fin de jeu
     * avec le message approprié (victoire/défaite).
     * @param cause La cause finale de l'arrêt du jeu.
     */
    void finDePartie(EndGameCause cause) {
        // 🚨 ON SE DÉSABONNE DU RÉSEAU ICI (pour le chat et les events)
        iut.clientside.network.NetworkManager.getInstance().removeObserver(this);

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

    /**
     * Raccourci de fin de partie utilisant la dernière cause enregistrée
     * (par défaut TIME_UP).
     */
    void finDePartie() {
        finDePartie(endGameCause);
    }

    /**
     * Génère une clé unique pour chaque cellule (x,y), afin de retrouver des éléments (bombes).
     * @param x Coordonnée de la tuile en X
     * @param y Coordonnée de la tuile en Y
     */
    private String toBombKey(int x, int y) {
        return x + ":" + y;
    }

    /** Vérifie si une bombe active est présente à ces coordonnées. */
    private boolean hasActiveBombAt(int x, int y) {
        ActiveBomb bomb = activeBombs.get(toBombKey(x, y));
        return bomb != null && !bomb.exploded;
    }

    /**
     * Déclenche et résout l'explosion visuelle (flammes) et logique (destruction)
     * d'une bombe spécifique sur le plateau.
     */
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
        if(bomb.fuseTimeline != null){
            bomb.fuseTimeline.stop();
        }
        exploserBombe(bomb);
    }

    /**
     * Gère la pose d'une bombe sur le terrain.
     * En solo, s'occupe intégralement de son animation, de son compte à rebours et du tracking.
     * En multijoueur, délègue sa gestion au serveur via un message.
     */
    private void poserBombeGraphique() {
        if (tempsRestant <= 0) return;

        int bombX = (int) ((playerX + TAILLE_TUILE / 2) / TAILLE_TUILE);
        int bombY = (int) ((playerY + TAILLE_TUILE / 2) / TAILLE_TUILE);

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
     * Traite tous les effets consécutifs à l'explosion d'une bombe (destruction de murs,
     * flammes, dégâts aux joueurs et bots, probabilité de loot).
     * @param bomb La bombe venant d'exploser.
     */
    private void exploserBombe(ActiveBomb bomb) {
        plateauGrid.getChildren().remove(bomb.view);
        SoundEffectManager.playBombExplosion();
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
        // 🚨 LE FILTRE ANTI-VOL DE TOUCHE ESPACE
        // Ce filtre attrape la touche Espace AVANT tout le reste
        scene.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.SPACE) {
                // Si on n'est PAS en train de taper du texte dans la barre de chat
                if (chatInputField == null || !chatInputField.isFocused()) {
                    poserBombeGraphique(); // On pose la bombe
                    event.consume(); // 🛑 On détruit l'événement pour que le chat ne l'utilise pas !
                }
            }
        });

        scene.setOnKeyPressed(event -> {
            if (tempsRestant <= 0 || deathSequenceRunning || endScreenDisplayed) return;

            // Focus le chat automatiquement avec la touche 'T'
            if (event.getCode() == javafx.scene.input.KeyCode.T) {
                if (chatInputField != null && !chatInputField.isFocused()) {
                    chatInputField.requestFocus();
                    event.consume();
                    return;
                }
            }

            // Bloquer les mouvements du joueur si on est en train d'écrire
            if (isTyping) return;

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
                // (J'ai retiré le case SPACE d'ici, car il est géré en priorité par le filtre au-dessus !)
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
            }
        };
        movementTimer.start();
    }

    protected void applyBombExplosionState(BombExplodedMessage bombMsg) {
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

    private boolean isSolidWall(int x, int y) {
        if (gameMap != null && y >= 0 && y < gameMap.getMap().size() && x >= 0 && x < gameMap.getMap().get(y).size()) {
            return gameMap.getMap().get(y).get(x).getContent() == Content.WALL;
        }
        return true;
    }
    protected void lancerSequenceVictoire() {
        if (endScreenDisplayed) {
            return;
        }

        velocityX = 0;
        velocityY = 0;

        if (movementTimer != null) {
            movementTimer.stop();
        }
        if (chrono != null) {
            chrono.stop();
        }

        animationPerso.changerEtat("V");

        PauseTransition pause = new PauseTransition(Duration.seconds(2));
        pause.setOnFinished(e -> afficherEcranVictoire());
        pause.play();
    }

    private void envoyerMessageChat() {
        if (chatInputField == null) return;
        String texte = chatInputField.getText().trim();
        if (!texte.isEmpty()) {
            String pseudo = PlayerConfig.getInstance().getPseudo();
            // Envoi au serveur
            iut.clientside.network.NetworkManager.getInstance().send(new ChatMessage(pseudo, texte));

            // On vide le champ et on redonne le focus au jeu
            chatInputField.clear();
            if (plateauGrid != null) plateauGrid.requestFocus();
        }
    }

    @Override
    public void onMessageReceived(Message message) {
        if (message instanceof ChatMessage chatMsg) {
            Platform.runLater(() -> {
                if (chatListView != null) {
                    chatListView.getItems().add(chatMsg.getPlayerId() + " : " + chatMsg.getContent());
                    chatListView.scrollTo(chatListView.getItems().size() - 1); // Toujours voir le dernier message
                }
            });
        }
    }
}

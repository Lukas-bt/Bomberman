package iut.clientside.controller;

import iut.Direction;
import iut.clientside.model.PlayerConfig;
import iut.clientside.model.OnlineGameConfig;
import iut.messages.GameEndMessage;
import iut.messages.PowerUpCollectedMessage;
import iut.messages.PowerUpSpawnedMessage;
import iut.clientside.network.NetworkManager;
import iut.messages.BombExplodedMessage;
import iut.messages.BombPlacedMessage;
import iut.messages.Message;
import iut.messages.MoveMessage;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import iut.messages.PlayerLeaveMessage;
import javafx.application.Platform;
import javafx.scene.image.ImageView;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.util.HashMap;
import java.util.Map;
import java.io.IOException;

import java.util.List;

/**
 * Contrôleur de la vue de jeu en multijoueur.
 *
 * <p>Cette classe étend le comportement local de {@link JeuController} en
 * y ajoutant la synchronisation réseau : déplacements des autres joueurs,
 * bombes distantes, power-ups et fin de partie.</p>
 */
public class JeuOnlineController extends JeuController {

    private final Map<String, ImageView> otherPlayerViews = new HashMap<>();
    private final Map<String, AnimationJoueur> otherPlayerAnimations = new HashMap<>();
    private final Map<String, Label> otherPlayerLabels = new HashMap<>();
    private final Map<String, ImageView> activeBombViews = new HashMap<>();
    @FXML private Button btnRetourMenus;
    private boolean spectating = false;
    private boolean returningToMenu = false;

    /**
     * Initialise la vue online et force une courte resynchronisation de la position
     * locale juste après le spawn.
     */
    @Override
    public void initialize() {
        // Initialise la base (map, joueur local, chat, timers).
        super.initialize();

        // Envoie plusieurs positions au démarrage pour éviter un décalage visuel.
        Timeline syncSpawnTimeline = new Timeline(
                new KeyFrame(Duration.millis(0), e -> envoyerPositionCourante()),
                new KeyFrame(Duration.millis(300), e -> envoyerPositionCourante()),
                new KeyFrame(Duration.millis(800), e -> envoyerPositionCourante())
        );
        syncSpawnTimeline.setCycleCount(1);
        syncSpawnTimeline.play();

        // Le plateau garde le focus clavier pour les déplacements et la pose de bombe.
        Platform.runLater(() -> {
            if (getPlateauGrid() != null) {
                getPlateauGrid().requestFocus();
            }
        });
    }

    @Override
    protected void onLocalPlayerDeathSequenceFinished() {
        clearDeathOverlay();
        enableSpectatorMode();
    }

    @Override
    protected double getDeathTransitionHoldDurationSeconds() {
        return 0.9;
    }

    @Override
    protected boolean shouldShowLoseScreenAfterDeathAnimation() {
        return true;
    }

    private void enableSpectatorMode() {
        if (spectating) {
            return;
        }
        // Le joueur local ne contrôle plus son perso mais peut suivre la partie.
        spectating = true;

        if (btnRetourMenus != null) {
            // Rend le bouton retour visible uniquement après l'élimination.
            btnRetourMenus.setVisible(true);
            btnRetourMenus.setManaged(true);
            btnRetourMenus.toFront();
        }
    }

    @FXML
    private void retourAuxMenus() {
        if (returningToMenu) {
            return;
        }
        // Évite les doubles clics qui enverraient plusieurs messages de sortie.
        returningToMenu = true;

        String pseudo = PlayerConfig.getInstance().getPseudo();
        NetworkManager.getInstance().send(new PlayerLeaveMessage(pseudo));
        changerDeScene("/iut/clientside/lobbyView.fxml");
    }

    private void changerDeScene(String fxmlPath) {
        try {
            // Important: on retire l'observateur avant de quitter la vue online.
            NetworkManager.getInstance().removeObserver(this);
            Stage stage = (Stage) getPlateauGrid().getScene().getWindow();
            double targetWidth = Math.max(stage.getWidth(), 1280);
            double targetHeight = Math.max(stage.getHeight(), 720);
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Scene scene = new Scene(loader.load(), targetWidth, targetHeight);
            stage.setScene(scene);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    protected boolean useBreakableWalls() {
        return OnlineGameConfig.getInstance().isWithBreakableWalls();
    }

    @Override
    protected Long getForcedMapSeed() {
        return OnlineGameConfig.getInstance().getMapSeed();
    }

    @Override
    protected int[] getConfiguredSpawnCell() {
        int spawnX = OnlineGameConfig.getInstance().getSpawnCellX();
        int spawnY = OnlineGameConfig.getInstance().getSpawnCellY();
        if (spawnX <= 0 || spawnY <= 0) {
            return null;
        }
        return new int[] {spawnX, spawnY};
    }

    @Override
    protected void onBombPlaced(String playerId, int bombX, int bombY) {
        NetworkManager.getInstance().send(new BombPlacedMessage(playerId, bombX, bombY));
    }

    @Override
    protected void onPlayerMove(String playerId, int pixelX, int pixelY, Direction direction) {
        if (spectating) {
            // En mode spectateur, on n'envoie plus de commandes de déplacement.
            return;
        }

        int spriteId;
        try {
            spriteId = Integer.parseInt(PlayerConfig.getInstance().getSelectedSprite());
        } catch (NumberFormatException e) {
            spriteId = 0;
        }

        NetworkManager.getInstance().send(new MoveMessage(playerId, pixelX, pixelY, direction, spriteId));
    }


    /**
     * Point d'entrée de tous les messages réseau reçus côté client online.
     *
     * <p>Le parent traite d'abord les éléments communs (notamment le chat),
     * puis ce contrôleur applique la logique spécifique au multijoueur.</p>
     */
    @Override
    public void onMessageReceived(Message message) {
        // Le parent traite les événements communs (chat, comportements de base).
        super.onMessageReceived(message);

        // La vue online gère ensuite les événements réseau spécifiques.
        Platform.runLater(() -> {
            switch (message.getType()) {
                case MOVE -> handleRemoteMove((MoveMessage) message);

                case BOMB_PLACED -> {
                    if (message instanceof BombPlacedMessage bombPlacedMsg) {
                        handleRemoteBombPlaced(bombPlacedMsg);
                    }
                }

                case BOMB_EXPLODED -> {
                    if (message instanceof BombExplodedMessage bombMsg) {
                        removeBombView(bombMsg.getX(), bombMsg.getY());
                        applyBombExplosionState(bombMsg);
                        handleRemoteDeaths(bombMsg.getDeadPlayerIds());
                    }
                }

                case POWERUP_SPAWNED -> {
                    if (message instanceof PowerUpSpawnedMessage spawnedMsg) {
                        handlePowerUpSpawned(spawnedMsg);
                    }
                }

                case POWERUP_COLLECTED -> {
                    if (message instanceof PowerUpCollectedMessage collectedMsg) {
                        handlePowerUpCollected(collectedMsg);
                    }
                }

                case GAME_END -> {
                    if (message instanceof GameEndMessage endMsg) {
                        handleGameEnd(endMsg);
                    }
                }

                case PLAYER_LEAVE -> {
                    if (message instanceof PlayerLeaveMessage leaveMsg) {
                        removeRemotePlayer(leaveMsg.getPlayerId());
                    }
                }

                default -> {
                }
            }
        });
    }

    /**
     * Met à jour (ou crée) le rendu d'un joueur distant après un message de déplacement.
     */
    private void handleRemoteMove(MoveMessage msg) {
        String myId = PlayerConfig.getInstance().getPseudo();

        if (msg.getPlayerId().equals(myId)) {
            // Les mouvements locaux sont déjà rendus par le contrôleur de base.
            return;
        }

        ImageView remoteView = otherPlayerViews.get(msg.getPlayerId());
        AnimationJoueur remoteAnim = otherPlayerAnimations.get(msg.getPlayerId());
        Label remoteLabel = otherPlayerLabels.get(msg.getPlayerId());

        if (remoteView == null) {
            // Première apparition du joueur distant: crée sprite, animation et pseudo.
            remoteView = new ImageView();
            remoteView.setManaged(false);
            remoteView.setFitWidth(getTileSize());
            remoteView.setFitHeight(getTileSize());

            remoteAnim = new AnimationJoueur(remoteView, msg.getSpriteId());
            remoteLabel = createPlayerNameLabel(msg.getPlayerId());

            getPlateauGrid().getChildren().add(remoteView);
            getPlateauGrid().getChildren().add(remoteLabel);

            otherPlayerViews.put(msg.getPlayerId(), remoteView);
            otherPlayerAnimations.put(msg.getPlayerId(), remoteAnim);
            otherPlayerLabels.put(msg.getPlayerId(), remoteLabel);
        }

        placerSprite(remoteView, msg.getX(), msg.getY());
        placerPseudo(remoteLabel, msg.getX(), msg.getY());

        String animationKey = switch (msg.getDirection()) {
            case NORTH -> "N";
            case SOUTH -> "S";
            case EAST -> "E";
            case WEST -> "W";
        };

        remoteAnim.changerEtat(animationKey);
    }

    private void removeRemotePlayer(String playerId) {
        // Nettoie complètement les vues JavaFX liées à un joueur sortant.
        ImageView view = otherPlayerViews.remove(playerId);
        Label label = otherPlayerLabels.remove(playerId);
        otherPlayerAnimations.remove(playerId);

        if (view != null) {
            getPlateauGrid().getChildren().remove(view);
        }

        if (label != null) {
            getPlateauGrid().getChildren().remove(label);
        }
    }

    @Override
    protected boolean isServerAuthoritativeBombs() {
        return true;
    }

    private String bombKey(int x, int y) {
        return x + ":" + y;
    }

    /**
     * Affiche une bombe posée par un joueur distant.
     */
    private void handleRemoteBombPlaced(BombPlacedMessage msg) {
        if (spectating && msg.getPlayerId().equals(PlayerConfig.getInstance().getPseudo())) {
            // Le joueur local éliminé n'a pas besoin de réafficher sa propre bombe.
            return;
        }

        String key = bombKey(msg.getX(), msg.getY());

        if (activeBombViews.containsKey(key)) {
            // Ignore les doublons réseau éventuels.
            return;
        }

        ImageView bombView = new ImageView();
        bombView.setFitWidth(getTileSize());
        bombView.setFitHeight(getTileSize());

        getPlateauGrid().add(bombView, msg.getX(), msg.getY());
        bombView.toFront();

        AnimationClient anim = new AnimationClient(
                bombView,
                "/iut/clientside/output/bomb/",
                "B2_",
                11
        );
        anim.play();

        activeBombViews.put(key, bombView);
    }

    /**
     * Supprime la vue d'une bombe distante après explosion.
     */
    private void removeBombView(int x, int y) {
        String key = bombKey(x, y);
        ImageView bombView = activeBombViews.remove(key);

        if (bombView != null) {
            getPlateauGrid().getChildren().remove(bombView);
        }
    }

    /**
     * Joue l'animation de mort des joueurs distants impactés par une explosion.
     */
    private void handleRemoteDeaths(List<String> deadPlayerIds) {
        String myId = PlayerConfig.getInstance().getPseudo();

        for (String deadId : deadPlayerIds) {
            if (deadId.equals(myId)) {
                continue;
            }

            AnimationJoueur remoteAnim = otherPlayerAnimations.get(deadId);

            if (remoteAnim != null) {
                remoteAnim.jouerAnimationMort(() -> {
                    // On laisse le corps affiché, on ne supprime pas le joueur ici
                });
            }
        }
    }

    /**
     * Bascule vers l'écran de fin en fonction du gagnant annoncé par le serveur.
     */
    private void handleGameEnd(GameEndMessage msg) {
        String myId = PlayerConfig.getInstance().getPseudo();

        if (msg.getWinnerId() != null && msg.getWinnerId().equals(myId)) {
            afficherEcranVictoire();
        } else {
            afficherEcranDefaite();
        }
    }
}
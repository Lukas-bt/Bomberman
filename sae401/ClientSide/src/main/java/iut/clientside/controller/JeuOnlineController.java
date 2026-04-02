package iut.clientside.controller;

import iut.Direction;
import iut.clientside.model.PlayerConfig;
import iut.clientside.model.OnlineGameConfig;
import iut.messages.GameEndMessage;
import iut.messages.PowerUpCollectedMessage;
import iut.messages.PowerUpSpawnedMessage;
import iut.clientside.network.NetworkManager;
import iut.clientside.network.NetworkObserver;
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

public class JeuOnlineController extends JeuController implements NetworkObserver {

    private final Map<String, ImageView> otherPlayerViews = new HashMap<>();
    private final Map<String, AnimationJoueur> otherPlayerAnimations = new HashMap<>();
    private final Map<String, Label> otherPlayerLabels = new HashMap<>();
    private final Map<String, ImageView> activeBombViews = new HashMap<>();
    @FXML private Button btnRetourMenus;
    private boolean spectating = false;
    private boolean returningToMenu = false;

    @Override
    public void initialize() {
        super.initialize();
        NetworkManager.getInstance().addObserver(this);

        if (btnRetourMenus != null) {
            btnRetourMenus.setVisible(false);
            btnRetourMenus.setManaged(false);
        }

        Timeline syncSpawnTimeline = new Timeline(
                new KeyFrame(Duration.millis(0), e -> envoyerPositionCourante()),
                new KeyFrame(Duration.millis(300), e -> envoyerPositionCourante()),
                new KeyFrame(Duration.millis(800), e -> envoyerPositionCourante())
        );
        syncSpawnTimeline.setCycleCount(1);
        syncSpawnTimeline.play();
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
        spectating = true;

        if (btnRetourMenus != null) {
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
        returningToMenu = true;

        String pseudo = PlayerConfig.getInstance().getPseudo();
        NetworkManager.getInstance().send(new PlayerLeaveMessage(pseudo));
        changerDeScene("/iut/clientside/lobbyView.fxml");
    }

    private void changerDeScene(String fxmlPath) {
        try {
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


    @Override
    public void onMessageReceived(Message message) {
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
                        SoundEffectManager.playBombExplosion();
                        removeBombView(bombMsg.getX(), bombMsg.getY());
                        applyBombExplosionState(bombMsg);
                        handleRemoteDeaths(bombMsg.getDeadPlayerIds());
                    }
                }

                case POWERUP_SPAWNED -> {
                    if (message instanceof PowerUpSpawnedMessage spawnMsg) {
                        handlePowerUpSpawned(spawnMsg);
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

    private void handleRemoteMove(MoveMessage msg) {
        String myId = PlayerConfig.getInstance().getPseudo();

        if (msg.getPlayerId().equals(myId)) {
            return;
        }

        ImageView remoteView = otherPlayerViews.get(msg.getPlayerId());
        AnimationJoueur remoteAnim = otherPlayerAnimations.get(msg.getPlayerId());
        Label remoteLabel = otherPlayerLabels.get(msg.getPlayerId());

        if (remoteView == null) {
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

    private void handleRemoteBombPlaced(BombPlacedMessage msg) {
        if (spectating && msg.getPlayerId().equals(PlayerConfig.getInstance().getPseudo())) {
            return;
        }

        String key = bombKey(msg.getX(), msg.getY());

        if (activeBombViews.containsKey(key)) {
            return;
        }
        
        SoundEffectManager.playBombPlaced();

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

    private void removeBombView(int x, int y) {
        String key = bombKey(x, y);
        ImageView bombView = activeBombViews.remove(key);

        if (bombView != null) {
            getPlateauGrid().getChildren().remove(bombView);
        }
    }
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

    @Override
    protected void lancerSequenceVictoire() {
        if (movementTimer != null) {
            movementTimer.stop();
        }
        if (chrono != null) {
            chrono.stop();
        }

        try {
            javafx.stage.Stage stage = (javafx.stage.Stage) getPlateauGrid().getScene().getWindow();
            double targetWidth = Math.max(stage.getWidth(), 1280);
            double targetHeight = Math.max(stage.getHeight(), 720);
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/iut/clientside/endGameView.fxml"));
            javafx.scene.Parent root = loader.load();
            iut.clientside.controller.EndGameController controller = loader.getController();
            if (controller != null) {
                // On peut modifier le message pour refléter la victoire en multijoueur
                controller.setEndGameMessage("Vous avez gagné !");
            }
            javafx.scene.Scene scene = new javafx.scene.Scene(root, targetWidth, targetHeight);
            stage.setScene(scene);
            stage.show();
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

    private void handleGameEnd(GameEndMessage msg) {
        String myId = PlayerConfig.getInstance().getPseudo();

        if (msg.getWinnerId() != null && msg.getWinnerId().equals(myId)) {
            afficherEcranVictoire();
        } else {
            afficherEcranDefaite();
        }
    }
}

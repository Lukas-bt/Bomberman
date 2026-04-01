package iut.clientside.controller;

import iut.Direction;
import iut.clientside.model.PlayerConfig;
import iut.clientside.network.NetworkManager;
import iut.clientside.network.NetworkObserver;
import iut.messages.BombExplodedMessage;
import iut.messages.BombPlacedMessage;
import iut.messages.Message;
import iut.messages.MoveMessage;
import iut.messages.PlayerLeaveMessage;
import javafx.application.Platform;
import javafx.scene.image.ImageView;

import java.util.HashMap;
import java.util.Map;

public class JeuOnlineController extends JeuController implements NetworkObserver {

    private final Map<String, ImageView> otherPlayerViews = new HashMap<>();
    private final Map<String, AnimationJoueur> otherPlayerAnimations = new HashMap<>();

    @Override
    public void initialize() {
        super.initialize();
        NetworkManager.getInstance().addObserver(this);
        envoyerPositionCourante();
    }

    @Override
    protected void onBombPlaced(String playerId, int bombX, int bombY) {
        NetworkManager.getInstance().send(new BombPlacedMessage(playerId, bombX, bombY));
    }

    @Override
    protected void onPlayerMove(String playerId, int pixelX, int pixelY, Direction direction) {
        NetworkManager.getInstance().send(new MoveMessage(playerId, pixelX, pixelY, direction));
    }

    @Override
    public void onMessageReceived(Message message) {
        Platform.runLater(() -> {
            switch (message.getType()) {
                case MOVE -> handleRemoteMove((MoveMessage) message);
                case BOMB_EXPLODED -> {
                    if (message instanceof BombExplodedMessage bombMsg) {
                        applyBombExplosionState(bombMsg);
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

        if (remoteView == null) {
            remoteView = new ImageView();
            remoteView.setFitWidth(getTileSize());
            remoteView.setFitHeight(getTileSize());

            int spriteId = Math.floorMod(msg.getPlayerId().hashCode(), PlayerConfig.NB_CHARACTERS);
            remoteAnim = new AnimationJoueur(remoteView, spriteId);

            getPlateauGrid().add(remoteView, 0, 0);
            remoteView.toFront();

            otherPlayerViews.put(msg.getPlayerId(), remoteView);
            otherPlayerAnimations.put(msg.getPlayerId(), remoteAnim);
        }

        remoteView.setTranslateX(msg.getX());
        remoteView.setTranslateY(msg.getY());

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
        otherPlayerAnimations.remove(playerId);

        if (view != null) {
            getPlateauGrid().getChildren().remove(view);
        }
    }
}
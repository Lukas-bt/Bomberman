package iut.clientside.controller;

import iut.Direction;
import iut.messages.GridPosition;
import iut.clientside.ClientManager;
import iut.clientside.network.NetworkManager;
import iut.clientside.network.NetworkObserver;
import iut.messages.BombExplodedMessage;
import iut.messages.BombPlacedMessage;
import iut.messages.Message;
import iut.messages.MoveMessage;
import javafx.application.Platform;

import java.util.List;

public class JeuOnlineController extends JeuController implements NetworkObserver {

    @Override
    public void initialize() {
        super.initialize();
        NetworkManager.getInstance().addObserver(this);
    }

    @Override
    protected void onBombPlaced(String playerId, int bombX, int bombY) {
        NetworkManager.getInstance().send(new BombPlacedMessage(playerId, bombX, bombY));
    }

    @Override
    protected void onPlayerMove(String playerId, int cellX, int cellY, Direction direction) {
        ClientManager.sendMessage(new MoveMessage(playerId, cellX, cellY, direction));
    }

    @Override
    protected void checkPlayerCollision(List<GridPosition> fireCells) {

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
            }
        });
    }
}

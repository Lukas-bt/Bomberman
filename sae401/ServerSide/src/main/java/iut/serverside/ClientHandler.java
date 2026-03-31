package iut.serverside;


import iut.serverside.dispatcher.MessageDispatcher;
import iut.serverside.lobby.Lobby;
import iut.serverside.lobby.LobbyManager;
import iut.logger.Logger;
import iut.messages.*;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class ClientHandler extends Thread {

    private static int nextClientId = 1;
    private static final Object idLock = new Object();

    private final int clientId;
    private Socket socket;
    private String nickname;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private MessageDispatcher dispatcher = new MessageDispatcher();

    // Le pseudo ou les données du joueur pourront être stockées dans un DTO plus tard
    // private PlayerDTO playerInfo;

    public ClientHandler(Socket socket) {
        synchronized (idLock) {
            this.clientId = nextClientId++;
        }
        this.socket = socket;
        this.nickname = null;
        registerAll();
        Logger.getInstance().info("Serveur", "Client #" + clientId + " créé");
    }

    public int getClientId() {
        return this.clientId;
    }

    public String getNickname() {
        return this.nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
        Logger.getInstance().info("Serveur", "Client #" + clientId + " s'appelle : " + nickname);
    }

    /**
     * Retourne un identifiant pour les logs (ID ou ID + Nickname si disponible)
     */
    private String getLogIdentifier() {
        if (nickname != null && !nickname.isEmpty()) {
            return "#" + clientId + " (" + nickname + ")";
        }
        return "#" + clientId;
    }

    @Override
    public void run() {
        try {
            // Initialisation des flux de données binaires sortants et entrants
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());

            // Send initial lobby list
            sendLobbyList();

            Object receivedMessage;

            // Le rôle est d'attendre et lire les messages jusqu'à la fermeture
            while ((receivedMessage = in.readObject()) != null) {

                if (receivedMessage instanceof Message msg) {
                    dispatcher.dispatch(msg, this);
                }



            }
        } catch (IOException | ClassNotFoundException e) {
            Logger.getInstance().info(getLogIdentifier(),"Client déconnecté ou erreur de flux.");
        } finally {
            disconnect();
        }
    }

    // ========================
    // Envoi vers client
    // ========================

    public synchronized void send(Object message) {
        try {
            out.writeObject(message);
            out.flush();
        } catch (IOException e) {
            Logger.getInstance().error(getLogIdentifier(),"Erreur lors de l'envoi au client");
        }
    }

    private void sendLobbyList() {
        List<String> lobbyIds = new ArrayList<>();
        List<String> lobbyNames = new ArrayList<>();
        List<Integer> maxPlayers = new ArrayList<>();
        List<Integer> currentPlayers = new ArrayList<>();
        for (Lobby lobby : LobbyManager.getInstance().getAllLobbies()) {
            lobbyIds.add(lobby.getName());
            lobbyNames.add(lobby.getName());
            maxPlayers.add(lobby.getMaxPlayers());
            currentPlayers.add(lobby.getPlayerCount());
        }
        LobbyListMessage msg = new LobbyListMessage(lobbyIds, lobbyNames, maxPlayers, currentPlayers);
        send(msg);
    }

    // ========================
    // Déconnexion
    // ========================

    private void disconnect() {
        try {
            Server.removeClient(this);

            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            Logger.getInstance().error(getLogIdentifier(),"Erreur lors de la fermeture de la socket");
        }
    }

    private void handleChat(ChatMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleMove(MoveMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleBombPlaced(BombPlacedMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleBombExploded(BombExplodedMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleWallDestroyed(WallDestroyedMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handlePlayerJoin(PlayerJoinMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handlePlayerLeave(PlayerLeaveMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handlePlayerDeath(PlayerDeathMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleLobbyCreated(LobbyCreatedMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleLobbyDeleted(LobbyDeletedMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleLobbyList(LobbyListMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleLobbyUpdate(LobbyUpdateMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleGameStart(GameStartMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleGameEnd(GameEndMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handlePlayerReady(PlayerReadyMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handlePlayerUnready(PlayerUnreadyMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleError(ErrorMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }

    private void handleAck(AckMessage msg, ClientHandler client) {
        // TODO : attente que les autres finissent
    }


    private void registerAll() {
        dispatcher.register(MessageType.CHAT, (msg, client) -> handleChat((ChatMessage) msg, client));
        dispatcher.register(MessageType.MOVE, (msg, client) -> handleMove((MoveMessage) msg, client));
        dispatcher.register(MessageType.BOMB_PLACED, (msg, client) -> handleBombPlaced((BombPlacedMessage) msg, client));
        dispatcher.register(MessageType.BOMB_EXPLODED, (msg, client) -> handleBombExploded((BombExplodedMessage) msg, client));
        dispatcher.register(MessageType.WALL_DESTROYED, (msg, client) -> handleWallDestroyed((WallDestroyedMessage) msg, client));
        dispatcher.register(MessageType.PLAYER_JOIN, (msg, client) -> handlePlayerJoin((PlayerJoinMessage) msg, client));
        dispatcher.register(MessageType.PLAYER_LEAVE, (msg, client) -> handlePlayerLeave((PlayerLeaveMessage) msg, client));
        dispatcher.register(MessageType.PLAYER_DEATH, (msg, client) -> handlePlayerDeath((PlayerDeathMessage) msg, client));
        dispatcher.register(MessageType.LOBBY_CREATED, (msg, client) -> handleLobbyCreated((LobbyCreatedMessage) msg, client));
        dispatcher.register(MessageType.LOBBY_DELETED, (msg, client) -> handleLobbyDeleted((LobbyDeletedMessage) msg, client));
        dispatcher.register(MessageType.LOBBY_LIST, (msg, client) -> handleLobbyList((LobbyListMessage) msg, client));
        dispatcher.register(MessageType.LOBBY_UPDATE, (msg, client) -> handleLobbyUpdate((LobbyUpdateMessage) msg, client));
        dispatcher.register(MessageType.GAME_START, (msg, client) -> handleGameStart((GameStartMessage) msg, client));
        dispatcher.register(MessageType.GAME_END, (msg, client) -> handleGameEnd((GameEndMessage) msg, client));
        dispatcher.register(MessageType.PLAYER_READY, (msg, client) -> handlePlayerReady((PlayerReadyMessage) msg, client));
        dispatcher.register(MessageType.PLAYER_UNREADY, (msg, client) -> handlePlayerUnready((PlayerUnreadyMessage) msg, client));
        dispatcher.register(MessageType.ERROR, (msg, client) -> handleError((ErrorMessage) msg, client));
        dispatcher.register(MessageType.ACK, (msg, client) -> handleAck((AckMessage) msg, client));

    }

}
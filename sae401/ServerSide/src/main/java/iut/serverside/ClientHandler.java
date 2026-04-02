package iut.serverside;


import iut.Cell;
import iut.Entites.Bomb;
import iut.serverside.dispatcher.MessageDispatcher;
import iut.serverside.lobby.Lobby;
import iut.serverside.lobby.LobbyManager;
import iut.logger.Logger;
import iut.messages.*;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class ClientHandler extends Thread {

    private static int nextClientId = 1;
    private static final Object idLock = new Object();
    private Player serverPlayer;

    private Lobby currentLobby; // Pour savoir dans quel salon ce joueur se trouve

    public Lobby getCurrentLobby() { return currentLobby; }

    private final int clientId;
    private Socket socket;
    private String nickname;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private MessageDispatcher dispatcher = new MessageDispatcher();

    // Le pseudo ou les données du joueur pourront être stockées dans un DTO plus tard
    // private PlayerDTO playerInfo;

    public Player getServerPlayer() {
        return serverPlayer;
    }

    public void setServerPlayer(Player serverPlayer) {
        this.serverPlayer = serverPlayer;
    }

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
        List<String> statuses = new ArrayList<>(); // <-- NOUVEAU

        for (Lobby lobby : LobbyManager.getInstance().getAllLobbies()) {
            lobbyIds.add(lobby.getName());
            lobbyNames.add(lobby.getName());
            maxPlayers.add(lobby.getMaxPlayers());
            currentPlayers.add(lobby.getPlayerCount());
            statuses.add(lobby.getStatus()); // <-- On récupère l'état calculé
        }

        // On envoie le message mis à jour (pense aussi à modifier Server.broadcastLobbyList de la même façon !)
        LobbyListMessage msg = new LobbyListMessage(lobbyIds, lobbyNames, maxPlayers, currentPlayers, statuses);
        send(msg);
    }

    // ========================
    // Déconnexion
    // ========================

    private void disconnect() {
        try {
            Lobby lobby = LobbyManager.getInstance().getLobbyByClient(this);
            if (lobby != null) {
                lobby.leave(this);
                lobby.broadcast(new PlayerLeaveMessage(getLogIdentifier()));
                broadcastLobbyUpdate(lobby);
            }

            Server.removeClient(this);

            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            Logger.getInstance().error(getLogIdentifier(),"Erreur lors de la fermeture de la socket");
        }
    }

    private void broadcastLobbyUpdate(Lobby lobby) {
        List<String> nomDesJoueurs = lobby.getFormattedPlayerList();

        LobbyUpdateMessage updateMsg = new LobbyUpdateMessage(lobby.getName(), nomDesJoueurs, lobby.getMaxPlayers());

        synchronized (Server.getClientsConnectes()) {
            for (ClientHandler c : Server.getClientsConnectes()) {
                if (c.getCurrentLobby() == lobby) {
                    c.send(updateMsg);
                }
            }
        }
    }

    private void handleChat(ChatMessage msg, ClientHandler client) {
        if (client.currentLobby != null) {
            // On recrée le message en remplaçant l'ID par le vrai pseudo du joueur
            ChatMessage chatAEnvoyer = new ChatMessage(client.getNickname(), msg.getContent());

            // On l'envoie UNIQUEMENT aux joueurs qui sont dans le même salon
            synchronized (Server.getClientsConnectes()) {
                for (ClientHandler autreClient : Server.getClientsConnectes()) {
                    if (autreClient.getCurrentLobby() == client.currentLobby) {
                        autreClient.send(chatAEnvoyer);
                    }
                }
            }
        }
    }

    private void handleMove(MoveMessage msg, ClientHandler client) {
        Lobby lobby = LobbyManager.getInstance().getLobbyByClient(client);
        if (lobby == null || lobby.getGame() == null) {
            return;
        }

        Player serverPlayer = client.getServerPlayer();
        if (serverPlayer == null) {
            return;
        }

        if (serverPlayer.getState() == PlayerState.DEAD || serverPlayer.getState() == PlayerState.DYING) {
            return;
        }

        serverPlayer.setPosX(msg.getX());
        serverPlayer.setPosY(msg.getY());

        switch (msg.getDirection()) {
            case NORTH -> serverPlayer.setDirection("N");
            case SOUTH -> serverPlayer.setDirection("S");
            case EAST -> serverPlayer.setDirection("E");
            case WEST -> serverPlayer.setDirection("W");
        }

        serverPlayer.setState(PlayerState.STOPPED);

        lobby.broadcast(msg);
        System.out.println("MOVE IGNORE pour " + serverPlayer.getName() + " state=" + serverPlayer.getState() + " hp=" + serverPlayer.getHealth());
    }

    private void handleBombPlaced(BombPlacedMessage msg, ClientHandler client) {
        Lobby lobby = LobbyManager.getInstance().getLobbyByClient(client);
        if (lobby == null || lobby.getGame() == null) {
            return;
        }

        Player serverPlayer = client.getServerPlayer();
        if (serverPlayer == null || serverPlayer.getState() == PlayerState.DEAD || serverPlayer.getState() == PlayerState.DYING) {
            return;
        }

        Bomb bomb = serverPlayer.putBomb();
        if (bomb == null) {
            return;
        }

        lobby.getGame().addBomb(bomb);

        int[] gridCoordinates = serverPlayer.getMap().getCoordonatesByPixel(
                bomb.getPosX() + Cell.length / 2.0,
                bomb.getPosY() + Cell.width / 2.0
        );

        lobby.broadcast(new BombPlacedMessage(serverPlayer.getName(), gridCoordinates[0], gridCoordinates[1]));
    }

    private void handleBombExploded(BombExplodedMessage msg, ClientHandler client) {
        Logger.getInstance().warn(getLogIdentifier(),"Message BOMB_EXPLODED ignoré (événement serveur uniquement)");
    }

    private void handleWallDestroyed(WallDestroyedMessage msg, ClientHandler client) {
        Logger.getInstance().warn(getLogIdentifier(),"Message WALL_DESTROYED ignoré (événement serveur uniquement)");
    }

    private void handlePlayerJoin(PlayerJoinMessage msg, ClientHandler client) {
        String lobbyName = msg.getPlayerId(); // On récupère le nom du salon (notre petite astuce !)
        String playerName = msg.getPlayerName();

        client.setNickname(playerName); // On met à jour le pseudo du joueur sur le serveur

        Lobby lobby = Server.getLobbyManager().getLobbyByName(lobbyName);
        if (lobby != null && lobby.join(client)) {
            client.currentLobby = lobby; // Le joueur est officiellement dans le salon
            Logger.getInstance().info(getLogIdentifier(), "A rejoint le salon : " + lobbyName);

            // 1. On met à jour les chiffres du menu principal pour tout le monde
            Server.broadcastLobbyList();
            // 2. On rafraîchit la liste des joueurs DANS la salle d'attente
            broadcastLobbyUpdate(lobby);
        }
    }

    private void handlePlayerLeave(PlayerLeaveMessage msg, ClientHandler client) {
        // 1. On cherche dans quel salon est ce joueur
        Lobby lobby = client.getCurrentLobby();

        if (lobby != null) {
            // 2. On le supprime du salon (c'est ça qui va vider le salon !)
            lobby.leave(client);

            // 3. Il n'a plus de salon attitré
            client.currentLobby = null;

            Logger.getInstance().info(getLogIdentifier(), "A quitté le salon : " + lobby.getName());

            // 4. On rafraîchit la salle d'attente pour ceux qui y sont encore
            broadcastLobbyUpdate(lobby);

            // 5. On renvoie la nouvelle liste à TOUT LE MONDE sur le menu !
            Server.broadcastLobbyList();
        }
    }

    private void handlePlayerDeath(PlayerDeathMessage msg, ClientHandler client) {
        Logger.getInstance().warn(getLogIdentifier(),"Message PLAYER_DEATH ignoré (événement serveur uniquement)");
    }

    private void handleLobbyCreated(LobbyCreatedMessage msg, ClientHandler client) {
        String lobbyName = msg.getLobbyName();
        int maxPlayers = msg.getMaxPlayers(); // Maintenant cette méthode existe !

        // On demande au serveur de créer le salon avec le bon nombre de places
        Lobby newLobby = Server.createLobby(lobbyName, maxPlayers);

        if (newLobby != null) {
            Logger.getInstance().info(getLogIdentifier(), "A créé le salon : " + lobbyName);

            // Le salon est créé, on dit au serveur d'envoyer la nouvelle liste à tout le monde !
            Server.broadcastLobbyList();
        } else {
            Logger.getInstance().info(getLogIdentifier(), "Échec : le salon " + lobbyName + " existe déjà.");
        }
    }

    private void handleLobbyDeleted(LobbyDeletedMessage msg, ClientHandler client) {
        send(new ErrorMessage("LOBBY_DELETE_UNSUPPORTED", "Suppression de lobby non implémentée"));
    }

    private void handleLobbyList(LobbyListMessage msg, ClientHandler client) {
        sendLobbyList();
    }

    private void handleLobbyUpdate(LobbyUpdateMessage msg, ClientHandler client) {
        Lobby lobby = LobbyManager.getInstance().getLobbyByClient(client);
        if (lobby != null) {
            broadcastLobbyUpdate(lobby);
        }
    }

    private void handleGameStart(GameStartMessage msg, ClientHandler client) {
        Logger.getInstance().warn(getLogIdentifier(),"Message GAME_START ignoré (événement serveur uniquement)");
    }

    private void handleGameEnd(GameEndMessage msg, ClientHandler client) {
        Logger.getInstance().warn(getLogIdentifier(),"Message GAME_END ignoré (événement serveur uniquement)");
    }

    private void handlePlayerReady(PlayerReadyMessage msg, ClientHandler client) {
        Lobby lobby = client.getCurrentLobby();
        if (lobby != null) {
            lobby.setPlayerReady(client, true); // On le met prêt
            broadcastLobbyUpdate(lobby);        // On met à jour l'écran de tout le monde !
        }
    }

    private void handlePlayerUnready(PlayerUnreadyMessage msg, ClientHandler client) {
        Lobby lobby = client.getCurrentLobby();
        if (lobby != null) {
            lobby.setPlayerReady(client, false); // On annule le prêt
            broadcastLobbyUpdate(lobby);         // On met à jour l'écran
        }
    }

    private void handleError(ErrorMessage msg, ClientHandler client) {
        Logger.getInstance().error(getLogIdentifier(),"Erreur client: " + msg.getErrorCode() + " - " + msg.getErrorDescription());
    }

    private void handleAck(AckMessage msg, ClientHandler client) {
        Logger.getInstance().info(getLogIdentifier(),"ACK reçu pour message: " + msg.getMessageId());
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
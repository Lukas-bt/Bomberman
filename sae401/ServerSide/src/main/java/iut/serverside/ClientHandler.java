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

/**
 * Gestionnaire de client côté serveur.
 * Représente une connexion avec un client et gère les communications bidirectionnelles.
 * Exécuté dans un thread dédié pour traiter les messages en parallèle.
 */
public class ClientHandler extends Thread {

    private static int nextClientId = 1;
    private static final Object idLock = new Object();
    private Player serverPlayer;

    private Lobby currentLobby;

    /**
     * Retourne le lobby actuel du client.
     * @return Le lobby du client, ou null s'il n'y en a pas
     */
    public Lobby getCurrentLobby() { return currentLobby; }

    private final int clientId;
    private Socket socket;
    private String nickname;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private MessageDispatcher dispatcher = new MessageDispatcher();

    /**
     * Retourne le joueur serveur associé à ce client.
     * @return L'entité joueur côté serveur
     */
    public Player getServerPlayer() {
        return serverPlayer;
    }

    /**
     * Définit le joueur serveur associé à ce client.
     * @param serverPlayer L'entité joueur à associer
     */
    public void setServerPlayer(Player serverPlayer) {
        this.serverPlayer = serverPlayer;
    }

    /**
     * Constructeur du gestionnaire de client.
     * Génère un identifiant unique et initialise les ressources.
     * @param socket La socket de connexion avec le client
     */
    public ClientHandler(Socket socket) {
        synchronized (idLock) {
            this.clientId = nextClientId++;
        }
        this.socket = socket;
        this.nickname = null;
        registerAll();
        Logger.getInstance().info("Serveur", "Client #" + clientId + " créé");
    }

    /**
     * Retourne l'identifiant unique du client.
     * @return L'ID du client
     */
    public int getClientId() {
        return this.clientId;
    }

    /**
     * Retourne le pseudo du client.
     * @return Le pseudo, ou null s'il n'a pas été défini
     */
    public String getNickname() {
        return this.nickname;
    }

    /**
     * Définit le pseudo du client.
     * @param nickname Le nouveau pseudo
     */
    public void setNickname(String nickname) {
        this.nickname = nickname;
        Logger.getInstance().info("Serveur", "Client #" + clientId + " s'appelle : " + nickname);
    }

    /**
     * Retourne un identifiant formaté pour les logs (ID ou ID + Pseudo).
     * @return L'identifiant formaté du client
     */
    private String getLogIdentifier() {
        if (nickname != null && !nickname.isEmpty()) {
            return "#" + clientId + " (" + nickname + ")";
        }
        return "#" + clientId;
    }

    /**
     * Boucle principale du thread client.
     * Attend les messages du client et les dispatche au gestionnaire approprié.
     */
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

    /**
     * Envoie un message au client de manière synchronisée.
     * @param message L'objet à envoyer au client
     */
    public synchronized void send(Object message) {
        try {
            out.writeObject(message);
            out.flush();
        } catch (IOException e) {
            Logger.getInstance().error(getLogIdentifier(),"Erreur lors de l'envoi au client");
        }
    }

    /**
     * Envoie la liste actuelle des lobbies au client.
     * Incluant l'ID, le nom, le nombre max de joueurs et l'état de chaque lobby.
     */
    private void sendLobbyList() {
        List<String> lobbyIds = new ArrayList<>();
        List<String> lobbyNames = new ArrayList<>();
        List<Integer> maxPlayers = new ArrayList<>();
        List<Integer> currentPlayers = new ArrayList<>();
        List<String> statuses = new ArrayList<>();

        for (Lobby lobby : LobbyManager.getInstance().getAllLobbies()) {
            lobbyIds.add(lobby.getName());
            lobbyNames.add(lobby.getName());
            maxPlayers.add(lobby.getMaxPlayers());
            currentPlayers.add(lobby.getPlayerCount());
            statuses.add(lobby.getStatus());
        }

        // On envoie le message mis à jour
        LobbyListMessage msg = new LobbyListMessage(lobbyIds, lobbyNames, maxPlayers, currentPlayers, statuses);
        send(msg);
    }

    /**
     * Gère la déconnexion du client.
     * Retire le client de son lobby et ferme les ressources.
     */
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

    /**
     * Diffuse une mise à jour du lobby à tous les clients dans celui-ci.
     * @param lobby Le lobby dont la liste des joueurs doit être mise à jour
     */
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

    /**
     * Traite un message de chat.
     * Diffuse le message au pseudo du joueur à tous les clients du même lobby.
     * @param msg Le message de chat reçu
     * @param client Le client qui a envoyé le message
     */
    private void handleChat(ChatMessage msg, ClientHandler client) {
        if (client.currentLobby != null) {
            ChatMessage chatAEnvoyer = new ChatMessage(client.getNickname(), msg.getContent());

            // On l'envoie uniquement aux joueurs qui sont dans le même salon
            synchronized (Server.getClientsConnectes()) {
                for (ClientHandler autreClient : Server.getClientsConnectes()) {
                    if (autreClient.getCurrentLobby() == client.currentLobby) {
                        autreClient.send(chatAEnvoyer);
                    }
                }
            }
        }
    }

    /**
     * Traite un mouvement de joueur.
     * Met à jour la position et la direction du joueur, puis diffuse le mouvement aux autres clients.
     * @param msg Le message de mouvement reçu
     * @param client Le client qui a envoyé le mouvement
     */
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

    /**
     * Traite le placement d'une bombe.
     * Ajoute la bombe à la partie et diffuse l'événement aux clients du lobby.
     * @param msg Le message de placement de bombe
     * @param client Le client qui a placé la bombe
     */
    private void handleBombPlaced(BombPlacedMessage msg, ClientHandler client) {
        Lobby lobby = LobbyManager.getInstance().getLobbyByClient(client);
        if (lobby == null || lobby.getGame() == null) {
            return;
        }

        lobby.broadcast(msg);

        int gridX = msg.getX();
        int gridY = msg.getY();

        iut.Map map = lobby.getGame().getMap();

        if (gridY < 0 || gridY >= map.getMap().size()
                || gridX < 0 || gridX >= map.getMap().get(0).size()) {
            return;
        }

        int pixelX = gridX * Cell.length;
        int pixelY = gridY * Cell.width;

        lobby.getGame().addBomb(new Bomb(
                map.getMap().get(gridY).get(gridX),
                1,
                2,
                true,
                pixelX,
                pixelY
        ));
    }

    private void handleBombExploded(BombExplodedMessage msg, ClientHandler client) {
        Logger.getInstance().warn(getLogIdentifier(),"Message BOMB_EXPLODED ignoré (événement serveur uniquement)");
    }

    private void handleWallDestroyed(WallDestroyedMessage msg, ClientHandler client) {
        Logger.getInstance().warn(getLogIdentifier(),"Message WALL_DESTROYED ignoré (événement serveur uniquement)");
    }

    private void handlePlayerJoin(PlayerJoinMessage msg, ClientHandler client) {
        String lobbyName = msg.getPlayerId();
        String playerName = msg.getPlayerName();

        client.setNickname(playerName);

        Lobby lobby = Server.getLobbyManager().getLobbyByName(lobbyName);
        if (lobby != null && lobby.join(client)) {
            client.currentLobby = lobby;
            Logger.getInstance().info(getLogIdentifier(), "A rejoint le salon : " + lobbyName);

            // On met à jour les chiffres du menu principal pour tout le monde
            Server.broadcastLobbyList();
            // On rafraîchit la liste des joueurs DANS la salle d'attente
            broadcastLobbyUpdate(lobby);
        }
    }

    private void handlePlayerLeave(PlayerLeaveMessage msg, ClientHandler client) {
        Lobby lobby = client.getCurrentLobby();

        // Si le joueur était bien dans un salon
        if (lobby != null) {
            lobby.leave(client);
            client.currentLobby = null;

            Logger.getInstance().info(getLogIdentifier(), "A quitté le salon : " + lobby.getName());

            // On prévient ceux qui sont encore dans la salle d'attente (pour faire disparaître son nom)
            broadcastLobbyUpdate(lobby);

            // On renvoie la nouvelle liste globale à tout le monde (pour mettre à jour le nombre de places)
            Server.broadcastLobbyList();
        }
    }

    private void handlePlayerDeath(PlayerDeathMessage msg, ClientHandler client) {
        Logger.getInstance().warn(getLogIdentifier(),"Message PLAYER_DEATH ignoré (événement serveur uniquement)");
    }

    private void handleLobbyCreated(LobbyCreatedMessage msg, ClientHandler client) {
        String lobbyName = msg.getLobbyName();
        int maxPlayers = msg.getMaxPlayers();

        // On demande au serveur de créer le salon avec le bon nombre de places
        Lobby newLobby = Server.createLobby(lobbyName, maxPlayers);

        if (newLobby != null) {
            Logger.getInstance().info(getLogIdentifier(), "A créé le salon : " + lobbyName);

            // Le salon est créé, on dit au serveur d'envoyer la nouvelle liste à tout le monde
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
            lobby.setPlayerReady(client, true);
            broadcastLobbyUpdate(lobby);
        }
    }

    private void handlePlayerUnready(PlayerUnreadyMessage msg, ClientHandler client) {
        Lobby lobby = client.getCurrentLobby();
        if (lobby != null) {
            lobby.setPlayerReady(client, false);
            broadcastLobbyUpdate(lobby);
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
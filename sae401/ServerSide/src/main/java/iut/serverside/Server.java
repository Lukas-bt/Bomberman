package iut.serverside;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import iut.logger.LogLevel;
import iut.logger.Logger;
import iut.messages.LobbyListMessage;
import iut.serverside.lobby.Lobby;
import iut.serverside.lobby.LobbyManager;

/**
 * Classe principale du serveur Bomberman.
 * Gère l'acceptation des connexions clientes et la gestion globale des lobbies.
 * Écoute sur le port 3003 et crée un thread dédié pour chaque client connecté.
 */
public class Server {
    private static final int PORT = 3003;

    // Collection Thread-Safe des clients connectés au serveur
    private static final List<ClientHandler> clientsConnectes =
            Collections.synchronizedList(new ArrayList<>());

    // Manager des lobbies pour créer et gérer plusieurs lobbies
    private static final LobbyManager lobbyManager = LobbyManager.getInstance();

    /**
     * Point d'entrée du serveur.
     * Initialise le ServerSocket et accepte les connexions entrantes en continu.
     * @param args Arguments non utilisés
     */
    public static void main(String[] args) {

        Logger.getInstance().log(LogLevel.INFO,"Serveur","Démarrage du serveur...");
        System.out.println("Serveur Bomberman en écoute sur le port " + PORT);

        // Création du Thread principal écoutant les demandes de connexion
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            while (true) {
                // Attente bloquante d'une nouvelle connexion
                Socket socket = serverSocket.accept();

                Logger.getInstance().info("Serveur","Nouvelle connexion : " + socket.getInetAddress());

                // Création et lancement du thread dédié au client
                ClientHandler handler = new ClientHandler(socket);
                clientsConnectes.add(handler);
                handler.start(); //
            }

        } catch (IOException e) {
            Logger.getInstance().error("Serveur","Erreur critique sur le ServerSocket");
            e.printStackTrace();
        } finally {
            System.out.println("Arrêt du serveur.");
        }
    }

    /**
     * Supprime un client de la liste des clients connectés.
     * @param client Le client à déconnecter
     */
    public static void removeClient(ClientHandler client) {
        clientsConnectes.remove(client);
        String logMsg = "Client #" + client.getClientId();
        if (client.getNickname() != null && !client.getNickname().isEmpty()) {
            logMsg += " (" + client.getNickname() + ")";
        }
        logMsg += " déconnecté";
        Logger.getInstance().info("Serveur", logMsg);
    }

    /**
     * Récupère le LobbyManager pour gérer les lobbies
     * @return L'instance du LobbyManager
     */
    public static LobbyManager getLobbyManager() {
        return lobbyManager;
    }

    /**
     * Crée un nouveau lobby
     * @param name Le nom du lobby
     * @param maxPlayers Le nombre maximum de joueurs
     * @return Le lobby créé ou null s'il existe déjà
     */
    public static Lobby createLobby(String name, int maxPlayers) {
        return lobbyManager.createLobby(name, maxPlayers);
    }

    /**
     * Récupère un lobby disponible pour que le joueur puisse se joindre
     * Crée automatiquement un nouveau lobby si aucun n'est disponible
     * @return Un lobby où le joueur peut se joindre
     */
    public static Lobby getOrCreateAvailableLobby() {
        return lobbyManager.findOrCreateAvailableLobby();
    }

    /**
     * Récupère la liste de tous les lobbies actifs
     * @return La liste de tous les lobbies
     */
    public static List<Lobby> getAllLobbies() {
        return lobbyManager.getAllLobbies();
    }

    /**
     * Envoie la liste à jour de tous les salons à tous les clients connectés.
     */
    public static void broadcastLobbyList() {
        List<String> lobbyIds = new ArrayList<>();
        List<String> lobbyNames = new ArrayList<>();
        List<Integer> maxPlayers = new ArrayList<>();
        List<Integer> currentPlayers = new ArrayList<>();
        List<String> statuses = new ArrayList<>();

        // On récupère la liste à jour
        for (Lobby lobby : getAllLobbies()) {
            lobbyIds.add(lobby.getName());
            lobbyNames.add(lobby.getName());
            maxPlayers.add(lobby.getMaxPlayers());
            currentPlayers.add(lobby.getPlayerCount());
            statuses.add(lobby.getStatus());
        }

        LobbyListMessage msg = new LobbyListMessage(lobbyIds, lobbyNames, maxPlayers, currentPlayers, statuses);

        // On envoie le message à absolument tout le monde
        synchronized (clientsConnectes) {
            for (ClientHandler client : clientsConnectes) {
                client.send(msg);
            }
        }
    }

    public static List<ClientHandler> getClientsConnectes() {
        return clientsConnectes;
    }
}
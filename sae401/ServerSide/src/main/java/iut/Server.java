package iut;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import iut.lobby.Lobby;
import iut.lobby.LobbyManager;
import iut.logger.LogLevel;
import iut.logger.Logger;

public class Server {
    private static final int PORT = 3003;

    // Collection Thread-Safe des clients connectés au serveur
    private static final List<ClientHandler> clientsConnectes =
            Collections.synchronizedList(new ArrayList<>());

    // Manager des lobbies pour créer et gérer plusieurs lobbies
    private static final LobbyManager lobbyManager = LobbyManager.getInstance();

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
                clientsConnectes.add(handler); // Ajout à la liste globale
                handler.start(); //
            }

        } catch (IOException e) {
            Logger.getInstance().error("Serveur","Erreur critique sur le ServerSocket");
            e.printStackTrace();
        } finally {
            System.out.println("Arrêt du serveur.");
        }
    }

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
}
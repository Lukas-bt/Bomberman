package iut;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import iut.logger.LogLevel;
import iut.logger.Logger;

public class Server {
    private static final int PORT = 3003;

    // Collection Thread-Safe des clients connectés au serveur
    private static final List<ClientHandler> clientsConnectes =
            Collections.synchronizedList(new ArrayList<>());

    // TODO: Ajouter plus tard une collection pour gérer les Lobbys actifs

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
        Logger.getInstance().info("Serveur", client.getNickname() + " déconnecté");
    }
}
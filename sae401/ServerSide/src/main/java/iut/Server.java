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
        Logger.getInstance().info("Serveur", "Client déconnecté.");
    }


    private static class ClientHandler extends Thread {

        private Socket socket;
        private String nickname = "test";
        private ObjectInputStream in;
        private ObjectOutputStream out;

        // Le pseudo ou les données du joueur pourront être stockées dans un DTO plus tard
        // private PlayerDTO playerInfo;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                // Initialisation des flux de données binaires sortants et entrants
                out = new ObjectOutputStream(socket.getOutputStream());
                in = new ObjectInputStream(socket.getInputStream());

                Object receivedMessage;

                // Le rôle est d'attendre et lire les messages jusqu'à la fermeture
                while ((receivedMessage = in.readObject()) != null) {

                    // TODO: Tâche à faire dès que l'on reçoit un message

                }
            } catch (IOException | ClassNotFoundException e) {
                Logger.getInstance().info(nickname,"Client déconnecté ou erreur de flux.");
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
                Logger.getInstance().error(nickname,"Erreur lors de l'envoi au client");
            }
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
                Logger.getInstance().error(nickname,"Erreur lors de la fermeture de la socket");
            }
        }
    }
}
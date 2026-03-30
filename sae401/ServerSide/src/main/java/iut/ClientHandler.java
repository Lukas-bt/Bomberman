package iut;

import iut.Server;
import iut.logger.Logger;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ClientHandler extends Thread {

    private Socket socket;
    private String nickname = "test";
    private ObjectInputStream in;
    private ObjectOutputStream out;

    // Le pseudo ou les données du joueur pourront être stockées dans un DTO plus tard
    // private PlayerDTO playerInfo;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    public String getNickname() {
        return this.nickname;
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
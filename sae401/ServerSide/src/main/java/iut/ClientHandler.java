package iut;

import iut.logger.Logger;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ClientHandler extends Thread {

    private Socket socket;
    private ObjectInputStream in;
    private ObjectOutputStream out;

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
                // TODO: C'est ici qu'on appellera le MessageDispatcher (Pattern Command)
            }
        } catch (IOException | ClassNotFoundException e) {
            // Remplacer par System.out.println si la classe Logger n'est pas encore faite par ton collègue
            if(Logger.getInstance() != null) {
                Logger.getInstance().log("Client déconnecté ou erreur de flux.");
            }
        } finally {
            disconnect();
        }
    }

    // ========================
    // Méthodes ajoutées pour le Lobby
    // ========================

    public synchronized void send(Object message) {
        try {
            if (out != null) {
                out.writeObject(message);
                out.flush();
            }
        } catch (IOException e) {
            if(Logger.getInstance() != null) {
                Logger.getInstance().logError("Erreur lors de l'envoi au client", e);
            }
        }
    }

    public String getPlayerName() {
        return "Joueur_" + this.getId(); // En attendant le vrai pseudo du DTO
    }

    // ========================
    // Déconnexion
    // ========================

    private void disconnect() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            if(Logger.getInstance() != null) {
                Logger.getInstance().logError("Erreur lors de la fermeture de la socket", e);
            }
        }
    }
}
package iut.clientside;

import iut.messages.*;
import iut.logger.Logger;
import iut.logger.LogLevel;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;

public class Client extends Thread {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 3003;

    private Socket socket;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private boolean running = true;

    // Callback for handling messages, to be set by controllers
    private MessageHandler messageHandler;

    public interface MessageHandler {
        void handleMessage(Message message);
    }

    public Client(MessageHandler handler) {
        this.messageHandler = handler;
    }

    @Override
    public void run() {
        try {
            socket = new Socket(SERVER_HOST, SERVER_PORT);
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());

            Logger.getInstance().info("Client", "Connecté au serveur");

            Object receivedMessage;
            while (running && (receivedMessage = in.readObject()) != null) {
                if (receivedMessage instanceof Message msg) {
                    if (messageHandler != null) {
                        messageHandler.handleMessage(msg);
                    }
                }
            }
        } catch (SocketException e) {
            // Si running est faux, c'est une déconnexion volontaire, on ignore l'erreur
            if (running) {
                Logger.getInstance().error("Client", "Le serveur s'est déconnecté ou erreur réseau : " + e.getMessage());
                e.printStackTrace();
            }
        } catch (IOException | ClassNotFoundException e) {
            if (running) {
                Logger.getInstance().error("Client", "Erreur de connexion ou de réception");
                e.printStackTrace();
            }
        } finally {
            disconnect();
        }
    }

    public void sendMessage(Message message) {
        try {
            if (out != null) {
                out.writeObject(message);
                out.flush();
            }
        } catch (IOException e) {
            Logger.getInstance().error("Client", "Erreur d'envoi de message");
            e.printStackTrace();
        }
    }

    public void disconnect() {
        // Sécurité pour éviter que le bloc 'finally' ne s'exécute une 2ème fois
        if (!running) return;

        running = false;
        try {
            // Fermer la socket ferme automatiquement les flux in et out qui y sont attachés
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        Logger.getInstance().info("Client", "Déconnecté du serveur");
    }

    public void setMessageHandler(MessageHandler handler) {
        this.messageHandler = handler;
    }
}
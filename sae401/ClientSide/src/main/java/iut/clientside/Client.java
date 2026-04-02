package iut.clientside;

import iut.messages.*;
import iut.logger.Logger;
import iut.logger.LogLevel;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;

/**
 * Gère une connexion réseau TCP orientée objet (Object Streams) via un Thread dédié.
 * Ce client s'active de manière asynchrone, lit en boucle tous les messages entrants du serveur
 * et les redirige vers un gestionnaire sous forme de callback (MessageHandler).
 *
 * <p><strong>Note :</strong> Cette classe représente une ancienne architecture ou une implémentation alternative.
 * Le système moderne du jeu repose principalement sur {@link iut.clientside.network.NetworkManager}.
 * Certains anciens écrans ou tests peuvent s'attendre à cette classe.</p>
 */
public class Client extends Thread {
    /** L'adresse IP de l'hôte (le serveur). */
    private static final String SERVER_HOST = "localhost";
    
    /** Le port utilisé par le serveur TCP. */
    private static final int SERVER_PORT = 3003;

    private Socket socket;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    
    /** État interne d'activité de la boucle réseau. */
    private boolean running = true;

    /** Callback appelé lors de la réception d'un événement réseau provenant du flux. */
    private MessageHandler messageHandler;

    /**
     * Interface fonctionnelle de traitement des messages, destinée à être implémentée
     * par des contrôleurs.
     */
    public interface MessageHandler {
        /**
         * Action exécutée à l'arrivée d'un message réseau.
         * @param message Le message distribué.
         */
        void handleMessage(Message message);
    }

    /**
     * Initialise un objet Client avec un callback chargé du traitement.
     * @param handler La fonction de rappel exécutant les événements réseaux.
     */
    public Client(MessageHandler handler) {
        this.messageHandler = handler;
    }

    /**
     * Cycle de vie principal du Thread Client.
     * Ouvre une connexion Socket, s'inscrit au flux IO, et lit tous les {@link Message} reçus.
     */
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

    /**
     * Tente de router un nouveau message réseau au serveur, si le flux est prêt.
     * @param message L'objet Message à expédier.
     */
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

    /**
     * Termine la boucle du système (ferme la gestion en arrière-plan et arrête les lectures).
     * S'occupe élégamment de libérer tous les ports occupés.
     */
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

    /**
     * Modifie le gestionnaire gérant les requêtes de messages.
     * @param handler Un nouveau récepteur/callback actif de message.
     */
    public void setMessageHandler(MessageHandler handler) {
        this.messageHandler = handler;
    }
}
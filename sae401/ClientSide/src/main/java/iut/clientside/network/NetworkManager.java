package iut.clientside.network;

import java.net.Socket;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

import iut.messages.Message;

/**
 * Gère la connexion TCP client vers le serveur et la diffusion des messages
 * vers les observateurs de l'interface.
 */
public class NetworkManager {

    private static NetworkManager instance;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private List<NetworkObserver> observers = new ArrayList<>();
    private NetworkManager() {}

    /**
     * Abonne un observateur aux messages entrants.
     */
    public void addObserver(NetworkObserver observer) {
        observers.add(observer);
    }

    /**
     * Retire un observateur de la liste d'abonnement.
     */
    public void removeObserver(NetworkObserver observer) {
        observers.remove(observer);
    }

    /**
     * Notifie tous les observateurs d'un message reçu.
     */
    private void notifyObservers(Message msg) {
        for (NetworkObserver observer : observers) {
            observer.onMessageReceived(msg);
        }
    }



    /**
     * Retourne l'instance unique du gestionnaire réseau.
     */
    public static NetworkManager getInstance() {
        if (instance == null) {
            instance = new NetworkManager();
        }
        return instance;
    }

    /**
     * Ouvre une connexion TCP vers le serveur puis démarre l'écoute asynchrone.
     *
     * @param ip adresse du serveur
     * @param port port d'écoute du serveur
     */
    public void connect(String ip, int port) {
        try {
            socket = new Socket(ip, port);
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());

            // Lancer le thread d'écoute
            new Thread(this::listen).start();

        } catch (IOException e) {
            System.out.println("Erreur de connexion au serveur");
        }
    }

    /**
     * Boucle de réception réseau exécutée dans un thread dédié.
     */
    private void listen() {
        try {
            Object received;
            while ((received = in.readObject()) != null) {
                if (received instanceof Message msg) {
                    notifyObservers(msg);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Connexion perdue : " + e.getMessage());
            e.printStackTrace();

        }
    }

    /**
     * Envoie un message au serveur si la connexion est active.
     *
     * @param msg message à transmettre
     */
    public void send(Message msg) {
        if (out == null) {
            System.out.println("Impossible d'envoyer le message : pas connecté au serveur");
            return;
        }

        try {
            out.writeObject(msg);
            out.flush();
        } catch (IOException e) {
            System.out.println("Erreur d'envoi du message au serveur");
        }
    }
}

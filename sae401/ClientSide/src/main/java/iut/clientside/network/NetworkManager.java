package iut.clientside.network;

import java.net.Socket;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

import iut.messages.Message;

/**
 * Gère la communication réseau (connexion, envois, réceptions) du client avec le serveur.
 * Implémenté selon le pattern Singleton pour assurer qu'une seule et unique connexion
 * réseau est utilisée à travers toute l'application. 
 * Il notifie toutes les vues/contrôleurs abonnés via le pattern Observateur.
 */
public class NetworkManager {

    /** L'instance singleton du gestionnaire réseau. */
    private static NetworkManager instance;
    
    /** Le socket assurant le lien TCP avec le serveur. */
    private Socket socket;
    
    /** Flux d'écriture pour l'envoi d'objets (Message) sur le réseau. */
    private ObjectOutputStream out;
    
    /** Flux de lecture pour la récupération d'objets (Message) via le réseau. */
    private ObjectInputStream in;
    
    /** Liste des abonnés à notifier lors de la réception de messages. */
    private List<NetworkObserver> observers = new ArrayList<>();
    
    /** Constructeur privé (Singleton). */
    private NetworkManager() {}

    /**
     * Permet d'enregistrer un contrôleur / un objet comme écouteur des événements réseau.
     * @param observer L'observateur voulant souscrire aux messages.
     */
    public void addObserver(NetworkObserver observer) {
        observers.add(observer);
    }

    /**
     * Permet de retirer un observateur de la liste pour qu'il cesse de recevoir les messages.
     * @param observer L'observateur à désabonner.
     */
    public void removeObserver(NetworkObserver observer) {
        observers.remove(observer);
    }

    /**
     * Distribue le message intercepté pour chaque observateur enregistré.
     * @param msg Le message réseau reçu du serveur.
     */
    private void notifyObservers(Message msg) {
        for (NetworkObserver observer : observers) {
            observer.onMessageReceived(msg);
        }
    }



    /**
     * Fournit l'accès unique au gestionnaire réseau.
     * @return L'instance unique de {@link NetworkManager}.
     */
    public static NetworkManager getInstance() {
        if (instance == null) {
            instance = new NetworkManager();
        }
        return instance;
    }

    /**
     * Établit la connexion TCP avec le serveur de jeu, initialise les flux de communication
     * et démarre automatiquement le thread d'écoute en parallèle.
     * @param ip L'adresse IP du serveur cible.
     * @param port Le port cible sur lequel le serveur écoute.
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
     * Fonction exécutée en tâche de fond (Thread) chargée d'observer activement la socket
     * et de distribuer les objets Messages entrants aux observateurs inscrits.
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
     * Envoie un message au serveur à travers le flux défini.
     * @param msg Le message encapsulé à transmettre.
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

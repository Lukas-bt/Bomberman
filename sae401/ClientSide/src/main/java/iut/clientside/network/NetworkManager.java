package iut.clientside.network;

import java.net.Socket;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

import iut.messages.Message;

public class NetworkManager {

    private static NetworkManager instance;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private List<NetworkObserver> observers = new ArrayList<>();
    private NetworkManager() {}

    public void addObserver(NetworkObserver observer) {
        observers.add(observer);
    }

    public void removeObserver(NetworkObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers(Message msg) {
        for (NetworkObserver observer : observers) {
            observer.onMessageReceived(msg);
        }
    }



    public static NetworkManager getInstance() {
        if (instance == null) {
            instance = new NetworkManager();
        }
        return instance;
    }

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

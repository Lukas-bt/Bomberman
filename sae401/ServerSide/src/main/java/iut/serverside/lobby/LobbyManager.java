package iut.serverside.lobby;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LobbyManager {
    private static LobbyManager instance;

    private final List<Lobby> lobbies;

    private LobbyManager() {
        lobbies = Collections.synchronizedList(new ArrayList<Lobby>());

        // Création des salons par défaut comme sur la figure du sujet
        lobbies.add(new Lobby("Arena-0", 5));
        lobbies.add(new Lobby("Arena-1", 4));
        lobbies.add(new Lobby("Arena-2", 4));
    }

    public static synchronized LobbyManager getInstance() {
        if (instance == null) {
            instance = new LobbyManager();
        }
        return instance;
    }

    public Lobby getLobbyByName(String name) {
        synchronized (lobbies) {
            for (Lobby lobby : lobbies) {
                if (lobby.getName().equals(name)) {
                    return lobby;
                }
            }
        }
        return null;
    }

    public Lobby createLobby(String name, int maxPlayers) {
        synchronized (lobbies) {
            for (Lobby existingLobby : lobbies) {
                if (existingLobby.getName().equalsIgnoreCase(name)) {
                    System.out.println("Échec : Le salon '" + name + "' existe déjà.");
                    return null;
                }
            }
            Lobby newLobby = new Lobby(name, maxPlayers);
            lobbies.add(newLobby);
            System.out.println("Nouveau salon créé : " + name + " (Max: " + maxPlayers + " joueurs)");

            return newLobby;
        }
    }

    public List<Lobby> getLobbies() {
        return new ArrayList<>(lobbies);
    }

    public Lobby findOrCreateAvailableLobby() {
        return null; // TODO : Implémenter une logique pour trouver un salon disponible ou en créer un nouveau
    }

    public List<Lobby> getAllLobbies() {
        return null; // TODO : Implémenter une logique pour trouver un salon disponible ou en créer un nouveau
    }
}
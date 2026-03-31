package iut.lobby;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LobbyManager {
    private static LobbyManager instance;

    private final List<Lobby> lobbies;
    private int nextLobbyId = 0;
    private static final int MAX_PLAYERS_PER_LOBBY = 4;

    private LobbyManager() {
        lobbies = Collections.synchronizedList(new ArrayList<Lobby>());

        // Création du premier lobby par défaut
        lobbies.add(new Lobby("Arena-0", MAX_PLAYERS_PER_LOBBY));
        nextLobbyId = 1;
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

    /**
     * Trouve un lobby disponible pour joindre (pas plein, pas en cours)
     * Si aucun n'est disponible, en crée un automatiquement
     * @return Un lobby où le joueur peut se joindre
     */
    public synchronized Lobby findOrCreateAvailableLobby() {
        synchronized (lobbies) {
            // Cherche d'abord un lobby disponible
            for (Lobby lobby : lobbies) {
                if (lobby.canJoin()) {
                    System.out.println("Lobby disponible trouvé : " + lobby.getName());
                    return lobby;
                }
            }

            // Aucun lobby disponible, en crée un nouveau
            String newName = "Arena-" + nextLobbyId;
            nextLobbyId++;
            Lobby newLobby = new Lobby(newName, MAX_PLAYERS_PER_LOBBY);
            lobbies.add(newLobby);
            System.out.println("Aucun lobby disponible, création automatique : " + newName);
            return newLobby;
        }
    }

    /**
     * Récupère la liste de tous les lobbies
     * @return Une copie de la liste des lobbies
     */
    public List<Lobby> getAllLobbies() {
        return new ArrayList<>(lobbies);
    }
}
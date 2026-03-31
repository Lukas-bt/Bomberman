package iut.serverside.lobby;


import iut.Game;
import iut.PerfectMapFactory;
import iut.messages.GameStartMessage;
import iut.serverside.ClientHandler;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Lobby {
    private final String name;
    private final int maxPlayers;

    public enum State { PENDING, COUNTDOWN, RUNNING }

    private State currentState = State.PENDING;
    static public final int COUNTDOWN_SECONDS = 5;

    private final List<ClientHandler> players = Collections.synchronizedList(new ArrayList<>());
    private final Map<ClientHandler, Boolean> readyStatus = new ConcurrentHashMap<>();
    private Game game;

    public Lobby(String name, int maxPlayers) {
        this.name = name;
        this.maxPlayers = maxPlayers;
    }

    public Game getGame() {
        return game;
    }

    public synchronized boolean join(ClientHandler player) {
        // Règle du sujet : Interdit de rejoindre un salon plein ou commencé
        if (currentState != State.PENDING || players.size() >= maxPlayers) {
            return false;
        }

        players.add(player);
        readyStatus.put(player, false); // Par défaut, le joueur n'est pas prêt

        System.out.println(player.getNickname() + " a rejoint le lobby " + this.name);
        return true;
    }

    public synchronized void leave(ClientHandler player) {
        players.remove(player);
        readyStatus.remove(player);
        System.out.println(player.getNickname() + " a quitté le lobby " + this.name);

        // Si on perd un joueur pendant le compte à rebours, on annule
        if (currentState == State.COUNTDOWN) {
            cancelCountdown();
        }
    }

    public synchronized void setPlayerReady(ClientHandler player, boolean isReady) {
        if (!players.contains(player)) return;

        readyStatus.put(player, isReady);
        System.out.println(player.getNickname() + " est maintenant " + (isReady ? "Prêt" : "Pas prêt"));

        checkLobbyStart();
    }

    private void checkLobbyStart() {
        // Règle du sujet : Un salon se lance quand il possède au moins deux joueurs...
        if (players.size() < 2) return;

        // ...et que chaque joueur présent aura indiqué être prêt.
        boolean allReady = true;
        for (Boolean ready : readyStatus.values()) {
            if (!ready) {
                allReady = false;
                break;
            }
        }

        if (allReady && currentState == State.PENDING) {
            startCountdown();
        } else if (!allReady && currentState == State.COUNTDOWN) {
            cancelCountdown();
        }
    }

    private void startCountdown() {
        currentState = State.COUNTDOWN;
        System.out.println("Tous les joueurs sont prêts ! Lancement du compte à rebours...");

        new Thread(() -> {
            try {
                // Compte à rebours
                for (int i = COUNTDOWN_SECONDS; i > 0; i--) {
                    // TODO : broadcast le compte à rebours aux clients
                    Thread.sleep(1000);
                }

                // Lancer la partie
                startGame();

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }

    private synchronized void startGame() {
        // Vérifier que personne s'est déconnecté pendant le countdown
        if (currentState != State.COUNTDOWN) return;

        currentState = State.RUNNING;

        // TODO : créer la vraie map via la Fabrique quand elle sera prête
        PerfectMapFactory mf = new PerfectMapFactory();
        iut.Map map = mf.createMap(15, 15);
        game = new Game(map);
        game.setOnBombExploded(this::broadcast);

        // TODO : ajouter les joueurs à la game
        // for (ClientHandler client : players) {
        //     game.addPlayer(new Player(...));
        // }

        // Lancer la boucle de jeu dans un thread dédié (Thread de jeu section 6.3)
        new Thread(() -> game.start()).start();

        // Broadcaster le démarrage aux clients
        broadcast(new GameStartMessage(name));
    }

    private void cancelCountdown() {
        currentState = State.PENDING;
        System.out.println("Un joueur n'est plus prêt, compte à rebours annulé.");
    }

    public void broadcastMessage(ClientHandler sender, String messageContent) {
        // Formatage basique pour ressembler à la figure du sujet
        String formattedMessage = "[" + java.time.LocalTime.now().withNano(0) + "] "
                + sender.getNickname() + " : " + messageContent;

        // Règle d'or : On synchronise la liste pendant l'itération pour éviter les crashs
        synchronized (players) {
            for (ClientHandler player : players) {
                player.send(formattedMessage);
            }
        }

        System.out.println("Chat [" + this.name + "] " + sender.getNickname() + " : " + messageContent);
    }

    public String getName() { return name; }
    public State getCurrentState() { return currentState; }
    public int getPlayerCount() { return players.size(); }
    public int getMaxPlayers() { return maxPlayers; }

    public List<String> getPlayerNicknames() {
        synchronized (players) {
            List<String> nicknames = new ArrayList<>();
            for (ClientHandler player : players) {
                nicknames.add(player.getNickname() == null ? ("client-" + player.getClientId()) : player.getNickname());
            }
            return nicknames;
        }
    }

    /**
     * Vérifie si un joueur peut rejoindre ce lobby
     * @return true si le lobby n'est pas plein et n'a pas commencé
     */
    public synchronized boolean canJoin() {
        return currentState == State.PENDING && players.size() < maxPlayers;
    }

    public boolean hasClient(ClientHandler client) {
        return players.contains(client);
    }

    public void broadcast(Object message) {
        synchronized (players) {
            for (ClientHandler player : players) {
                player.send(message);
            }
        }
    }
}
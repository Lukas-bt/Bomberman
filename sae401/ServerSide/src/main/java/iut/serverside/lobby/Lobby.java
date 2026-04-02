package iut.serverside.lobby;

import iut.Game;
import iut.PerfectMapFactory;
import iut.PerfectMapWithBreakeableWallFactory;
import iut.messages.GameStartMessage;
import iut.serverside.ClientHandler;
import iut.messages.ChatMessage;
import iut.messages.Message;
import iut.messages.GridPosition;
import iut.messages.GameEndMessage;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import iut.Cell;
import iut.Entites.Player;

public class Lobby {
    private final String name;
    private final int maxPlayers;
    private static final int COUNTDOWN_SECONDS = 5;
    private final Map<ClientHandler, Player> serverPlayers = new HashMap<>();

    public Player getServerPlayer(ClientHandler client) {
        return serverPlayers.get(client);
    }

    public enum State {
        PENDING, COUNTDOWN, RUNNING
    }

    private State currentState = State.PENDING;
    private int countdownVersion = 0;
    private Thread countdownThread;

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
        // On retire le joueur
        players.remove(player);
        readyStatus.remove(player);
        System.out.println("[SERVEUR] Joueur retiré. Reste : " + players.size() + " joueurs.");

        // 🚨 LE CŒUR DU PROBLÈME EST ICI :
        if (players.isEmpty()) {
            this.currentState = State.PENDING; // On remet en attente
            this.game = null;                  // On efface la partie
            System.out.println("[SERVEUR] Le salon " + name + " est vide, retour EN ATTENTE.");
        }
        else if (currentState == State.COUNTDOWN) {
            cancelCountdown();
        }

        // On prévient tous les clients connectés
        iut.serverside.Server.broadcastLobbyList();
    }

    public synchronized void setPlayerReady(ClientHandler player, boolean isReady) {
        if (!players.contains(player))
            return;

        readyStatus.put(player, isReady);
        System.out.println(player.getNickname() + " est maintenant " + (isReady ? "Prêt" : "Pas prêt"));

        checkLobbyStart();
    }

    private void checkLobbyStart() {
        // Règle du sujet : Un salon se lance quand il possède au moins deux joueurs...
        if (players.size() < 2) {
            if (currentState == State.COUNTDOWN) {
                cancelCountdown();
            }
            return;
        }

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
        if (currentState != State.PENDING) {
            return;
        }
        countdownVersion++;
        int localVersion = countdownVersion;
        currentState = State.COUNTDOWN;
        System.out.println("Tous les joueurs sont prêts ! Lancement du compte à rebours...");

        // 🚨 NOUVEAU : On prévient immédiatement le menu que ça va partir !
        iut.serverside.Server.broadcastLobbyList();

        countdownThread = new Thread(() -> {
            try {
                for (int remaining = COUNTDOWN_SECONDS; remaining > 0; remaining--) {
                    synchronized (Lobby.this) {
                        if (!isCountdownStillValid(localVersion)) return;
                    }
                    broadcast(new ChatMessage("SERVEUR", "La partie démarre dans " + remaining + "..."));
                    Thread.sleep(1000);
                }

                synchronized (Lobby.this) {
                    if (!isCountdownStillValid(localVersion)) return;
                }

                startGame(localVersion);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "countdown-" + name + "-" + localVersion);

        countdownThread.start();
    }

    private synchronized void startGame(int localVersion) {
        if (!isCountdownStillValid(localVersion)) {
            return;
        }

        currentState = State.RUNNING;

        // 🚨 LA LIGNE AJOUTÉE EST ICI : On actualise le menu de tout le monde !
        iut.serverside.Server.broadcastLobbyList();

        long mapSeed = System.currentTimeMillis();
        boolean withBreakableWalls = true;

        iut.Map map;
        if (withBreakableWalls) {
            PerfectMapWithBreakeableWallFactory factory = new PerfectMapWithBreakeableWallFactory();
            map = factory.createMap(6, 7);
        } else {
            PerfectMapFactory factory = new PerfectMapFactory();
            map = factory.createMap(6, 7);
        }

        map.setSeed(mapSeed);
        map.generateLabyrinthByRandomPathMerging();

        // Important : dimensions utilisées par getCellByPixel côté serveur
        Cell.length = 48;
        Cell.width = 48;

        game = new Game(map);
        game.setOnBombExploded(this::broadcast);
        game.setOnPowerUpSpawned(this::broadcast);
        game.setOnPowerUpCollected(this::broadcast);
        game.setOnGameEnded(winnerId -> broadcast(new GameEndMessage(name, winnerId)));

        synchronized (players) {
            int playerCount = players.size();

            for (int i = 0; i < playerCount; i++) {
                ClientHandler player = players.get(i);
                GridPosition spawn = getSpawnForPlayerIndex(i, playerCount);

                int spawnPixelX = spawn.getX() * Cell.length;
                int spawnPixelY = spawn.getY() * Cell.width;

                Player serverPlayer = new Player(
                        player.getClientId(),
                        player.getNickname(),
                        spawnPixelX,
                        spawnPixelY,
                        map
                );
                serverPlayers.put(player, serverPlayer);
                player.setServerPlayer(serverPlayer);

                game.addPlayer(serverPlayer);

                player.send(new GameStartMessage(
                        name,
                        mapSeed,
                        withBreakableWalls,
                        spawn.getX(),
                        spawn.getY()
                ));
            }
        }

        new Thread(() -> game.start()).start();

        System.out.println("Partie lancée dans le lobby " + name + " avec spawns personnalisés.");
    }

    private GridPosition getSpawnForPlayerIndex(int index, int playerCount) {
        return switch (playerCount) {
            case 2 -> switch (index) {
                case 0 -> new GridPosition(1, 1);     // haut-gauche
                case 1 -> new GridPosition(13, 11);   // bas-droit
                default -> new GridPosition(1, 1);
            };
            case 3 -> switch (index) {
                case 0 -> new GridPosition(1, 1);     // haut-gauche
                case 1 -> new GridPosition(13, 11);   // bas-droit
                case 2 -> new GridPosition(13, 1);    // haut-droit
                default -> new GridPosition(1, 1);
            };
            default -> switch (index) {
                case 0 -> new GridPosition(1, 1);     // haut-gauche
                case 1 -> new GridPosition(13, 11);   // bas-droit
                case 2 -> new GridPosition(13, 1);    // haut-droit
                case 3 -> new GridPosition(1, 11);    // bas-gauche
                default -> new GridPosition(1, 1);
            };
        };
    }

    private void cancelCountdown() {
        countdownVersion++;
        currentState = State.PENDING;
        if (countdownThread != null && countdownThread.isAlive()) {
            countdownThread.interrupt();
        }
        System.out.println("Un joueur n'est plus prêt, compte à rebours annulé.");
        broadcast(new ChatMessage("SERVEUR", "Compte à rebours annulé."));

        // 🚨 NOUVEAU : On prévient le menu que c'est annulé
        iut.serverside.Server.broadcastLobbyList();
    }

    private boolean isCountdownStillValid(int localVersion) {
        return currentState == State.COUNTDOWN && countdownVersion == localVersion;
    }

    public void broadcast(Message message) {
        synchronized (players) {
            for (ClientHandler player : players) {
                player.send(message);
            }
        }
    }

    public void broadcastMessage(ClientHandler sender, String messageContent) {
        // Formatage basique pour ressembler à la figure du sujet
        String formattedMessage = "[" + java.time.LocalTime.now().withNano(0) + "] "
                + sender.getNickname() + " : " + messageContent;

        // Règle d'or : On synchronise la liste pendant l'itération pour éviter les
        // crashs
        synchronized (players) {
            for (ClientHandler player : players) {
                player.send(formattedMessage);
            }
        }

        System.out.println("Chat [" + this.name + "] " + sender.getNickname() + " : " + messageContent);
    }

    public String getName() {
        return name;
    }

    public State getCurrentState() {
        return currentState;
    }

    public int getPlayerCount() {
        return players.size();
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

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
     * 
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


    public List<String> getFormattedPlayerList() {
        List<String> formattedList = new ArrayList<>();

        synchronized (players) {
            for (int i = 0; i < players.size(); i++) {
                ClientHandler player = players.get(i);
                // On vérifie si le joueur est prêt
                boolean isReady = readyStatus.getOrDefault(player, false);

                // On crée le texte final
                String etat = isReady ? " - [ PRÊT ]" : "";
                formattedList.add("Joueur " + (i + 1) + " : " + player.getNickname() + etat);
            }
        }
        return formattedList;
    }

    public String getStatus() {
        if (this.currentState == State.RUNNING) {
            return "EN PARTIE";
        }
        // 🚨 NOUVEAU STATUT : Si le chrono tourne
        if (this.currentState == State.COUNTDOWN) {
            return "LANCEMENT...";
        }
        if (this.getPlayerCount() >= this.getMaxPlayers()) {
            return "PLEIN";
        }
        return "EN ATTENTE";
    }

    public synchronized void onGameFinished() {
        // 1. On repasse l'état à PENDING pour que "canJoin" redevienne true
        this.currentState = State.PENDING;
        this.game = null;

        // 2. On réinitialise les statuts "Prêt" pour la prochaine partie
        this.readyStatus.replaceAll((player, ready) -> false);

        // 3. On informe tout le monde sur le menu principal (très important pour l'actualisation)
        iut.serverside.Server.broadcastLobbyList();

        System.out.println("[SERVEUR] Salon " + name + " réinitialisé après fin de partie.");
    }
}
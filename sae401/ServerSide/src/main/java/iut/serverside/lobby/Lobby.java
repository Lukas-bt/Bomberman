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

/**
 * Représente un lobby (salon de jeu) côté serveur.
 * Gère les joueurs, l'état du lobby et l'initialisation de la partie.
 * Supporte les états : PENDING (en attente), COUNTDOWN (compte à rebours) et RUNNING (en cours).
 */
public class Lobby {
    private final String name;
    private final int maxPlayers;
    private static final int COUNTDOWN_SECONDS = 5;
    private final Map<ClientHandler, Player> serverPlayers = new HashMap<>();

    /**
     * Retourne le joueur serveur associé à un client.
     * @param client Le client à rechercher
     * @return Le joueur associé, ou null s'il n'existe pas
     */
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

    /**
     * Constructeur du lobby.
     * @param name Le nom du lobby
     * @param maxPlayers Le nombre maximum de joueurs autorisés
     */
    public Lobby(String name, int maxPlayers) {
        this.name = name;
        this.maxPlayers = maxPlayers;
    }

    /**
     * Retourne la partie en cours dans ce lobby.
     * @return L'instance du jeu, ou null si aucune partie n'est lancée
     */
    public Game getGame() {
        return game;
    }

    /**
     * Ajoute un joueur au lobby.
     * Ne permet que si le lobby est en attente et pas plein.
     * @param player Le client joueur à ajouter
     * @return true si le joueur a été ajouté, false sinon
     */
    public synchronized boolean join(ClientHandler player) {
        if (currentState != State.PENDING || players.size() >= maxPlayers) {
            return false;
        }

        players.add(player);
        readyStatus.put(player, false);

        System.out.println(player.getNickname() + " a rejoint le lobby " + this.name);
        return true;
    }

    /**
     * Retire un joueur du lobby.
     * Annule le compte à rebours si un joueur part pendant celui-ci.
     * @param player Le client joueur à retirer
     */
    public synchronized void leave(ClientHandler player) {
        // On retire le joueur
        players.remove(player);
        readyStatus.remove(player);
        System.out.println("[SERVEUR] Joueur retiré. Reste : " + players.size() + " joueurs.");

        if (players.isEmpty()) {
            this.currentState = State.PENDING; 
            this.game = null;
            System.out.println("[SERVEUR] Le salon " + name + " est vide, retour EN ATTENTE.");
        }
        else if (currentState == State.COUNTDOWN) {
            cancelCountdown();
        }

        // On prévient tous les clients connectés
        iut.serverside.Server.broadcastLobbyList();
    }

    /**
     * Marque un joueur comme prêt ou non prêt.
     * Peut déclencher le compte à rebours si tous les joueurs sont prêts.
     * @param player Le client joueur à marquer
     * @param isReady true si le joueur est prêt, false sinon
     */
    public synchronized void setPlayerReady(ClientHandler player, boolean isReady) {
        if (!players.contains(player))
            return;

        readyStatus.put(player, isReady);
        System.out.println(player.getNickname() + " est maintenant " + (isReady ? "Prêt" : "Pas prêt"));

        checkLobbyStart();
    }

    /**
     * Vérifie si le lobby doit être lancé.
     * Lance le compte à rebours si au moins 2 joueurs sont prêts.
     * Annule le compte à rebours si un joueur n'est plus prêt.
     */
    private void checkLobbyStart() {
        // Un salon se lance quand il possède au moins deux joueurs...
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

    /**
     * Démarre le compte à rebours de 5 secondes avant le lancement de la partie.
     * Envoie des messages de compte à rebours à tous les joueurs.
     */
    private void startCountdown() {
        if (currentState != State.PENDING) {
            return;
        }
        countdownVersion++;
        int localVersion = countdownVersion;
        currentState = State.COUNTDOWN;
        System.out.println("Tous les joueurs sont prêts ! Lancement du compte à rebours...");

        countdownThread = new Thread(() -> {
            try {
                for (int remaining = COUNTDOWN_SECONDS; remaining > 0; remaining--) {
                    synchronized (Lobby.this) {
                        if (!isCountdownStillValid(localVersion)) {
                            return;
                        }
                    }
                    broadcast(new ChatMessage("SERVEUR", "La partie démarre dans " + remaining + "..."));
                    Thread.sleep(1000);
                }

                synchronized (Lobby.this) {
                    if (!isCountdownStillValid(localVersion)) {
                        return;
                    }
                }

                startGame(localVersion);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "countdown-" + name + "-" + localVersion);

        countdownThread.start();
    }

    /**
     * Lance la partie du jeu.
     * Crée la map, initialise les joueurs et diffuse le message de démarrage.
     * @param localVersion La version du countdown pour éviter les conditions de course
     */
    private synchronized void startGame(int localVersion) {
        if (!isCountdownStillValid(localVersion)) {
            return;
        }

        currentState = State.RUNNING;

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

        Cell.length = 48;
        Cell.width = 48;

        game = new Game(map);
        game.setOnBombExploded(this::broadcast);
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

    /**
     * Retourne la position de spawn pour un joueur selon son index et le nombre total de joueurs.
     * @param index L'index du joueur (0 à 3)
     * @param playerCount Le nombre total de joueurs
     * @return La position de spawn correspondante
     */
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

    /**
     * Annule le compte à rebours en cours.
     * Informe les joueurs de l'annulation.
     */
    private void cancelCountdown() {
        countdownVersion++;
        currentState = State.PENDING;
        if (countdownThread != null && countdownThread.isAlive()) {
            countdownThread.interrupt();
        }
        System.out.println("Un joueur n'est plus prêt, compte à rebours annulé.");
        broadcast(new ChatMessage("SERVEUR", "Compte à rebours annulé."));
    }

    /**
     * Vérifie si le compte à rebours actuel est toujours valide.
     * @param localVersion La version du compte à rebours à vérifier
     * @return true si le compte à rebours est toujours actif, false sinon
     */
    private boolean isCountdownStillValid(int localVersion) {
        return currentState == State.COUNTDOWN && countdownVersion == localVersion;
    }

    /**
     * Diffuse un message à tous les joueurs du lobby.
     * @param message Le message à envoyer
     */
    public void broadcast(Message message) {
        synchronized (players) {
            for (ClientHandler player : players) {
                player.send(message);
            }
        }
    }

    /**
     * Envoie un message de chat formaté à tous les joueurs du lobby.
     * @param sender Le client qui envoie le message
     * @param messageContent Le contenu du message
     */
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

    /**
     * Retourne le nom du lobby.
     * @return Le nom du lobby
     */
    public String getName() {
        return name;
    }

    /**
     * Retourne l'état actuel du lobby.
     * @return L'état (PENDING, COUNTDOWN ou RUNNING)
     */
    public State getCurrentState() {
        return currentState;
    }

    /**
     * Retourne le nombre de joueurs actuellement dans le lobby.
     * @return Le nombre de joueurs
     */
    public int getPlayerCount() {
        return players.size();
    }

    /**
     * Retourne le nombre maximum de joueurs autorisés.
     * @return Le nombre max de joueurs
     */
    public int getMaxPlayers() {
        return maxPlayers;
    }

    /**
     * Retourne la liste des pseudos de tous les joueurs du lobby.
     * @return La liste des pseudos
     */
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
     * Vérifie si un joueur peut rejoindre ce lobby.
     * @return true si le lobby n'est pas plein et n'a pas commencé
     */
    public synchronized boolean canJoin() {
        return currentState == State.PENDING && players.size() < maxPlayers;
    }

    /**
     * Vérifie si un client est membre de ce lobby.
     * @param client Le client à vérifier
     * @return true si le client est dans ce lobby
     */
    public boolean hasClient(ClientHandler client) {
        return players.contains(client);
    }

    /**
     * Diffuse un message (version surchargée pour Object).
     * @param message L'objet message à envoyer
     */
    public void broadcast(Object message) {
        synchronized (players) {
            for (ClientHandler player : players) {
                player.send(message);
            }
        }
    }

    /**
     * Retourne la liste formatée des joueurs avec leurs statuts.
     * @return La liste formatée des joueurs
     */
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
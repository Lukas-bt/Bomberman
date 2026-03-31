package iut.serverside.lobby;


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

    private final List<ClientHandler> players = Collections.synchronizedList(new ArrayList<>());
    private final Map<ClientHandler, Boolean> readyStatus = new ConcurrentHashMap<>();

    public Lobby(String name, int maxPlayers) {
        this.name = name;
        this.maxPlayers = maxPlayers;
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
        // TODO: Implémenter le vrai compte à rebours et prévenir les clients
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
    /**
     * Vérifie si un joueur peut rejoindre ce lobby
     * @return true si le lobby n'est pas plein et n'a pas commencé
     */
    public synchronized boolean canJoin() {
        return currentState == State.PENDING && players.size() < maxPlayers;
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
}
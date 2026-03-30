package iut.messages;

import java.util.List;

public class LobbyUpdateMessage implements Message {
    private String lobbyId;
    private List<String> playerIds;
    private int maxPlayers;

    public LobbyUpdateMessage(String lobbyId, List<String> playerIds, int maxPlayers) {
        this.lobbyId = lobbyId;
        this.playerIds = playerIds;
        this.maxPlayers = maxPlayers;
    }

    public MessageType getType() {
        return MessageType.LOBBY_UPDATE;
    }

    public String getLobbyId() { return lobbyId; }
    public List<String> getPlayerIds() { return playerIds; }
    public int getMaxPlayers() { return maxPlayers; }
}

package iut.messages;

public class LobbyCreatedMessage implements Message {
    private String lobbyId;
    private String lobbyName;
    private String creatorId;
    private int maxPlayers;

    public LobbyCreatedMessage(String lobbyId, String lobbyName, String creatorId, int maxPlayers) {
        this.lobbyId = lobbyId;
        this.lobbyName = lobbyName;
        this.creatorId = creatorId;
        this.maxPlayers = maxPlayers;

    }

    public MessageType getType() {
        return MessageType.LOBBY_CREATED;
    }

    public String getLobbyId() { return lobbyId; }
    public String getLobbyName() { return lobbyName; }
    public String getCreatorId() { return creatorId; }

    public int getMaxPlayers(){return maxPlayers;}
}

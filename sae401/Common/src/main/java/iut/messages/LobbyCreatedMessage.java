package iut.messages;

public class LobbyCreatedMessage implements Message {
    private String lobbyId;
    private String lobbyName;
    private String creatorId;

    public LobbyCreatedMessage(String lobbyId, String lobbyName, String creatorId) {
        this.lobbyId = lobbyId;
        this.lobbyName = lobbyName;
        this.creatorId = creatorId;
    }

    public MessageType getType() {
        return MessageType.LOBBY_CREATED;
    }

    public String getLobbyId() { return lobbyId; }
    public String getLobbyName() { return lobbyName; }
    public String getCreatorId() { return creatorId; }
}

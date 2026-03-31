package iut.messages;

public class LobbyDeletedMessage implements Message {
    private String lobbyId;

    public LobbyDeletedMessage(String lobbyId) {
        this.lobbyId = lobbyId;
    }

    public MessageType getType() {
        return MessageType.LOBBY_DELETED;
    }

    public String getLobbyId() { return lobbyId; }
}

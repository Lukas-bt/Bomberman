package iut.messages;

import java.util.List;

public class LobbyListMessage implements Message {
    private List<String> lobbyIds;
    private List<String> lobbyNames;

    public LobbyListMessage(List<String> lobbyIds, List<String> lobbyNames) {
        this.lobbyIds = lobbyIds;
        this.lobbyNames = lobbyNames;
    }

    public MessageType getType() {
        return MessageType.LOBBY_LIST;
    }

    public List<String> getLobbyIds() { return lobbyIds; }
    public List<String> getLobbyNames() { return lobbyNames; }
}

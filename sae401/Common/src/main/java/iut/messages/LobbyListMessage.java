package iut.messages;

import java.util.List;

public class LobbyListMessage implements Message {
    private List<String> lobbyIds;
    private List<String> lobbyNames;
    private List<Integer> maxPlayers;
    private List<Integer> currentPlayers;

    public LobbyListMessage(List<String> lobbyIds, List<String> lobbyNames, List<Integer> maxPlayers, List<Integer> currentPlayers) {
        this.lobbyIds = lobbyIds;
        this.lobbyNames = lobbyNames;
        this.maxPlayers = maxPlayers;
        this.currentPlayers = currentPlayers;
    }

    public MessageType getType() {
        return MessageType.LOBBY_LIST;
    }

    public List<String> getLobbyIds() { return lobbyIds; }
    public List<String> getLobbyNames() { return lobbyNames; }
    public List<Integer> getMaxPlayers() { return maxPlayers; }
    public List<Integer> getCurrentPlayers() { return currentPlayers; }
}

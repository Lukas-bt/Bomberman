package iut.messages;

public class ChatMessage implements Message {
    private String playerId;
    private String content;

    public ChatMessage(String playerId, String content) {
        this.playerId = playerId;
        this.content = content;
    }


    public MessageType getType() {
        return MessageType.CHAT;
    }

    public String getPlayerId() { return playerId; }
    public String getContent() { return content; }
}
package iut.messages;

public class AckMessage implements Message {
    private String messageId;

    public AckMessage(String messageId) {
        this.messageId = messageId;
    }

    public MessageType getType() {
        return MessageType.ACK;
    }

    public String getMessageId() { return messageId; }
}

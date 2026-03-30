package iut.messages;

public class ErrorMessage implements Message {
    private String errorCode;
    private String errorDescription;

    public ErrorMessage(String errorCode, String errorDescription) {
        this.errorCode = errorCode;
        this.errorDescription = errorDescription;
    }

    public MessageType getType() {
        return MessageType.ERROR;
    }

    public String getErrorCode() { return errorCode; }
    public String getErrorDescription() { return errorDescription; }
}

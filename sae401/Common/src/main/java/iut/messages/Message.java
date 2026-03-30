package iut.messages;

import java.io.Serializable;

public interface Message extends Serializable {
    MessageType getType();
}
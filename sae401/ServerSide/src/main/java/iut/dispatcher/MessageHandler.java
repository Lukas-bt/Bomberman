package iut.dispatcher;

import iut.ClientHandler;
import iut.messages.Message;

public interface MessageHandler {
    void handle(Message message, ClientHandler client);
}
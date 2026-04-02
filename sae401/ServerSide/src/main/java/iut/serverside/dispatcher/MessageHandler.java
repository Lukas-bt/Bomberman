package iut.serverside.dispatcher;

import iut.serverside.ClientHandler;
import iut.messages.Message;

public interface MessageHandler {
    void handle(Message message, ClientHandler client);
}
package iut.serverside.dispatcher;

import iut.serverside.ClientHandler;
import iut.messages.Message;
import iut.messages.MessageType;
import java.util.HashMap;
import java.util.Map;

public class MessageDispatcher {
    private Map<MessageType, MessageHandler> handlers = new HashMap<>();

    public void register(MessageType type, MessageHandler handler) {
        handlers.put(type, handler);
    }

    public void dispatch(Message msg, ClientHandler client) {
        MessageHandler handler = handlers.get(msg.getType());
        if (handler != null) handler.handle(msg, client);
    }
}
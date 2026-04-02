package iut.serverside.dispatcher;

import iut.serverside.ClientHandler;
import iut.messages.Message;
import iut.messages.MessageType;
import java.util.HashMap;
import java.util.Map;

/**
 * Gestionnaire du dispatcher de messages.
 * Enregistre les gestionnaires de messages et les dispatche selon leur type.
 */
public class MessageDispatcher {
    private Map<MessageType, MessageHandler> handlers = new HashMap<>();

    /**
     * Enregistre un gestionnaire pour un type de message spécifique.
     * @param type Le type de message
     * @param handler Le gestionnaire correspondant
     */
    public void register(MessageType type, MessageHandler handler) {
        handlers.put(type, handler);
    }

    /**
     * Dispatche un message au gestionnaire approprié selon son type.
     * @param msg Le message à dispatcher
     * @param client Le client qui a envoyé le message
     */
    public void dispatch(Message msg, ClientHandler client) {
        MessageHandler handler = handlers.get(msg.getType());
        if (handler != null) handler.handle(msg, client);
    }
}
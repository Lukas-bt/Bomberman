package iut.clientside;

import iut.clientside.Client.MessageHandler;

public class ClientManager {
    private static Client client;

    public static void connect(MessageHandler handler) {
        if (client == null || !client.isAlive()) {
            client = new Client(handler);
            client.start();
        } else {
            // If already connected, change handler
            // But since Client has private handler, perhaps need to modify Client
        }
    }

    public static void setHandler(MessageHandler handler) {
        if (client != null) {
            client.setMessageHandler(handler);
        }
    }

    public static void sendMessage(iut.messages.Message message) {
        if (client != null) {
            client.sendMessage(message);
        }
    }

    public static void disconnect() {
        if (client != null) {
            client.disconnect();
            client = null;
        }
    }
}

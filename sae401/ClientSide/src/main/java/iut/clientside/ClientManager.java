package iut.clientside;

import iut.clientside.Client.MessageHandler;

/**
 * Service global de gestion pour l'accès facilité à (l'ancienne) architecture réseau {@link Client}.
 * Gère une unique instance d'un Client, en créant la connexion statiquement de n'importe quel point de l'interface en vue de tests
 * ou d'applications réseau partielles.
 */
public class ClientManager {
    
    /** Le client sous-jacent piloté. */
    private static Client client;

    /**
     * Démarre une nouvelle sous-tâche réseau avec le callback de traitement spécifié.
     * Si l'instance tournait déjà, n'en redémarre pas une autre.
     *
     * @param handler L'interface écoutant les messages entrants.
     */
    public static void connect(MessageHandler handler) {
        if (client == null || !client.isAlive()) {
            client = new Client(handler);
            client.start();
        } else {
            // If already connected, change handler
            // But since Client has private handler, perhaps need to modify Client
        }
    }

    /**
     * Met à jour dynamiquement ou remplace le callback pour les messages en provenance du serveur
     * utilisé dans le système réseau, s'il figure toujours en vie.
     * @param handler Le nouveau gestionnaire.
     */
    public static void setHandler(MessageHandler handler) {
        if (client != null) {
            client.setMessageHandler(handler);
        }
    }

    /**
     * Envoie de manière statique un Message si le client est allumé.
     * @param message Le message destiné au serveur.
     */
    public static void sendMessage(iut.messages.Message message) {
        if (client != null) {
            client.sendMessage(message);
        }
    }

    /**
     * Lance les instances de déconnexion réseau qui ferment tout accès serveur
     * et éteint l'ensemble asynchrone pour mettre l'objet statique à null.
     */
    public static void disconnect() {
        if (client != null) {
            client.disconnect();
            client = null;
        }
    }
}

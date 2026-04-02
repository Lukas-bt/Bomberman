package iut.serverside.dispatcher;

import iut.serverside.ClientHandler;
import iut.messages.Message;

/**
 * Interface pour les gestionnaires de messages spécifiques.
 * Implémentée par les classes qui traitent des types de messages particuliers.
 */
public interface MessageHandler {
    /**
     * Traite un message reçu d'un client.
     * @param message Le message à traiter
     * @param client Le client qui a envoyé le message
     */
    void handle(Message message, ClientHandler client);
}
package iut.clientside.network;

import iut.messages.Message;

/**
 * Interface permettant de suivre les communications réseau du client.
 * Toute classe implémentant cette interface (souvent des contrôleurs) peut s'inscrire
 * auprès du {@link NetworkManager} afin d'être notifiée lorsqu'un message est reçu du serveur.
 */
public interface NetworkObserver {
    
    /**
     * Méthode appelée (callback) chaque fois que le client reçoit un message du serveur.
     * @param message Le message réseau intercepté et transmis par le {@link NetworkManager}.
     */
    void onMessageReceived(Message message);
}

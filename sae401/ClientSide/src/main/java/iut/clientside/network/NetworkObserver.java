package iut.clientside.network;

import iut.messages.Message;

/**
 * Contrat d'écoute des messages réseau côté client.
 *
 * <p>Les contrôleurs JavaFX implémentent généralement cette interface pour
 * réagir aux événements de partie (chat, déplacements, bombes, power-ups...).</p>
 */
public interface NetworkObserver {
    /**
     * Reçoit un message réseau déjà désérialisé.
     *
     * @param message message entrant en provenance du serveur
     */
    void onMessageReceived(Message message);
}

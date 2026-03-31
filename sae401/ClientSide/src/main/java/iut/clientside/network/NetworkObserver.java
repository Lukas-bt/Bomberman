package iut.clientside.network;

import iut.messages.Message;

public interface NetworkObserver {
    void onMessageReceived(Message message);
}

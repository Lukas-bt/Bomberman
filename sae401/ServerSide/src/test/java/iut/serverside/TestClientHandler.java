package iut.serverside;

import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TestClientHandler extends ClientHandler {
    private final List<Object> sentMessages = new ArrayList<>();

    public TestClientHandler(String nickname) {
        super((Socket) null);
        if (nickname != null) {
            setNickname(nickname);
        }
    }

    @Override
    public synchronized void send(Object message) {
        sentMessages.add(message);
    }

    public List<Object> getSentMessages() {
        return Collections.unmodifiableList(sentMessages);
    }
}
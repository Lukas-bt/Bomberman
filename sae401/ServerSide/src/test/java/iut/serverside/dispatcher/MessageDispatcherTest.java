package iut.serverside.dispatcher;

import iut.messages.ChatMessage;
import iut.messages.Message;
import iut.messages.MessageType;
import iut.messages.MoveMessage;
import iut.Direction;
import iut.serverside.TestClientHandler;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

public class MessageDispatcherTest {

    @Test
    void dispatchCallsHandler() {
        MessageDispatcher dispatcher = new MessageDispatcher();
        AtomicBoolean called = new AtomicBoolean(false);
        AtomicReference<Message> capturedMessage = new AtomicReference<>();
        TestClientHandler client = new TestClientHandler("Alice");
        ChatMessage message = new ChatMessage("Alice", "hello");

        dispatcher.register(MessageType.CHAT, (msg, sender) -> {
            called.set(true);
            capturedMessage.set(msg);
            assertSame(client, sender);
        });

        dispatcher.dispatch(message, client);

        assertTrue(called.get());
        assertSame(message, capturedMessage.get());
    }

    @Test
    void dispatchWithoutHandlerDoesNothing() {
        MessageDispatcher dispatcher = new MessageDispatcher();

        assertDoesNotThrow(() ->
                dispatcher.dispatch(new ChatMessage("Alice", "hello"), new TestClientHandler("Alice"))
        );
    }

    @Test
    void sameTypeRegistrationOverwrites() {
        MessageDispatcher dispatcher = new MessageDispatcher();
        AtomicInteger firstHandlerCalls = new AtomicInteger(0);
        AtomicInteger secondHandlerCalls = new AtomicInteger(0);

        dispatcher.register(MessageType.CHAT, (msg, client) -> firstHandlerCalls.incrementAndGet());
        dispatcher.register(MessageType.CHAT, (msg, client) -> secondHandlerCalls.incrementAndGet());

        dispatcher.dispatch(new ChatMessage("Alice", "hello"), new TestClientHandler("Alice"));

        assertEquals(0, firstHandlerCalls.get());
        assertEquals(1, secondHandlerCalls.get());
    }

    @Test
    void dispatchRoutesByType() {
        MessageDispatcher dispatcher = new MessageDispatcher();
        AtomicInteger chatCalls = new AtomicInteger(0);
        AtomicInteger moveCalls = new AtomicInteger(0);

        dispatcher.register(MessageType.CHAT, (msg, client) -> chatCalls.incrementAndGet());
        dispatcher.register(MessageType.MOVE, (msg, client) -> moveCalls.incrementAndGet());

        dispatcher.dispatch(new ChatMessage("Alice", "hello"), new TestClientHandler("Alice"));
        dispatcher.dispatch(new MoveMessage("Alice", 1, 2, Direction.NORTH, 0), new TestClientHandler("Alice"));

        assertEquals(1, chatCalls.get());
        assertEquals(1, moveCalls.get());
    }
}
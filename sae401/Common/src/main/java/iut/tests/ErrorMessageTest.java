package iut.tests;

import iut.messages.ErrorMessage;
import iut.messages.MessageType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ErrorMessageTest {

    @Test
    void constructor_shouldStoreFields() {
        ErrorMessage message = new ErrorMessage("404", "Not found");

        assertEquals(MessageType.ERROR, message.getType());
        assertEquals("404", message.getErrorCode());
        assertEquals("Not found", message.getErrorDescription());
    }
}

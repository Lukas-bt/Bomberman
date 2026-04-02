package iut;

import iut.logger.Logger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoggerTest {

    @Test
    void getInstance_shouldReturnSingleton() {
        Logger instance1 = Logger.getInstance();
        Logger instance2 = Logger.getInstance();

        assertNotNull(instance1);
        assertSame(instance1, instance2); // VÃƒÆ’Ã‚Â©rifie que les deux instances sont bien la mÃƒÆ’Ã‚Âªme rÃƒÆ’Ã‚Â©fÃƒÆ’Ã‚Â©rence en mÃƒÆ’Ã‚Â©moire
    }

    @Test
    void info_shouldNotThrowException() {
        Logger logger = Logger.getInstance();
        assertDoesNotThrow(() -> logger.info("TestInfo", "Ceci est un test d'information."));
    }

    @Test
    void warn_shouldNotThrowException() {
        Logger logger = Logger.getInstance();
        assertDoesNotThrow(() -> logger.warn("TestWarn", "Ceci est un test d'avertissement."));
    }

    @Test
    void error_shouldNotThrowException() {
        Logger logger = Logger.getInstance();
        assertDoesNotThrow(() -> logger.error("TestError", "Ceci est un test d'erreur."));
    }
}



package iut.logger;

import iut.logger.handler.ConsoleLogHandler;
import iut.logger.handler.FileLogHandler;
import iut.logger.handler.LogHandler;

public class Logger {

    private static Logger instance;
    private final LogHandler firstHandler;

    private Logger() {
        LogHandler consoleHandler = new ConsoleLogHandler();
        LogHandler fileHandler = new FileLogHandler("logs/application.log");

        consoleHandler.setNext(fileHandler);
        this.firstHandler = consoleHandler;
    }

    public static synchronized Logger getInstance() {
        if (instance == null) {
            instance = new Logger();
        }
        return instance;
    }

    public void log(LogLevel level, String source, String content) {
        LogMessage message = new LogMessage(level, source, content);
        firstHandler.handle(message);
    }

    public void info(String source, String content) {
        log(LogLevel.INFO, source, content);
    }

    public void warn(String source, String content) {
        log(LogLevel.WARN, source, content);
    }

    public void error(String source, String content) {
        log(LogLevel.ERROR, source, content);
    }
}
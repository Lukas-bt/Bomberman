package iut.logger.handler;

import iut.logger.LogLevel;
import iut.logger.LogMessage;

public class ConsoleLogHandler extends LogHandler {

    @Override
    protected void process(LogMessage message) {
        if (message.getLevel() == LogLevel.ERROR) {
            System.err.println("!!! " + message.format());
        } else {
            System.out.println(message.format());
        }
    }
}
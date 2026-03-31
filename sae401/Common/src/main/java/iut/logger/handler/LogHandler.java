package iut.logger.handler;

import iut.logger.LogMessage;

public abstract class LogHandler {
    protected LogHandler next;

    public void setNext(LogHandler next) {
        this.next = next;
    }

    public void handle(LogMessage message) {
        process(message);

        if (next != null) {
            next.handle(message);
        }
    }

    protected abstract void process(LogMessage message);
}
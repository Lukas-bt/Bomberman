package iut.logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class LogMessage {
    private final LocalDateTime time;
    private final LogLevel level;
    private final String source;
    private final String content;

    public LogMessage(LogLevel level, String source, String content) {
        this.time = LocalDateTime.now();
        this.level = level;
        this.source = source;
        this.content = content;
    }

    public LocalDateTime getTime() {
        return time;
    }

    public LogLevel getLevel() {
        return level;
    }

    public String getSource() {
        return source;
    }

    public String getContent() {
        return content;
    }

    public String format() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return "[" + time.format(formatter) + "]"
                + " [" + level + "]"
                + " [" + source + "] "
                + content;
    }
}
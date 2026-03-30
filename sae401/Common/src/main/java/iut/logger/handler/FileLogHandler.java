package iut.logger.handler;

import iut.logger.LogLevel;
import iut.logger.LogMessage;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

public class FileLogHandler extends LogHandler {

    private final String filePath;

    public FileLogHandler(String filePath) {
        this.filePath = filePath;
        createLogDirectoryIfNeeded();
    }

    private void createLogDirectoryIfNeeded() {
        File file = new File(filePath);
        File parent = file.getParentFile();

        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }

    @Override
    protected void process(LogMessage message) {
        if (message.getLevel() == LogLevel.INFO || message.getLevel() == LogLevel.WARN || message.getLevel() == LogLevel.ERROR) {
            writeToFile(message.format());
        }
    }

    private synchronized void writeToFile(String line) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath, true))) {
            writer.write(line);
            writer.newLine();
        } catch (IOException e) {
            System.err.println("Impossible d'écrire dans le fichier de log : " + e.getMessage());
        }
    }
}
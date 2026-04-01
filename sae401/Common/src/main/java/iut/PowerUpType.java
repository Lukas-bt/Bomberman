package iut;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Types de power-ups partagés entre le client et le serveur.
 */
public enum PowerUpType {
    SPEED("SPD", "⚡"),
    BOMB_TIMER("TMR", "⏱"),
    BOMB_RADIUS("RAD", "🔥"),
    BOMB_COUNT("BMB", "💣");

    private final String shortLabel;
    private final String icon;

    PowerUpType(String shortLabel, String icon) {
        this.shortLabel = shortLabel;
        this.icon = icon;
    }

    public String getShortLabel() {
        return shortLabel;
    }

    public String getIcon() {
        return icon;
    }

    public static PowerUpType randomType() {
        PowerUpType[] values = values();
        return values[ThreadLocalRandom.current().nextInt(values.length)];
    }
}

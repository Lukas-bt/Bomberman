package iut.messages;

import iut.PowerUpType;

/**
 * Message envoyé quand un power-up devient visible sur la map.
 */
public class PowerUpSpawnedMessage implements Message {
    private final int x;
    private final int y;
    private final PowerUpType powerUpType;

    /**
     * @param x abscisse en grille
     * @param y ordonnée en grille
     * @param powerUpType type du power-up apparu
     */
    public PowerUpSpawnedMessage(int x, int y, PowerUpType powerUpType) {
        this.x = x;
        this.y = y;
        this.powerUpType = powerUpType;
    }

    @Override
    public MessageType getType() {
        return MessageType.POWERUP_SPAWNED;
    }

    /**
     * @return abscisse en cases de la tuile contenant le power-up
     */
    public int getX() {
        return x;
    }

    /**
     * @return ordonnée en cases de la tuile contenant le power-up
     */
    public int getY() {
        return y;
    }

    /**
     * @return type du power-up apparu
     */
    public PowerUpType getPowerUpType() {
        return powerUpType;
    }
}

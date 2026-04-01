package iut.messages;

import iut.PowerUpType;

public class PowerUpSpawnedMessage implements Message {
    private final int x;
    private final int y;
    private final PowerUpType powerUpType;

    public PowerUpSpawnedMessage(int x, int y, PowerUpType powerUpType) {
        this.x = x;
        this.y = y;
        this.powerUpType = powerUpType;
    }

    @Override
    public MessageType getType() {
        return MessageType.POWERUP_SPAWNED;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public PowerUpType getPowerUpType() {
        return powerUpType;
    }
}

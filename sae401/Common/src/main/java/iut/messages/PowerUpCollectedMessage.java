package iut.messages;

import iut.PowerUpType;

public class PowerUpCollectedMessage implements Message {
    private final String playerId;
    private final int x;
    private final int y;
    private final PowerUpType powerUpType;
    private final int speed;
    private final int bombRadius;
    private final int bombCountMax;
    private final double bombTimer;

    public PowerUpCollectedMessage(
            String playerId,
            int x,
            int y,
            PowerUpType powerUpType,
            int speed,
            int bombRadius,
            int bombCountMax,
            double bombTimer
    ) {
        this.playerId = playerId;
        this.x = x;
        this.y = y;
        this.powerUpType = powerUpType;
        this.speed = speed;
        this.bombRadius = bombRadius;
        this.bombCountMax = bombCountMax;
        this.bombTimer = bombTimer;
    }

    @Override
    public MessageType getType() {
        return MessageType.POWERUP_COLLECTED;
    }

    public String getPlayerId() {
        return playerId;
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

    public int getSpeed() {
        return speed;
    }

    public int getBombRadius() {
        return bombRadius;
    }

    public int getBombCountMax() {
        return bombCountMax;
    }

    public double getBombTimer() {
        return bombTimer;
    }
}

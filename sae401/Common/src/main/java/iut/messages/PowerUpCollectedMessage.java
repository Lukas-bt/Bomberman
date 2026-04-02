package iut.messages;

import iut.PowerUpType;

/**
 * Message envoyé lorsqu'un joueur ramasse un power-up.
 *
 * <p>En plus de la position et du type, il embarque les statistiques du joueur
 * après application du bonus afin de resynchroniser le HUD client.</p>
 */
public class PowerUpCollectedMessage implements Message {
    private final String playerId;
    private final int x;
    private final int y;
    private final PowerUpType powerUpType;
    private final int speed;
    private final int bombRadius;
    private final int bombCountMax;
    private final double bombTimer;

    /**
     * @param playerId identifiant du joueur qui a ramassé le power-up
     * @param x abscisse en grille
     * @param y ordonnée en grille
     * @param powerUpType type de bonus ramassé
     * @param speed vitesse du joueur après application
     * @param bombRadius rayon d'explosion après application
     * @param bombCountMax nombre maximal de bombes après application
     * @param bombTimer durée du timer de bombe après application
     */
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

    /**
     * @return identifiant du joueur ayant ramassé le bonus
     */
    public String getPlayerId() {
        return playerId;
    }

    /**
     * @return abscisse en cases de la collecte
     */
    public int getX() {
        return x;
    }

    /**
     * @return ordonnée en cases de la collecte
     */
    public int getY() {
        return y;
    }

    /**
     * @return type du power-up collecté
     */
    public PowerUpType getPowerUpType() {
        return powerUpType;
    }

    /**
     * @return vitesse du joueur après application du bonus
     */
    public int getSpeed() {
        return speed;
    }

    /**
     * @return rayon d'explosion du joueur après application
     */
    public int getBombRadius() {
        return bombRadius;
    }

    /**
     * @return stock maximal de bombes après application
     */
    public int getBombCountMax() {
        return bombCountMax;
    }

    /**
     * @return durée du timer de bombe après application
     */
    public double getBombTimer() {
        return bombTimer;
    }
}

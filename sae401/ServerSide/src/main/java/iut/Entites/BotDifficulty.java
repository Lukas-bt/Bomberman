package iut.Entites;

/**
 * Énumération des difficultés de bot
 * Utilisée pour configurer le comportement des bots IA
 * 
 * Chaque niveau dispose de paramètres spécifiques :
 * - visionRadius : Rayon de vision du bot
 * - dangerRadius : Rayon de détection des dangers
 * - aggressiveness : Agressivité (0.0 - 1.0)
 */
public enum BotDifficulty {
    EASY(5, 4, 0.3),
    MEDIUM(8, 6, 0.6),
    HARD(12, 8, 0.9);

    public final int visionRadius;
    public final int dangerRadius;
    public final double aggressiveness;

    BotDifficulty(int visionRadius, int dangerRadius, double aggressiveness) {
        this.visionRadius = visionRadius;
        this.dangerRadius = dangerRadius;
        this.aggressiveness = aggressiveness;
    }
}


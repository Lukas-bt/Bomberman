package iut.clientside.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Gère la configuration d'une partie au format "Solo" (local).
 * Permet de définir les paramètres de jeu tels que le nombre de bots,
 * les vies du joueur, la durée de la partie, etc.
 */
public class SoloGameConfig {
    /** Le nombre maximum de bots autorisés. */
    public static final int MAX_BOTS = 3;
    /** Le nombre minimum de vies configurables. */
    public static final int MIN_PLAYER_LIVES = 1;
    /** Le nombre maximum de vies configurables. */
    public static final int MAX_PLAYER_LIVES = 3;
    /** Durée minimale d'une partie (en minutes). */
    public static final int MIN_DURATION_MINUTES = 2;
    /** Durée maximale d'une partie (en minutes). */
    public static final int MAX_DURATION_MINUTES = 20;

    /** Énumération listant les niveaux de difficulté pour les bots. */
    public enum BotDifficultyOption {
        EASY,
        MEDIUM,
        HARD
    }

    /** Énumération listant les types de stratégie applicables aux bots. */
    public enum BotTypeOption {
        SAFE,
        AGGRESSIVE,
        STEALER,
        RANDOM
    }

    /** Énumération des types de cartes disponibles pour le jeu. */
    public enum MapTypeOption {
        WITHOUT_BREAKABLE_WALLS,
        WITH_BREAKABLE_WALLS
    }

    /**
     * Classe interne décrivant la configuration spécifique d'un bot.
     * Inclut sa difficulté et la stratégie qu'il adoptera (type).
     */
    public static class BotConfig {
        private BotDifficultyOption difficulty;
        private BotTypeOption type;

        /**
         * Construit la configuration d'un bot avec une difficulté et un type donnés.
         *
         * @param difficulty Niveau de difficulté du bot.
         * @param type       Type de stratégie / d'IA imposé au bot.
         */
        public BotConfig(BotDifficultyOption difficulty, BotTypeOption type) {
            this.difficulty = difficulty;
            this.type = type;
        }

        /** @return La difficulté du bot configurée. */
        public BotDifficultyOption getDifficulty() { return difficulty; }
        /** @param difficulty La nouvelle difficulté à appliquer. */
        public void setDifficulty(BotDifficultyOption difficulty) { this.difficulty = difficulty; }

        /** @return Le type (stratégie) du bot. */
        public BotTypeOption getType() { return type; }

        public void setType(BotTypeOption type) {
            this.type = type;
        }
    }

    /**
     * Instance unique du singleton pour stocker la configuration de la partie hors-ligne.
     */
    private static SoloGameConfig instance;

    /** Le nombre de bots actuels configurés pour le match solo. */
    private int botCount = 0;
    
    /** Le nombre de vies allouées au joueur. */
    private int playerLives = 3;
    
    /** La durée limite en minutes avant la fin de la partie. */
    private int durationMinutes = 3;
    
    /** Le type de carte choisie (par défaut, avec murs destructibles). */
    private MapTypeOption mapType = MapTypeOption.WITH_BREAKABLE_WALLS;
    
    /** La liste des configurations individuelles stockées pour un maximum de 3 bots. */
    private final List<BotConfig> botConfigs = new ArrayList<>();

    /**
     * Constructeur privé qui s'assure que dès l'accès, des configurations de base
     * sont assignées aux variables IA avec une difficulté medium et une tactique safe par défaut.
     */
    private SoloGameConfig() {
        for (int i = 0; i < MAX_BOTS; i++) {
            botConfigs.add(new BotConfig(BotDifficultyOption.MEDIUM, BotTypeOption.SAFE));
        }
    }

    /**
     * Singleton - Fournit l'accès unique à la configuration de partie solo.
     * @return L'unique instance de SoloGameConfig.
     */
    public static SoloGameConfig getInstance() {
        if (instance == null) {
            instance = new SoloGameConfig();
        }
        return instance;
    }

    /** @return Le nombre de bots qui seront impliqués dans la partie. */
    public int getBotCount() { return botCount; }

    /**
     * Définit le nombre de bots (géré entre 0 et MAX_BOTS).
     * @param botCount Le nombre de bots souhaité.
     */
    public void setBotCount(int botCount) {
        this.botCount = Math.max(0, Math.min(MAX_BOTS, botCount));
    }

    /** @return La durée limite de la partie en minutes. */
    public int getDurationMinutes() { return durationMinutes; }

    /** @return Le nombre de vies du joueur. */
    public int getPlayerLives() { return playerLives; }

    /**
     * Configure le nombre de vies.
     * @param playerLives Le nouveau nombre de vies, borné entre MIN et MAX.
     */
    public void setPlayerLives(int playerLives) {
        this.playerLives = Math.max(MIN_PLAYER_LIVES, Math.min(MAX_PLAYER_LIVES, playerLives));
    }

    /**
     * Configure la durée limite.
     * @param durationMinutes Limite de temps (en minutes).
     */
    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = Math.max(MIN_DURATION_MINUTES, Math.min(MAX_DURATION_MINUTES, durationMinutes));
    }

    /**
     * @return Le type de carte jouée (avec ou sans obstacles destructibles).
     */
    public MapTypeOption getMapType() { return mapType; }

    /**
     * Configure le choix de l'état structurel du terrain.
     * @param mapType Enum stipulant si oui ou non la partie inclut des obstacles cassables.
     */
    public void setMapType(MapTypeOption mapType) { this.mapType = mapType; }

    /**
     * Permet la modification granulaire des paramètres d'un bot défini selon son index.
     * @param index L'index (de 0 à MAX_BOTS-1) désignant le bot à modifier.
     * @return L'instance {@link BotConfig} pour la modification (difficulté, type).
     *         Retourne null si l'indexé est en-dehors des dimensions tolérées.
     */
    public BotConfig getBotConfig(int index) {
        if (index >= 0 && index < botConfigs.size()) {
            return botConfigs.get(index);
        }
        return null;
    }
}

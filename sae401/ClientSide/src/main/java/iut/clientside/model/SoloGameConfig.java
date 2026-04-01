package iut.clientside.model;

import java.util.ArrayList;
import java.util.List;

public class SoloGameConfig {
    public static final int MAX_BOTS = 3;
    public static final int MIN_PLAYER_LIVES = 1;
    public static final int MAX_PLAYER_LIVES = 3;
    public static final int MIN_DURATION_MINUTES = 2;
    public static final int MAX_DURATION_MINUTES = 20;

    public enum BotDifficultyOption {
        EASY,
        MEDIUM,
        HARD
    }

    public enum BotTypeOption {
        SAFE,
        AGGRESSIVE,
        STEALER,
        RANDOM,
        Q_LEARNING
    }

    public enum MapTypeOption {
        WITHOUT_BREAKABLE_WALLS,
        WITH_BREAKABLE_WALLS
    }

    public static class BotConfig {
        private BotDifficultyOption difficulty;
        private BotTypeOption type;

        public BotConfig(BotDifficultyOption difficulty, BotTypeOption type) {
            this.difficulty = difficulty;
            this.type = type;
        }

        public BotDifficultyOption getDifficulty() {
            return difficulty;
        }

        public void setDifficulty(BotDifficultyOption difficulty) {
            this.difficulty = difficulty;
        }

        public BotTypeOption getType() {
            return type;
        }

        public void setType(BotTypeOption type) {
            this.type = type;
        }
    }

    private static SoloGameConfig instance;

    private int botCount = 0;
    private int playerLives = 3;
    private int durationMinutes = 3;
    private MapTypeOption mapType = MapTypeOption.WITH_BREAKABLE_WALLS;
    private final List<BotConfig> botConfigs = new ArrayList<>();

    private SoloGameConfig() {
        for (int i = 0; i < MAX_BOTS; i++) {
            botConfigs.add(new BotConfig(BotDifficultyOption.MEDIUM, BotTypeOption.SAFE));
        }
    }

    public static SoloGameConfig getInstance() {
        if (instance == null) {
            instance = new SoloGameConfig();
        }
        return instance;
    }

    public int getBotCount() {
        return botCount;
    }

    public void setBotCount(int botCount) {
        this.botCount = Math.max(0, Math.min(MAX_BOTS, botCount));
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public int getPlayerLives() {
        return playerLives;
    }

    public void setPlayerLives(int playerLives) {
        this.playerLives = Math.max(MIN_PLAYER_LIVES, Math.min(MAX_PLAYER_LIVES, playerLives));
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = Math.max(MIN_DURATION_MINUTES, Math.min(MAX_DURATION_MINUTES, durationMinutes));
    }

    public MapTypeOption getMapType() {
        return mapType;
    }

    public void setMapType(MapTypeOption mapType) {
        this.mapType = mapType;
    }

    public List<BotConfig> getBotConfigs() {
        return botConfigs;
    }
}

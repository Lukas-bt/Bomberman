package iut.clientside.controller;

import iut.clientside.model.PlayerConfig;
import javafx.scene.media.AudioClip;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class SoundEffectManager {

    private static final Logger LOGGER = Logger.getLogger(SoundEffectManager.class.getName());
    private static final Map<String, AudioClip> CLIPS = new HashMap<>();

    private static final String BOMB_PLACE = "bomb_place";
    private static final String BOMB_EXPLOSION = "bomb_explosion";
    private static final String PLAYER_DEATH = "player_death";
    private static boolean loaded;

    private SoundEffectManager() {
    }

    public static void playBombPlaced() {
        play(BOMB_PLACE);
    }

    public static void playBombExplosion() {
        play(BOMB_EXPLOSION);
    }

    public static void playPlayerDeath() {
        play(PLAYER_DEATH);
    }

    private static void play(String key) {
        ensureLoaded();
        PlayerConfig config = PlayerConfig.getInstance();
        AudioClip clip = CLIPS.get(key);
        if (clip == null) {
            return;
        }
        if (!shouldPlay(config, clip != null)) {
            return;
        }

        clip.play(computeNormalizedVolume(config));
    }

    static boolean shouldPlay(PlayerConfig config, boolean clipAvailable) {
        return config != null && !config.isMuted() && clipAvailable;
    }

    static double computeNormalizedVolume(PlayerConfig config) {
        if (config == null) {
            return 1.0;
        }
        return Math.max(0.0, Math.min(1.0, config.getSfxVolume() / 100.0));
    }

    private static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        charger(BOMB_PLACE, "/iut/clientside/sounds/bomb_place.wav");
        charger(BOMB_EXPLOSION, "/iut/clientside/sounds/bomb_explosion.wav");
        charger(PLAYER_DEATH, "/iut/clientside/sounds/player_death.wav");
        loaded = true;
    }

    private static void charger(String key, String path) {
        URL url = SoundEffectManager.class.getResource(path);
        if (url == null) {
            LOGGER.log(Level.WARNING, "Sound not found: {0}", path);
            return;
        }

        try {
            CLIPS.put(key, new AudioClip(url.toExternalForm()));
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "Cannot load sound: " + path, ex);
        }
    }
}


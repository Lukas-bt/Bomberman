package iut.clientside.controller;

import iut.clientside.model.PlayerConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundEffectManagerTest {

    @AfterEach
    void restoreDefaults() {
        PlayerConfig config = PlayerConfig.getInstance();
        config.setMuted(false);
        config.setSfxVolume(100);
    }

    @Test
    void computeNormalizedVolume_usesSfxVolumePercent() {
        PlayerConfig config = PlayerConfig.getInstance();
        config.setSfxVolume(75);

        assertEquals(0.75, SoundEffectManager.computeNormalizedVolume(config), 0.0001);
    }

    @Test
    void computeNormalizedVolume_clampsOutOfRangeValues() {
        PlayerConfig config = PlayerConfig.getInstance();

        config.setSfxVolume(-20);
        assertEquals(0.0, SoundEffectManager.computeNormalizedVolume(config), 0.0001);

        config.setSfxVolume(200);
        assertEquals(1.0, SoundEffectManager.computeNormalizedVolume(config), 0.0001);
    }

    @Test
    void shouldPlay_returnsFalseWhenMuted() {
        PlayerConfig config = PlayerConfig.getInstance();
        config.setMuted(true);

        assertFalse(SoundEffectManager.shouldPlay(config, true));
    }

    @Test
    void shouldPlay_returnsFalseWhenClipMissing() {
        PlayerConfig config = PlayerConfig.getInstance();
        config.setMuted(false);

        assertFalse(SoundEffectManager.shouldPlay(config, false));
    }

    @Test
    void shouldPlay_returnsTrueWhenReady() {
        PlayerConfig config = PlayerConfig.getInstance();
        config.setMuted(false);

        assertTrue(SoundEffectManager.shouldPlay(config, true));
    }
}


package iut.clientside.controller;

import iut.clientside.model.PlayerConfig;
import javafx.scene.media.AudioClip;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Gestionnaire utilitaire et centralisé pour les effets sonores (SFX) du jeu côté client.
 * Assure le chargement paresseux (lazy loading), la mise en cache et la lecture
 * des clips audio, tout en respectant la configuration locale du joueur (volume, jeu muet).
 */
public final class SoundEffectManager {

    private static final Logger LOGGER = Logger.getLogger(SoundEffectManager.class.getName());
    
    /** Cache des clips audio chargés, indexés par leur nom de clé. */
    private static final Map<String, AudioClip> CLIPS = new HashMap<>();

    private static final String BOMB_PLACE = "bomb_place";
    private static final String BOMB_EXPLOSION = "bomb_explosion";
    private static final String PLAYER_DEATH = "player_death";
    
    /** Indique si les ressources sonores ont déjà été chargées en mémoire. */
    private static boolean loaded;

    /** Constructeur fermé empêchant l'instanciation de cette classe utilitaire. */
    private SoundEffectManager() {
    }

    /**
     * Tente de lire le son correspondant à la pose d'une bombe sur le plateau.
     */
    public static void playBombPlaced() {
        play(BOMB_PLACE);
    }

    /**
     * Tente de lire le son correspondant à l'explosion violente d'une bombe.
     */
    public static void playBombExplosion() {
        play(BOMB_EXPLOSION);
    }

    /**
     * Tente de lire le son de défaite déclenché par la mort du joueur.
     */
    public static void playPlayerDeath() {
        play(PLAYER_DEATH);
    }

    /**
     * Méthode générique pour jouer un son donné depuis le cache.
     * Effectue une vérification pour s'assurer que le joueur n'a pas mis le jeu en sourdine
     * avant de configurer le volume calculé par rapport aux préférences joueur.
     * @param key L'identifiant (clé) du clip audio à jouer.
     */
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

    /**
     * Détermine si le son doit être joué en fonction de la configuration du joueur.
     * Le paramètre isMuted (silence optionnel pour le confort du joueur) a priorité.
     * @param config Objet singleton regroupant la configuration locale du joueur.
     * @param clipAvailable Indique si le fichier son requis a bien été chargé.
     * @return true si le son n'est pas sourdine, faux sinon.
     */
    static boolean shouldPlay(PlayerConfig config, boolean clipAvailable) {
        return config != null && !config.isMuted() && clipAvailable;
    }

    /**
     * Calcule un volume normalisé sur une échelle de 0.0 à 1.0 (nécessité par les API JavaFX AudioClip).
     * @param config Configuration locale contenant le volume en niveau "chiffre standard" (0 à 100).
     * @return Le double du volume entre 0.0 et 1.0.
     */
    static double computeNormalizedVolume(PlayerConfig config) {
        if (config == null) {
            return 1.0;
        }
        return Math.max(0.0, Math.min(1.0, config.getSfxVolume() / 100.0));
    }

    /**
     * Charge toutes les ressources audio si ce n'est pas encore fait.
     * Cette méthode est synchronisée pour prévenir des comportements imprévus avec
     * divers threads essayant tous potentiellement de lancer un premier SFX à la fois.
     */
    private static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        charger(BOMB_PLACE, "/iut/clientside/sounds/bomb_place.wav");
        charger(BOMB_EXPLOSION, "/iut/clientside/sounds/bomb_explosion.wav");
        charger(PLAYER_DEATH, "/iut/clientside/sounds/player_death.wav");
        loaded = true;
    }

    /**
     * Tente de repérer, charger un fichier `.wav` sous forme de ressource système pour 
     * peupler le dictionnaire de cache permanent des AudioClip.
     * @param key L'identifiant (clé constante) du fichier audio.
     * @param path Le chemin système pointé dans /src/main/resources/.../sounds.
     */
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


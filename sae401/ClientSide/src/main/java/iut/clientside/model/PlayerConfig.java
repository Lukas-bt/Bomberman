package iut.clientside.model;

import java.util.Random;

/**
 * Singleton gérant la configuration globale du joueur pour le client local.
 * Cette classe conserve en mémoire les préférences du joueur durant toute l'exécution
 * (pseudo, volume audio, plein écran, sprite choisi, etc.).
 */
public class PlayerConfig {

    /** Instance unique du Singleton */
    private static PlayerConfig instance;

    /** Nombre maximum de personnages/sprites disponibles */
    public static final int NB_CHARACTERS = 34;

    /** 
     * Banque de pseudos par défaut pour la génération d'un nom aléatoire.
     */
    private static final String[] BANK_PSEUDOS = {
            "Kaboom", "Pyro", "Nitro", "Sparky", "Boomer",
            "Blast", "Dynamite", "Rocket", "TNT", "Creeper",
            "Banzai", "Cortex", "Nova", "Flash", "Bomber"
    };

    private String pseudo;
    private String selectedSprite = "0";
    private int musicVolume = 100;
    private int sfxVolume = 100;
    private boolean muted = false;
    private boolean fullscreen = false;
    private String currentLobbyName;

    /**
     * Constructeur privé empêchant l'instanciation multiple.
     * Initialise automatiquement le joueur avec un pseudo aléatoire combiné à un suffixe numérique.
     */
    private PlayerConfig() {
        Random rand = new Random();
        String nomChoisi = BANK_PSEUDOS[rand.nextInt(BANK_PSEUDOS.length)];
        int numeroAleatoire = rand.nextInt(100); // Un nombre entre 0 et 99
        this.pseudo = nomChoisi + numeroAleatoire;
    }

    /**
     * Retourne l'instance unique de la configuration joueur, la crée si nécessaire.
     *
     * @return L'instance Singleton de PlayerConfig.
     */
    public static PlayerConfig getInstance() {
        if (instance == null) instance = new PlayerConfig();
        return instance;
    }

    // --- Getters / Setters ---

    /** @return Le pseudo actuel du joueur. */
    public String getPseudo() { return pseudo; }
    /** @param pseudo Le nouveau pseudo à attribuer. */
    public void setPseudo(String pseudo) { this.pseudo = pseudo; }

    /** @return L'ID (String) du sprite/personnage sélectionné. */
    public String getSelectedSprite() { return selectedSprite; }
    /** @param s L'ID du sprite à sélectionner. */
    public void setSelectedSprite(String s) { this.selectedSprite = s; }

    /** @return Le volume actuel de la musique (0-100). */
    public int getMusicVolume() { return musicVolume; }
    /** @param v Le nouveau volume de la musique. */
    public void setMusicVolume(int v) { this.musicVolume = v; }

    /**
     * @return Le volume actuel des effets sonores (Sound Effects) (0-100).
     */
    public int getSfxVolume() { return sfxVolume; }

    /**
     * @param v Le nouveau volume affectant le système SFX.
     */
    public void setSfxVolume(int v) { this.sfxVolume = v; }

    /**
     * @return true si l'application est placée en mode sourdine, false sinon.
     */
    public boolean isMuted() { return muted; }

    /**
     * @param muted Mettre à true coupe le son global, false le rétablit.
     */
    public void setMuted(boolean muted) { this.muted = muted; }

    /**
     * @return true si la fenêtre est configurée pour occuper le plein écran, false en fenêtré.
     */
    public boolean isFullscreen() { return fullscreen; }

    /**
     * @param f Mettre à true force le mode plein écran pour le client.
     */
    public void setFullscreen(boolean f) { this.fullscreen = f; }

    /**
     * @return Le nom du lobby dans lequel le joueur se trouve actuellement (lors d'une session multijoueur).
     */
    public String getCurrentLobbyName() { return currentLobbyName; }

    /**
     * Définit le nom de la salle réseau active du joueur.
     * @param currentLobbyName Le nom officiel du lobby distant.
     */
    public void setCurrentLobbyName(String currentLobbyName) { this.currentLobbyName = currentLobbyName; }
}
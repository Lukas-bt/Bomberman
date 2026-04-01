package iut.clientside.model;

public class PlayerConfig {
    private static PlayerConfig instance;

    public static final int NB_CHARACTERS = 34;

    private static final String[] BANK_PSEUDOS = {
            "Kaboom", "Pyro", "Nitro", "Sparky", "Boomer",
            "Blast", "Dynamite", "Rocket", "TNT", "Creeper",
            "Banzai", "Cortex", "Nova", "Flash", "Bomber"
    };

    private String selectedSprite = "0";
    private int musicVolume = 100;
    private int sfxVolume = 100;
    private boolean muted = false;
    private boolean fullscreen = false;

    private PlayerConfig() {
        // 🎲 3. Au lancement du jeu, on pioche un nom aléatoire !
        Random rand = new Random();
        String nomChoisi = BANK_PSEUDOS[rand.nextInt(BANK_PSEUDOS.length)];
        int numeroAleatoire = rand.nextInt(1000); // Un nombre entre 0 et 999

        // Résultat : "Nitro402" ou "Boomer7"
        this.pseudo = nomChoisi + numeroAleatoire;
    }

    public static PlayerConfig getInstance() {
        if (instance == null) instance = new PlayerConfig();
        return instance;
    }

    // Getters / Setters
    public String getPseudo()                   { return pseudo; }
    public void setPseudo(String pseudo)        { this.pseudo = pseudo; }
    public String getSelectedSprite()           { return selectedSprite; }
    public void setSelectedSprite(String s)     { this.selectedSprite = s; }
    public int getMusicVolume()                 { return musicVolume; }
    public void setMusicVolume(int v)           { this.musicVolume = v; }
    public int getSfxVolume()                   { return sfxVolume; }
    public void setSfxVolume(int v)             { this.sfxVolume = v; }
    public boolean isMuted()                    { return muted; }
    public void setMuted(boolean muted)         { this.muted = muted; }
    public boolean isFullscreen()               { return fullscreen; }
    public void setFullscreen(boolean f)        { this.fullscreen = f; }
}
package iut.clientside.model;

public class PlayerConfig {
    private static PlayerConfig instance;

    public static final int NB_CHARACTERS = 34;
    private String pseudo = "Player";
    private String selectedSprite = "default";
    private int musicVolume = 100;
    private int sfxVolume = 100;
    private boolean muted = false;
    private boolean fullscreen = false;

    private PlayerConfig() {}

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
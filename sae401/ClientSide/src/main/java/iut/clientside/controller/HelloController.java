package iut.clientside.controller;

import iut.clientside.model.PlayerConfig;
import iut.clientside.model.SoloGameConfig;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

/**
 * Contrôleur principal de la vue d'accueil "Menu Principal" (helloView.fxml).
 * Fait le lien entre l'UI du menu (boutons, sliders, listes déroulantes) 
 * et la logique des préférences utilisateur ou la configuration de partie solo.
 */
public class HelloController {

    /** Panneau racine qui contient tous les éléments du menu. */
    @FXML
    private StackPane racinePane;
    @FXML
    private MediaView mediaViewFond;

    @FXML
    private VBox settingsPanel;
    @FXML
    private VBox soloConfigPanel;

    @FXML
    private TextField pseudoField;
    @FXML
    private FlowPane spriteContainer;
    @FXML
    private ImageView spritePreview;
    @FXML
    private Label spriteNameLabel;
    @FXML
    private Slider musicSlider;
    @FXML
    private Label musicLabel;
    @FXML
    private Slider sfxSlider;
    @FXML
    private Label sfxLabel;
    @FXML
    private CheckBox mutedCheck;
    @FXML
    private CheckBox fullscreenCheck;

    @FXML
    private Label botCountLabel;
    @FXML
    private Spinner<Integer> durationSpinner;
    @FXML
    private ComboBox<String> mapTypeCombo;
    @FXML
    private HBox botRow1;
    @FXML
    private HBox botRow2;
    @FXML
    private HBox botRow3;
    @FXML
    private ComboBox<String> bot1DifficultyCombo;
    @FXML
    private ComboBox<String> bot1TypeCombo;
    @FXML
    private ComboBox<String> bot2DifficultyCombo;
    @FXML
    private ComboBox<String> bot2TypeCombo;
    @FXML
    private ComboBox<String> bot3DifficultyCombo;
    @FXML
    private ComboBox<String> bot3TypeCombo;
    @FXML
    private Button lives1Button;
    @FXML
    private Button lives2Button;
    /**
     * Bouton pour définir le nombre de vies à 3 en mode solo.
     */
    @FXML
    private Button lives3Button;

    /** Le sprite sélectionné par l'utilisateur. */
    private String selectedSprite;

    /** Indique si les écouteurs d'événements ont déjà été ajoutés. */
    private boolean listenersAdded = false;

    /** Indique si l'interface du mode solo a été initialisée. */
    private boolean soloUiInitialized = false;

    /** Le nombre de bots sélectionnés pour le mode solo. */
    private int soloBotCount = 0;

    /** Le nombre de vies sélectionné pour le mode solo (par défaut 3). */
    private int soloLives = 3;

    /** Le lecteur multimédia pour la vidéo de fond. */
    private MediaPlayer mediaPlayer;

    /**
     * Initialise le contrôleur.
     * Configure et lance la lecture de la vidéo de fond de la page d'accueil.
     */
    @FXML
    public void initialize() {
        mediaPlayer = ViewControllerHelper.configurerFondVideo(
                this,
                "/iut/clientside/media/MainPage.mp4",
                mediaViewFond,
                racinePane
        );
    }

    /**
     * Initialise l'interface de configuration du mode solo la première fois qu'elle est requise.
     * Configure le spinner de durée, les choix de carte, et les options des bots.
     */
    private void initSoloUiIfNeeded() {
        if (soloUiInitialized) {
            return;
        }

        durationSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                SoloGameConfig.MIN_DURATION_MINUTES,
                SoloGameConfig.MAX_DURATION_MINUTES,
                3
        ));

        mapTypeCombo.setItems(FXCollections.observableArrayList(
                "Avec blocs destructibles",
                "Sans blocs destructibles"
        ));

        var difficultyItems = FXCollections.observableArrayList("EASY", "MEDIUM", "HARD");
        var typeItems = FXCollections.observableArrayList("SAFE", "AGGRESSIVE", "STEALER", "RANDOM");

        bot1DifficultyCombo.setItems(difficultyItems);
        bot2DifficultyCombo.setItems(difficultyItems);
        bot3DifficultyCombo.setItems(difficultyItems);
        bot1TypeCombo.setItems(typeItems);
        bot2TypeCombo.setItems(typeItems);
        bot3TypeCombo.setItems(typeItems);

        soloUiInitialized = true;
    }

    /**
     * Ouvre ou ferme le panneau des paramètres.
     * Charge les paramètres actuels du joueur et configure les écouteurs.
     */
    @FXML
    protected void openSettings() {
        if (settingsPanel.isVisible()) {
            closeSettingsPanel();
            return;
        }

        closeSoloConfigPanel();

        PlayerConfig config = PlayerConfig.getInstance();
        pseudoField.setText(config.getPseudo());
        selectedSprite = config.getSelectedSprite();
        musicSlider.setValue(config.getMusicVolume());
        sfxSlider.setValue(config.getSfxVolume());
        mutedCheck.setSelected(config.isMuted());
        fullscreenCheck.setSelected(config.isFullscreen());

        if (!listenersAdded) {
            musicSlider.valueProperty().addListener((obs, old, val) -> musicLabel.setText(String.valueOf(val.intValue())));
            sfxSlider.valueProperty().addListener((obs, old, val) -> sfxLabel.setText(String.valueOf(val.intValue())));
            listenersAdded = true;
        }

        musicLabel.setText(String.valueOf(config.getMusicVolume()));
        sfxLabel.setText(String.valueOf(config.getSfxVolume()));

        spriteContainer.getChildren().clear();
        loadSprites();

        settingsPanel.setVisible(true);
        settingsPanel.setManaged(true);
        settingsPanel.prefWidthProperty().bind(racinePane.widthProperty().multiply(0.50));
    }

    /**
     * Ouvre ou ferme le panneau de configuration du mode solo.
     * Bascule la visibilité et s'assure que le menu de configuration est initialisé.
     */
    @FXML
    protected void openSoloConfig() {
        initSoloUiIfNeeded();

        if (soloConfigPanel.isVisible()) {
            closeSoloConfigPanel();
            return;
        }

        closeSettingsPanel();
        loadSoloConfigToUi();

        soloConfigPanel.setVisible(true);
        soloConfigPanel.setManaged(true);
        soloConfigPanel.prefWidthProperty().bind(racinePane.widthProperty().multiply(0.50));
    }

    /**
     * Charge les paramètres actuels du mode solo dans les composants de l'interface utilisateur.
     */
    private void loadSoloConfigToUi() {
        SoloGameConfig config = SoloGameConfig.getInstance();

        soloBotCount = config.getBotCount();
        soloLives = config.getPlayerLives();
        durationSpinner.getValueFactory().setValue(config.getDurationMinutes());

        if (config.getMapType() == SoloGameConfig.MapTypeOption.WITH_BREAKABLE_WALLS) {
            mapTypeCombo.setValue("Avec blocs destructibles");
        } else {
            mapTypeCombo.setValue("Sans blocs destructibles");
        }

        var bots = config.getBotConfigs();
        bot1DifficultyCombo.setValue(bots.get(0).getDifficulty().name());
        bot1TypeCombo.setValue(bots.get(0).getType().name());
        bot2DifficultyCombo.setValue(bots.get(1).getDifficulty().name());
        bot2TypeCombo.setValue(bots.get(1).getType().name());
        bot3DifficultyCombo.setValue(bots.get(2).getDifficulty().name());
        bot3TypeCombo.setValue(bots.get(2).getType().name());

        updateBotRowsVisibility();
        updateLivesButtonsStyle();
    }

    /**
     * Sauvegarde les paramètres de l'interface utilisateur dans la configuration du jeu solo.
     */
    private void saveSoloConfigFromUi() {
        SoloGameConfig config = SoloGameConfig.getInstance();
        config.setBotCount(soloBotCount);
        config.setPlayerLives(soloLives);
        config.setDurationMinutes(durationSpinner.getValue());

        if ("Sans blocs destructibles".equals(mapTypeCombo.getValue())) {
            config.setMapType(SoloGameConfig.MapTypeOption.WITHOUT_BREAKABLE_WALLS);
        } else {
            config.setMapType(SoloGameConfig.MapTypeOption.WITH_BREAKABLE_WALLS);
        }

        config.getBotConfigs().get(0).setDifficulty(SoloGameConfig.BotDifficultyOption.valueOf(bot1DifficultyCombo.getValue()));
        config.getBotConfigs().get(0).setType(SoloGameConfig.BotTypeOption.valueOf(bot1TypeCombo.getValue()));
        config.getBotConfigs().get(1).setDifficulty(SoloGameConfig.BotDifficultyOption.valueOf(bot2DifficultyCombo.getValue()));
        config.getBotConfigs().get(1).setType(SoloGameConfig.BotTypeOption.valueOf(bot2TypeCombo.getValue()));
        config.getBotConfigs().get(2).setDifficulty(SoloGameConfig.BotDifficultyOption.valueOf(bot3DifficultyCombo.getValue()));
        config.getBotConfigs().get(2).setType(SoloGameConfig.BotTypeOption.valueOf(bot3TypeCombo.getValue()));
    }

    /**
     * Met à jour la visibilité des lignes de configuration des bots en fonction du nombre de bots sélectionné.
     */
    private void updateBotRowsVisibility() {
        botCountLabel.setText("Bots : " + soloBotCount + " / " + SoloGameConfig.MAX_BOTS);
        setRowVisible(botRow1, soloBotCount >= 1);
        setRowVisible(botRow2, soloBotCount >= 2);
        setRowVisible(botRow3, soloBotCount >= 3);
    }

    /**
     * Définit la visibilité et la gestion de l'espace d'une ligne de sélection de bot.
     * @param row La ligne (HBox) à afficher ou masquer.
     * @param visible true pour afficher, false pour masquer.
     */
    private void setRowVisible(HBox row, boolean visible) {
        row.setVisible(visible);
        row.setManaged(visible);
    }

    /**
     * Met à jour le style visuel des boutons de sélection du nombre de vies.
     */
    private void updateLivesButtonsStyle() {
        setLivesButtonStyle(lives1Button, soloLives == 1);
        setLivesButtonStyle(lives2Button, soloLives == 2);
        setLivesButtonStyle(lives3Button, soloLives == 3);
    }

    /**
     * Applique les classes CSS "active" ou enlève la classe "active" selon l'état du bouton.
     * @param button Le bouton de sélection de vies (peut être null).
     * @param active true si le bouton représente le nombre de vies actuellement choisi.
     */
    private void setLivesButtonStyle(Button button, boolean active) {
        if (button == null) {
            return;
        }
        if (active) {
            button.setStyle("-fx-background-color: #ffcc00; -fx-text-fill: #111111; -fx-font-weight: bold; -fx-padding: 6 12 6 12;");
        } else {
            button.setStyle("-fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #cccccc; -fx-padding: 6 12 6 12;");
        }
    }

    /**
     * Définit le nombre de vies du joueur à 1 et met à jour l'interface.
     */
    @FXML
    private void handleLives1() {
        soloLives = 1;
        updateLivesButtonsStyle();
    }

    /**
     * Définit le nombre de vies du joueur à 2 et met à jour l'interface.
     */
    @FXML
    private void handleLives2() {
        soloLives = 2;
        updateLivesButtonsStyle();
    }

    /**
     * Définit le nombre de vies du joueur à 3 et met à jour l'interface.
     */
    @FXML
    private void handleLives3() {
        soloLives = 3;
        updateLivesButtonsStyle();
    }

    /**
     * Incrémente le nombre de bots (jusqu'au maximum autorisé) et met à jour l'interface.
     */
    @FXML
    private void handleAddBot() {
        if (soloBotCount < SoloGameConfig.MAX_BOTS) {
            soloBotCount++;
            updateBotRowsVisibility();
        }
    }

    /**
     * Décrémente le nombre de bots (au minimum 0) et met à jour l'interface.
     */
    @FXML
    private void handleRemoveBot() {
        if (soloBotCount > 0) {
            soloBotCount--;
            updateBotRowsVisibility();
        }
    }

    /**
     * Charge les différents sprites disponibles pour le joueur.
     * Met également en évidence le sprite actuellement sélectionné.
     */
    private void loadSprites() {
        for (int i = 0; i < PlayerConfig.NB_CHARACTERS; i++) {
            String path = "/iut/clientside/output/characters/" + i + "/S_0.png";
            URL url = getClass().getResource(path);
            if (url == null) {
                continue;
            }

            Image image = new Image(url.toExternalForm());
            ImageView iv = new ImageView(image);
            iv.setFitWidth(40);
            iv.setFitHeight(40);
            iv.setPreserveRatio(true);
            iv.setCursor(Cursor.HAND);
            iv.setStyle("-fx-effect: dropshadow(gaussian, transparent, 4, 0, 0, 0);");

            final int index = i;
            iv.setOnMouseClicked(e -> selectSprite(String.valueOf(index), iv, image));

            if (String.valueOf(i).equals(selectedSprite)) {
                iv.setStyle("-fx-effect: dropshadow(gaussian, #ffcc00, 8, 0.8, 0, 0);");
                spritePreview.setImage(image);
                spriteNameLabel.setText("Personnage " + i);
            }

            spriteContainer.getChildren().add(iv);
        }
    }

    /**
     * Sélectionne le sprite cliqué, met en évidence l'imageView et à jour l'aperçu.
     * @param name Le nom/index du sprite.
     * @param clicked Le noeud ImageView cliqué.
     * @param image L'image du sprite.
     */
    private void selectSprite(String name, ImageView clicked, Image image) {
        spriteContainer.getChildren().forEach(node -> node.setStyle("-fx-effect: dropshadow(gaussian, transparent, 4, 0, 0, 0);"));
        clicked.setStyle("-fx-effect: dropshadow(gaussian, #ffcc00, 8, 0.8, 0, 0);");
        selectedSprite = name;
        spritePreview.setImage(image);
        spriteNameLabel.setText("Personnage " + name);
    }

    /**
     * Sauvegarde les paramètres généraux (pseudo, volume, sprite, plein écran),
     * puis applique et ferme le panneau. Affiche une alerte si le pseudo est invalide.
     */
    @FXML
    private void handleSave() {
        String pseudo = pseudoField.getText().trim();
        if (pseudo.isEmpty() || pseudo.length() > 16) {
            new Alert(Alert.AlertType.WARNING, "Le pseudo doit faire entre 1 et 16 caractères.").showAndWait();
            return;
        }

        PlayerConfig config = PlayerConfig.getInstance();
        config.setPseudo(pseudo);
        config.setSelectedSprite(selectedSprite);
        config.setMusicVolume((int) musicSlider.getValue());
        config.setSfxVolume((int) sfxSlider.getValue());
        config.setMuted(mutedCheck.isSelected());
        config.setFullscreen(fullscreenCheck.isSelected());

        if (racinePane != null && racinePane.getScene() != null) {
            Stage currentStage = (Stage) racinePane.getScene().getWindow();
            currentStage.setFullScreen(config.isFullscreen());
        } else {
            System.err.println("Impossible d'appliquer le plein écran : Stage non trouvé.");
        }

        closeSettingsPanel();
    }

    /**
     * Annule les modifications et ferme le panneau des paramètres.
     */
    @FXML
    private void handleCancel() {
        closeSettingsPanel();
    }

    /**
     * Ferme le panneau des paramètres généraux en masquant la vue.
     */
    private void closeSettingsPanel() {
        settingsPanel.setVisible(false);
        settingsPanel.setManaged(false);
    }

    /**
     * Annule la configuration du jeu solo.
     */
    @FXML
    private void handleSoloCancel() {
        closeSoloConfigPanel();
    }

    /**
     * Ferme le panneau de configuration du jeu solo.
     */
    private void closeSoloConfigPanel() {
        soloConfigPanel.setVisible(false);
        soloConfigPanel.setManaged(false);
    }

    /**
     * Sauvegarde la configuration solo, puis lance le jeu localement.
     */
    @FXML
    private void handleSoloLaunch() {
        try {
            saveSoloConfigFromUi();
            closeSoloConfigPanel();
            stoperVideo();
            changerScene("/iut/clientside/jeuView.fxml");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Quitte l'application de jeu et arrête la plateforme JavaFX.
     */
    @FXML
    protected void quitterJeu() {
        Platform.exit();
        System.exit(0);
    }

    /**
     * Change la scène pour lancer la page du Lobby (multijoueur).
     */
    @FXML
    private void lancerLobby() {
        try {
            stoperVideo();
            changerScene("/iut/clientside/lobbyView.fxml");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Arrête la lecture vidéo en fond et libère l'instance mediaPlayer.
     */
    private void stoperVideo() {
        ViewControllerHelper.stoperVideo(mediaPlayer);
        mediaPlayer = null;
    }

    /**
     * Change la scène de l'application (bascule vers une nouvelle vue FXML).
     * @param fxmlPath Le chemin vers le fichier FXML de la nouvelle scène.
     * @throws IOException Si le chargement du fichier FXML échoue.
     */
    private void changerScene(String fxmlPath) throws IOException {
        if (racinePane == null || racinePane.getScene() == null) {
            return;
        }

        Stage stage = (Stage) racinePane.getScene().getWindow();
        double targetWidth = Math.max(stage.getWidth(), 1280);
        double targetHeight = Math.max(stage.getHeight(), 720);
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource(fxmlPath));
        Scene scene = new Scene(fxmlLoader.load(), targetWidth, targetHeight);
        stage.setScene(scene);
        stage.setFullScreen(PlayerConfig.getInstance().isFullscreen());

        if (fxmlPath.contains("jeuView")) {
            JeuController controller = fxmlLoader.getController();
            controller.initKeyboard(scene);
        }
    }

    /**
     * Lance le processus de configuration du jeu solo (bouton "JOUER EN SOLO").
     */
    @FXML
    private void lancerJeuSolo() {
        openSoloConfig();
    }
}

package iut.clientside.controller;

import iut.clientside.model.PlayerConfig;
import javafx.fxml.FXML;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;

import java.net.URL;

public class SettingsController {

    @FXML private TextField  pseudoField;
    @FXML private FlowPane   spriteContainer;
    @FXML private ImageView  spritePreview;
    @FXML private Label      spriteNameLabel;

    @FXML private Slider     musicSlider;
    @FXML private Label      musicLabel;
    @FXML private Slider     sfxSlider;
    @FXML private Label      sfxLabel;
    @FXML private CheckBox   mutedCheck;
    @FXML private CheckBox   fullscreenCheck;

    private String selectedSprite;

    @FXML
    public void initialize() {
        PlayerConfig config = PlayerConfig.getInstance();

        // Pré-remplir les champs
        pseudoField.setText(config.getPseudo());
        selectedSprite = config.getSelectedSprite();
        musicSlider.setValue(config.getMusicVolume());
        sfxSlider.setValue(config.getSfxVolume());
        mutedCheck.setSelected(config.isMuted());
        fullscreenCheck.setSelected(config.isFullscreen());

        // Lier les labels aux sliders en temps réel
        musicSlider.valueProperty().addListener(
            (obs, old, val) -> musicLabel.setText(String.valueOf(val.intValue()))
        );
        sfxSlider.valueProperty().addListener(
            (obs, old, val) -> sfxLabel.setText(String.valueOf(val.intValue()))
        );

        loadSprites();
    }

    private void loadSprites() {
        for (int i = 0; i <= PlayerConfig.NB_CHARACTERS; i++) { 
            String path = "/iut/clientside/output/characters/" + i + "/S_0.png";
            URL url = getClass().getResource(path);

            if (url == null) continue; // dossier inexistant, on passe

            Image image = new Image(url.toExternalForm());
            ImageView iv = new ImageView(image);
            iv.setFitWidth(48);
            iv.setFitHeight(48);
            iv.setPreserveRatio(true);
            iv.setCursor(Cursor.HAND); // curseur main au survol

            // Bordure pour indiquer la sélection
            iv.setStyle("-fx-effect: dropshadow(gaussian, transparent, 4, 0, 0, 0);");

            final int index = i;
            iv.setOnMouseClicked(e -> selectSprite(String.valueOf(index), iv, image));

            // Mettre en avant le sprite déjà sélectionné au chargement
            if (String.valueOf(i).equals(selectedSprite)) {
                iv.setStyle("-fx-effect: dropshadow(gaussian, #ffcc00, 8, 0.8, 0, 0);");
                spritePreview.setImage(image);
                spriteNameLabel.setText("Personnage " + i);
            }

            spriteContainer.getChildren().add(iv);
        }
    }

    private void selectSprite(String name, ImageView clicked, Image image) {
        // Réinitialiser le style de tous les sprites
        spriteContainer.getChildren().forEach(node ->
            node.setStyle("-fx-effect: dropshadow(gaussian, transparent, 4, 0, 0, 0);")
        );

        // Mettre en avant le sprite cliqué
        clicked.setStyle("-fx-effect: dropshadow(gaussian, #ffcc00, 8, 0.8, 0, 0);");

        // Mettre à jour la prévisualisation
        selectedSprite = name;
        spritePreview.setImage(image);
        spriteNameLabel.setText("Personnage " + name);
    }

    private void selectSprite(String name, ImageView iv) {
        selectedSprite = name;
        spritePreview.setImage(iv.getImage());
        spriteNameLabel.setText(name);
    }

    @FXML
    private void handleSave() {
        // Validation pseudo
        String pseudo = pseudoField.getText().trim();
        if (pseudo.isEmpty() || pseudo.length() > 16) {
            // Afficher une alerte
            new Alert(Alert.AlertType.WARNING,
                "Le pseudo doit faire entre 1 et 16 caractères.")
                .showAndWait();
            return;
        }

        PlayerConfig config = PlayerConfig.getInstance();
        config.setPseudo(pseudo);
        config.setSelectedSprite(selectedSprite);
        config.setMusicVolume((int) musicSlider.getValue());
        config.setSfxVolume((int) sfxSlider.getValue());
        config.setMuted(mutedCheck.isSelected());
        config.setFullscreen(fullscreenCheck.isSelected());

        closeWindow();
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) pseudoField.getScene().getWindow();
        stage.close(); // ou switcher vers le menu principal
    }
}
package iut.clientside.controller; // Doit correspondre au dossier

import iut.clientside.HelloApplication; // Import de la classe principale
import iut.clientside.model.PlayerConfig; // Import du modèle
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;

import java.net.URL;

public class HelloController {



	@FXML private StackPane racinePane;

	@FXML private MediaView  mediaViewFond;

	@FXML private VBox       settingsPanel;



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

	private boolean listenersAdded = false;



	@FXML

	public void initialize() {

		URL videoUrl = getClass().getResource("/iut/clientside/media/MainPage.mp4");

		if (videoUrl != null) {

			Media media = new Media(videoUrl.toString());

			MediaPlayer mediaPlayer = new MediaPlayer(media);

			mediaViewFond.setMediaPlayer(mediaPlayer);

			mediaViewFond.fitWidthProperty().bind(racinePane.widthProperty());

			mediaViewFond.fitHeightProperty().bind(racinePane.heightProperty());

			mediaViewFond.setPreserveRatio(false);

			mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);

			mediaPlayer.play();

		} else {

			System.err.println("Erreur : MainPage.mp4 introuvable.");

		}

	}



	@FXML

	protected void openSettings() {

		// Si déjà ouvert → fermer et annuler

		if (settingsPanel.isVisible()) {

			closeSettingsPanel();

			return;

		}



		PlayerConfig config = PlayerConfig.getInstance();

		pseudoField.setText(config.getPseudo());

		selectedSprite = config.getSelectedSprite();

		musicSlider.setValue(config.getMusicVolume());

		sfxSlider.setValue(config.getSfxVolume());

		mutedCheck.setSelected(config.isMuted());

		fullscreenCheck.setSelected(config.isFullscreen());



		// Ajouter les listeners une seule fois

		if (!listenersAdded) {

			musicSlider.valueProperty().addListener(

					(obs, old, val) -> musicLabel.setText(String.valueOf(val.intValue()))

					);

			sfxSlider.valueProperty().addListener(

					(obs, old, val) -> sfxLabel.setText(String.valueOf(val.intValue()))

					);

			listenersAdded = true;

		}



		// Mettre à jour les labels immédiatement

		musicLabel.setText(String.valueOf(config.getMusicVolume()));

		sfxLabel.setText(String.valueOf(config.getSfxVolume()));



		spriteContainer.getChildren().clear();

		loadSprites();



		settingsPanel.setVisible(true);

		settingsPanel.prefWidthProperty().bind(

				racinePane.widthProperty().multiply(0.50)

				);

		settingsPanel.setManaged(true);

	}



	private void loadSprites() {

		for (int i = 0; i < PlayerConfig.NB_CHARACTERS; i++) {

			String path = "/iut/clientside/output/characters/" + i + "/S_0.png";

			URL url = getClass().getResource(path);

			if (url == null) continue;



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



	private void selectSprite(String name, ImageView clicked, Image image) {

		spriteContainer.getChildren().forEach(node ->

		node.setStyle("-fx-effect: dropshadow(gaussian, transparent, 4, 0, 0, 0);")

				);

		clicked.setStyle("-fx-effect: dropshadow(gaussian, #ffcc00, 8, 0.8, 0, 0);");

		selectedSprite = name;

		spritePreview.setImage(image);

		spriteNameLabel.setText("Personnage " + name);

	}



	@FXML

	private void handleSave() {

		String pseudo = pseudoField.getText().trim();

		if (pseudo.isEmpty() || pseudo.length() > 16) {

			new Alert(Alert.AlertType.WARNING,

					"Le pseudo doit faire entre 1 et 16 caractères.").showAndWait();

			return;

		}



		PlayerConfig config = PlayerConfig.getInstance();

		config.setPseudo(pseudo);

		config.setSelectedSprite(selectedSprite);

		config.setMusicVolume((int) musicSlider.getValue());

		config.setSfxVolume((int) sfxSlider.getValue());

		config.setMuted(mutedCheck.isSelected());

		config.setFullscreen(fullscreenCheck.isSelected());



		HelloApplication.getPrimaryStage()

		.setFullScreen(fullscreenCheck.isSelected());



		closeSettingsPanel();

	}



	@FXML

	private void handleCancel() {

		closeSettingsPanel();

	}



	private void closeSettingsPanel() {

		settingsPanel.setVisible(false);

		settingsPanel.setManaged(false);

	}



	@FXML

	protected void quitterJeu() {

		Platform.exit();

		System.exit(0);

	}

}
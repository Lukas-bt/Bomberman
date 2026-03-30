package iut.clientside.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URL;

public class HelloController {

    @FXML private StackPane racinePane;
    @FXML private MediaView mediaViewFond;

    @FXML
    public void initialize() {
        URL mediaUrl = getClass().getResource("/iut/clientside/media/MainPage.mp4");
        if (mediaUrl != null) {
            Media media = new Media(mediaUrl.toExternalForm());
            MediaPlayer mediaPlayer = new MediaPlayer(media);
            mediaViewFond.setMediaPlayer(mediaPlayer);

            // Correction du Zoom : on force la vidéo à s'adapter
            mediaViewFond.setPreserveRatio(true);
            mediaViewFond.fitWidthProperty().bind(racinePane.widthProperty());
            mediaViewFond.fitHeightProperty().bind(racinePane.heightProperty());

            mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            mediaPlayer.play();
        }
    }

    @FXML
    private void lancerJeuSolo() {
        System.out.println("CLIC : Bouton Solo détecté"); // Pour vérifier si le clic passe
        try {
            stoperVideo();
            URL fxmlUrl = getClass().getResource("/iut/clientside/jeuView.fxml");
            if (fxmlUrl == null) {
                System.err.println("ERREUR : /iut/clientside/jeuView.fxml introuvable !");
                return;
            }
            changerScene("/iut/clientside/jeuView.fxml");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void lancerLobby() {
        System.out.println("CLIC : Bouton Lobby détecté");
        try {
            stoperVideo();
            changerScene("/iut/clientside/lobbyView.fxml");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    @FXML
    private void openSettings() {
        try {

            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/iut/clientside/settings/Settings.fxml"));
            Scene scene = new Scene(fxmlLoader.load());
            Stage stage = new Stage();
            stage.setTitle("Configuration");
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void changerScene(String fxmlPath) throws IOException {
        if (racinePane == null || racinePane.getScene() == null) return;
        Stage stage = (Stage) racinePane.getScene().getWindow();
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource(fxmlPath));
        Scene scene = new Scene(fxmlLoader.load());
        stage.setScene(scene);

        // Si on lance le jeu, on active le clavier
        if (fxmlPath.contains("jeuView")) {
            JeuController controller = fxmlLoader.getController();
            controller.initKeyboard(scene);
        }
    }

    private void stoperVideo() {
        if (mediaViewFond != null && mediaViewFond.getMediaPlayer() != null) {
            mediaViewFond.getMediaPlayer().stop();
            mediaViewFond.getMediaPlayer().dispose();
        }
    }

    @FXML private void quitterJeu() { System.exit(0); }
}
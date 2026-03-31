package iut.clientside.controller;

import iut.clientside.ClientManager;
import iut.clientside.model.PlayerConfig;
import iut.messages.*;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URL;
import java.util.List;

public class LobbyController implements iut.clientside.Client.MessageHandler {

    @FXML private StackPane racinePane;
    @FXML private MediaView mediaViewFond;
    @FXML private ListView<String> listeArenes;

    private ObservableList<String> lobbyItems = FXCollections.observableArrayList();
    private List<String> lobbyIds;
    private List<String> lobbyNames;
    private List<Integer> maxPlayers;
    private List<Integer> currentPlayers;

    @FXML
    public void initialize() {

        listeArenes.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("-fx-background-color: transparent;");
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: white; -fx-background-color: rgba(255,255,255,0.05); -fx-font-weight: bold; -fx-padding: 10;");
                }
            }
        });

        listeArenes.setItems(lobbyItems);

        // Connect to server
        ClientManager.connect(this);

        configurerFondVideo();
    }

    @Override
    public void handleMessage(Message message) {
        Platform.runLater(() -> {
            switch (message.getType()) {
                case LOBBY_LIST:
                    LobbyListMessage lobbyList = (LobbyListMessage) message;
                    lobbyIds = lobbyList.getLobbyIds();
                    lobbyNames = lobbyList.getLobbyNames();
                    maxPlayers = lobbyList.getMaxPlayers();
                    currentPlayers = lobbyList.getCurrentPlayers();
                    updateLobbyDisplay();
                    break;
                case LOBBY_UPDATE:
                    // Handle update if needed
                    break;
                // Add other cases as needed
            }
        });
    }

    private void updateLobbyDisplay() {
        lobbyItems.clear();
        for (int i = 0; i < lobbyNames.size(); i++) {
            int current = currentPlayers != null && i < currentPlayers.size() ? currentPlayers.get(i) : 0;
            int max = maxPlayers != null && i < maxPlayers.size() ? maxPlayers.get(i) : 5;
            String display = lobbyNames.get(i) + " (" + current + "/" + max + " joueurs)";
            lobbyItems.add(display);
        }
    }

    private void configurerFondVideo() {
        URL mediaUrl = getClass().getResource("/iut/clientside/media/MainPage.mp4");
        if (mediaUrl != null) {
            Media media = new Media(mediaUrl.toExternalForm());
            MediaPlayer mediaPlayer = new MediaPlayer(media);
            mediaViewFond.setMediaPlayer(mediaPlayer);

            mediaViewFond.setPreserveRatio(true);
            mediaViewFond.fitWidthProperty().bind(racinePane.widthProperty());
            mediaViewFond.fitHeightProperty().bind(racinePane.heightProperty());

            mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            mediaPlayer.play();
        }
    }

    @FXML
    private void rejoindreArene() {
        int selectedIndex = listeArenes.getSelectionModel().getSelectedIndex();
        if (selectedIndex >= 0 && lobbyIds != null && selectedIndex < lobbyIds.size()) {
            String lobbyId = lobbyIds.get(selectedIndex);
            String playerName = PlayerConfig.getInstance().getPseudo();
            PlayerJoinMessage joinMsg = new PlayerJoinMessage(lobbyId, playerName);
            ClientManager.sendMessage(joinMsg);
            // Then transition to game or wait for confirmation
            changerDeScene("/iut/clientside/jeuView.fxml");
        }
    }

    @FXML
    private void retourMenu() {
        ClientManager.disconnect();
        changerDeScene("/iut/clientside/helloView.fxml");
    }

    private void changerDeScene(String fxmlPath) {
        try {
            stoperVideo();
            Stage stage = (Stage) racinePane.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));

            // On charge la nouvelle scène
            Scene scene = new Scene(loader.load());
            stage.setScene(scene);
            stage.setFullScreen(PlayerConfig.getInstance().isFullscreen());

            // CRUCIAL : Si on va vers le jeu, on initialise le clavier sinon ça plante ou on ne bouge pas
            if (fxmlPath.contains("jeuView")) {
                JeuController controller = loader.getController();
                controller.initKeyboard(scene);
            }
        } catch (IOException e) {
            System.err.println("Erreur de transition vers : " + fxmlPath);
            e.printStackTrace();
        }
    }

    private void stoperVideo() {
        if (mediaViewFond != null && mediaViewFond.getMediaPlayer() != null) {
            mediaViewFond.getMediaPlayer().stop();
            mediaViewFond.getMediaPlayer().dispose();
        }
    }
}
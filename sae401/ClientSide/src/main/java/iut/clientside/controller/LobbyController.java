package iut.clientside.controller;

import iut.clientside.ClientManager;
import iut.clientside.model.PlayerConfig;
import iut.clientside.network.NetworkManager;
import iut.clientside.network.NetworkObserver;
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

public class LobbyController implements NetworkObserver {

    @FXML private StackPane racinePane;
    @FXML private MediaView mediaViewFond;
    @FXML private ListView<String> listeArenes;
    @FXML private javafx.scene.control.TextField nomSalonField;
    @FXML private javafx.scene.control.TextField maxJoueursField;

    @FXML private javafx.scene.control.Button btnRejoindre;

    @FXML private javafx.scene.control.TextField pseudoField;
    private ObservableList<String> lobbyItems = FXCollections.observableArrayList();
    private List<String> lobbyIds;
    private List<String> lobbyNames;
    private List<Integer> maxPlayers;
    private List<Integer> currentPlayers;

    @FXML
    public void initialize() {
        // 1. On désactive le bouton par défaut
        btnRejoindre.setDisable(true);
        pseudoField.setText(PlayerConfig.getInstance().getPseudo());
        // 2. On écoute les clics sur la liste pour activer le bouton !
        listeArenes.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                btnRejoindre.setDisable(false); // On a cliqué sur un salon -> On active
            } else {
                btnRejoindre.setDisable(true);  // Rien n'est sélectionné -> On désactive
            }
        });

        // 3. On gère l'affichage (et on remet le fond bleu de sélection !)
        listeArenes.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                appliquerStyle(this, item, empty, isSelected());
            }

            @Override
            public void updateSelected(boolean selected) {
                super.updateSelected(selected);
                appliquerStyle(this, getItem(), isEmpty(), selected);
            }

            // Petite méthode pour éviter de répéter le code de couleur
            private void appliquerStyle(ListCell<String> cellule, String item, boolean empty, boolean selected) {
                if (empty || item == null) {
                    cellule.setText(null);
                    cellule.setStyle("-fx-background-color: transparent;");
                } else {
                    cellule.setText(item);
                    if (selected) {
                        // C'est SÉLECTIONNÉ : Fond bleu et texte blanc !
                        cellule.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10;");
                    } else {
                        // NON SÉLECTIONNÉ : Transparent
                        cellule.setStyle("-fx-text-fill: white; -fx-background-color: rgba(255,255,255,0.05); -fx-font-weight: bold; -fx-padding: 10;");
                    }
                }
            }
        });

        listeArenes.setItems(lobbyItems);

        // Connexion au serveur
        NetworkManager.getInstance().addObserver(this);
        configurerFondVideo();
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
    private void rejoindreArene() throws IOException {
        int selectedIndex = listeArenes.getSelectionModel().getSelectedIndex();

        if (selectedIndex < 0) {
            System.out.println("Erreur : Veuillez d'abord cliquer sur un salon dans la liste !");
            return; // On arrête tout
        }

        if (lobbyIds != null && selectedIndex < lobbyIds.size()) {
            String lobbyId = lobbyIds.get(selectedIndex);
            String playerName = PlayerConfig.getInstance().getPseudo();

            PlayerJoinMessage joinMsg = new PlayerJoinMessage(lobbyId, playerName);
            NetworkManager.getInstance().send(joinMsg);

            // On charge la scène de la salle d'attente
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/iut/clientside/waitingRoomView.fxml"));
            Scene scene = new Scene(loader.load());

            // On envoie le nom du salon au nouveau contrôleur !
            WaitingRoomController waitingController = loader.getController();
            waitingController.setLobbyInfo(lobbyId);

            // On affiche la scène
            Stage stage = (Stage) racinePane.getScene().getWindow();
            stage.setScene(scene);
        }
    }

    @FXML
    private void retourMenu() {
        NetworkManager.getInstance().removeObserver(this);
        changerDeScene("/iut/clientside/helloView.fxml");
    }

    @FXML
    private void creerArene() {
        String nom = nomSalonField.getText().trim();
        String maxStr = maxJoueursField.getText().trim();

        // On vérifie que les champs ne sont pas vides
        if (!nom.isEmpty() && !maxStr.isEmpty()) {
            try {
                int maxJoueurs = Integer.parseInt(maxStr);
                String pseudo = PlayerConfig.getInstance().getPseudo();

                System.out.println("CLIC : Demande de création du salon -> " + nom + " (" + maxJoueurs + " places)");

                // On crée le message. Pour l'ID du salon, on peut utiliser le nom pour l'instant.
                LobbyCreatedMessage createMsg = new LobbyCreatedMessage(nom, nom, pseudo, maxJoueurs);

                // On l'envoie !
                NetworkManager.getInstance().send(createMsg);

                // On vide les champs
                nomSalonField.clear();
                maxJoueursField.clear();

            } catch (NumberFormatException e) {
                System.out.println("Erreur : Le nombre de places doit être un chiffre.");
            }
        }
    }

    @FXML
    private void changerPseudo() {
        String nouveauPseudo = pseudoField.getText().trim();

        if (!nouveauPseudo.isEmpty()) {
            // On sauvegarde le nouveau pseudo dans la mémoire globale du joueur
            PlayerConfig.getInstance().setPseudo(nouveauPseudo);
            System.out.println("✅ Pseudo mis à jour : " + nouveauPseudo);

            // Petit bonus visuel : on change la couleur pour montrer que c'est sauvegardé
            pseudoField.setStyle("-fx-font-size: 14px; -fx-border-color: #4CAF50; -fx-border-width: 2px;");
        }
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

    @Override
    public void onMessageReceived(Message message) {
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
                case GAME_START :
                    changerDeScene("/iut/clientside/jeuView.fxml");
                    break;
            }
        });
    }
}
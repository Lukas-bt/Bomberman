package iut.clientside.controller;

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
import java.util.ArrayList;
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
    private List<String> statuses; // La liste des statuts

    private MediaPlayer mediaPlayer;

    @FXML
    public void initialize() {
        btnRejoindre.setDisable(true);
        pseudoField.setText(PlayerConfig.getInstance().getPseudo());

        listeArenes.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                btnRejoindre.setDisable(false);
            } else {
                btnRejoindre.setDisable(true);
            }
        });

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

            private void appliquerStyle(ListCell<String> cellule, String item, boolean empty, boolean selected) {
                if (empty || item == null) {
                    cellule.setText(null);
                    cellule.setStyle("-fx-background-color: transparent;");
                } else {
                    cellule.setText(item);

                    // 🎨 LOGIQUE DES COULEURS AMÉLIORÉE
                    String styleBase = "-fx-font-weight: bold; -fx-padding: 10; -fx-text-fill: white; -fx-border-color: rgba(255,255,255,0.1); -fx-border-width: 0 0 1 0; ";
                    String couleurFond;

                    if (selected) {
                        // BLEU : Quand le joueur clique sur la ligne
                        couleurFond = "-fx-background-color: #2196F3; ";
                    } else if (item.contains("[EN ATTENTE]")) {
                        // VERT : Il y a de la place, on peut y aller !
                        couleurFond = "-fx-background-color: rgba(76, 175, 80, 0.5); ";
                    } else if (item.contains("[PLEIN]")) {
                        // ROUGE : Salon complet
                        couleurFond = "-fx-background-color: rgba(244, 67, 54, 0.5); ";
                    } else if (item.contains("[EN PARTIE]")) {
                        // VIOLET : Partie déjà lancée
                        couleurFond = "-fx-background-color: rgba(156, 39, 176, 0.5); ";
                    } else {
                        // GRIS de secours
                        couleurFond = "-fx-background-color: rgba(255,255,255,0.1); ";
                    }

                    cellule.setStyle(styleBase + couleurFond);
                }
            }
        });

        listeArenes.setItems(lobbyItems);

        NetworkManager.getInstance().addObserver(this);
        // On demande la liste au serveur (On ajoute une liste vide pour les statuts)
        NetworkManager.getInstance().send(new LobbyListMessage(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>()));
        configurerFondVideo();
    }

    private void updateLobbyDisplay() {
        lobbyItems.clear();
        for (int i = 0; i < lobbyNames.size(); i++) {
            int current = currentPlayers != null && i < currentPlayers.size() ? currentPlayers.get(i) : 0;
            int max = maxPlayers != null && i < maxPlayers.size() ? maxPlayers.get(i) : 5;

            // On gère le statut (par défaut INCONNU si la liste n'est pas encore synchro)
            String status = (statuses != null && i < statuses.size()) ? statuses.get(i) : "INCONNU";

            String display = String.format("%s [%s] (%d/%d joueurs)", lobbyNames.get(i), status, current, max);
            lobbyItems.add(display);
        }
    }

    private void configurerFondVideo() {
        URL mediaUrl = getClass().getResource("/iut/clientside/media/MainPage.mp4");
        if (mediaUrl != null) {
            Media media = new Media(mediaUrl.toExternalForm());
            mediaPlayer = new MediaPlayer(media);
            mediaViewFond.setMediaPlayer(mediaPlayer);

            mediaViewFond.setPreserveRatio(true);
            mediaViewFond.fitWidthProperty().bind(racinePane.widthProperty());
            mediaViewFond.fitHeightProperty().bind(racinePane.heightProperty());

            mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            mediaPlayer.setAutoPlay(true);
        }
    }

    @FXML
    private void rejoindreArene() throws IOException {
        int selectedIndex = listeArenes.getSelectionModel().getSelectedIndex();

        if (selectedIndex < 0) {
            System.out.println("Erreur : Veuillez d'abord cliquer sur un salon dans la liste !");
            return;
        }

        if (lobbyIds != null && selectedIndex < lobbyIds.size()) {
            // 🚨 NOUVEAU : On empêche de rejoindre si le salon est plein ou en jeu
            String statutActuel = (statuses != null && selectedIndex < statuses.size()) ? statuses.get(selectedIndex) : "";
            if (statutActuel.equals("PLEIN") || statutActuel.equals("EN PARTIE")) {
                System.out.println("Ce salon est " + statutActuel + ", vous ne pouvez pas le rejoindre !");
                return; // On bloque !
            }

            String lobbyId = lobbyIds.get(selectedIndex);
            String playerName = PlayerConfig.getInstance().getPseudo();

            PlayerJoinMessage joinMsg = new PlayerJoinMessage(lobbyId, playerName);
            NetworkManager.getInstance().send(joinMsg);

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/iut/clientside/waitingRoomView.fxml"));
            Scene scene = new Scene(loader.load());

            WaitingRoomController waitingController = loader.getController();
            waitingController.setLobbyInfo(lobbyId);

            Stage stage = (Stage) racinePane.getScene().getWindow();
            stage.setScene(scene);

            Platform.runLater(() -> stage.setFullScreen(PlayerConfig.getInstance().isFullscreen()));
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

        if (!nom.isEmpty() && !maxStr.isEmpty()) {
            try {
                int maxJoueurs = Integer.parseInt(maxStr);
                String pseudo = PlayerConfig.getInstance().getPseudo();

                System.out.println("CLIC : Demande de création du salon -> " + nom + " (" + maxJoueurs + " places)");

                LobbyCreatedMessage createMsg = new LobbyCreatedMessage(nom, nom, pseudo, maxJoueurs);
                NetworkManager.getInstance().send(createMsg);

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
            PlayerConfig.getInstance().setPseudo(nouveauPseudo);
            System.out.println("✅ Pseudo mis à jour : " + nouveauPseudo);
            pseudoField.setStyle("-fx-font-size: 14px; -fx-border-color: #4CAF50; -fx-border-width: 2px;");
        }
    }

    private void changerDeScene(String fxmlPath) {
        try {
            stoperVideo();
            Stage stage = (Stage) racinePane.getScene().getWindow();
            double targetWidth = Math.max(stage.getWidth(), 1280);
            double targetHeight = Math.max(stage.getHeight(), 720);
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Scene scene = new Scene(loader.load(), targetWidth, targetHeight);
            stage.setScene(scene);

            Platform.runLater(() -> stage.setFullScreen(PlayerConfig.getInstance().isFullscreen()));

            if (fxmlPath.contains("jeuView")) {
                JeuController controller = loader.getController();
                controller.initKeyboard(scene);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void stoperVideo() {
        ViewControllerHelper.stoperVideo(mediaPlayer);
        mediaPlayer = null;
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
                    this.statuses = lobbyList.getStatuses();
                    updateLobbyDisplay();
                    break;
                case LOBBY_UPDATE:
                    // Handle update if needed
                    break;
            }
        });
    }
}
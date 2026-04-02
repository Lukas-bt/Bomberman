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

/**
 * Contrôleur JavaFX pour l'écran de lobby (salon multijoueur).
 * Gère la connexion, la création de salons, la liste des arènes et l'entrée en jeu.
 */
public class LobbyController implements NetworkObserver {

    /** Panneau racine de la vue Lobby. */
    @FXML private StackPane racinePane;

    /** Vue vidéo de fond. */
    @FXML private MediaView mediaViewFond;

    /** Liste afficheant les différentes arènes / salons disponibles. */
    @FXML private ListView<String> listeArenes;

    /** Champ texte pour le nom du nouveau salon à créer. */
    @FXML private javafx.scene.control.TextField nomSalonField;

    /** Champ texte pour le nombre maximum de joueurs du nouveau salon. */
    @FXML private javafx.scene.control.TextField maxJoueursField;

    /** Bouton permettant de rejoindre un salon sélectionné. */
    @FXML private javafx.scene.control.Button btnRejoindre;

    /** Champ texte pour que le joueur puisse changer/saisir son pseudo. */
    @FXML private javafx.scene.control.TextField pseudoField;

    /** Modèle de données observable lié à la ListView, contenant les chaînes formatées à afficher. */
    private ObservableList<String> lobbyItems = FXCollections.observableArrayList();
    
    /** Liste des identifiants synchronisée avec les éléments de la liste. */
    private List<String> lobbyIds;
    
    /** Liste des noms de salons synchronisée avec les éléments de la liste. */
    private List<String> lobbyNames;
    
    /** Liste de capacités maximales synchronisée avec les éléments de la liste. */
    private List<Integer> maxPlayers;
    
    /** Liste des nombres de joueurs actuels synchronisée avec les éléments de la liste. */
    private List<Integer> currentPlayers;
    
    /** La liste des statuts textuels (ex. "EN ATTENTE", "PLEIN") pour chaque salon. */
    private List<String> statuses;

    /** Lecteur multimédia pour la vidéo de fond. */
    private MediaPlayer mediaPlayer;

    /**
     * Initialise le contrôleur.
     * Configure le bouton de rejoindre, remplit le champ pseudo et gère la sélection d'une arène.
     * Configure également la vidéo de fond et enregistre le contrôleur comme observateur réseau.
     */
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
                        couleurFond = "-fx-background-color: #2196F3; "; // Bleu si sélectionné
                    } else if (item.contains("[EN ATTENTE]")) {
                        couleurFond = "-fx-background-color: rgba(76, 175, 80, 0.5); "; // Vert
                    } else if (item.contains("[LANCEMENT...]")) {
                        couleurFond = "-fx-background-color: rgba(255, 152, 0, 0.5); "; // 🚨 Orange !
                    } else if (item.contains("[PLEIN]")) {
                        couleurFond = "-fx-background-color: rgba(244, 67, 54, 0.5); "; // Rouge
                    } else if (item.contains("[EN PARTIE]")) {
                        couleurFond = "-fx-background-color: rgba(156, 39, 176, 0.5); "; // Violet
                    } else {
                        couleurFond = "-fx-background-color: rgba(255,255,255,0.05); "; // Gris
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

    /**
     * Met à jour l'affichage de la liste des arènes/salons avec les dernières données du serveur.
     * Formate le nom, le statut et le nombre de joueurs pour chaque salon.
     */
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

    /**
     * Configure et lit la vidéo de fond de l'écran Lobby.
     */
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

    /**
     * Tente de rejoindre l'arène/salon sélectionné dans la liste.
     * Envoie un message au serveur et redirige vers la salle d'attente (Waiting Room) si accepté.
     * @throws IOException Si la vue de la salle d'attente ne peut pas être chargée.
     */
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
            if (statutActuel.equals("PLEIN") || statutActuel.equals("EN PARTIE") || statutActuel.equals("LANCEMENT...")) {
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

    /**
     * Retourne au menu principal de l'application et se désabonne des événements réseau.
     */
    @FXML
    private void retourMenu() {
        NetworkManager.getInstance().removeObserver(this);
        changerDeScene("/iut/clientside/helloView.fxml");
    }

    /**
     * Tente de créer un nouveau salon sur le serveur.
     * Envoie la demande avec le nom et le nombre max de joueurs renseignés.
     */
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

    /**
     * Modifie le pseudo localement si le champ texte n'est pas vide.
     */
    @FXML
    private void changerPseudo() {
        String nouveauPseudo = pseudoField.getText().trim();

        if (!nouveauPseudo.isEmpty()) {
            PlayerConfig.getInstance().setPseudo(nouveauPseudo);
            System.out.println("✅ Pseudo mis à jour : " + nouveauPseudo);
            pseudoField.setStyle("-fx-font-size: 14px; -fx-border-color: #4CAF50; -fx-border-width: 2px;");
        }
    }

    /**
     * Change la scène de l'application vers la vue spécifiée.
     * @param fxmlPath Le chemin FXML de la nouvelle vue.
     */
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

    /**
     * Arrête la lecture vidéo en appelant l'utilitaire dédié.
     */
    private void stoperVideo() {
        ViewControllerHelper.stoperVideo(mediaPlayer);
        mediaPlayer = null;
    }

    /**
     * Méthode appelée lors de la réception d'un événement réseau.
     * @param message Le message reçu du serveur.
     */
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
package iut.clientside.controller;

import iut.clientside.network.NetworkManager;
import iut.clientside.model.OnlineGameConfig;
import iut.messages.GameStartMessage;
import iut.clientside.network.NetworkObserver;
import iut.messages.ChatMessage;
import iut.messages.LobbyUpdateMessage;
import iut.messages.Message;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;


import java.io.IOException;

// 1. On implémente le MessageHandler pour pouvoir écouter le serveur
public class WaitingRoomController implements NetworkObserver {

    @FXML private StackPane racinePane;
    @FXML private ListView<String> listeJoueurs;
    @FXML private TextArea chatArea;
    @FXML private TextField messageField;
    @FXML private Label countdownLabel;
    @FXML private Button btnPret; // Notre fameux bouton

    @FXML private Label titreJoueursLabel;
    private boolean isReady = false; // L'état actuel du joueur

    @FXML
    public void initialize() {
        chatArea.appendText("Bienvenue dans le salon !\n");
        // 2. On dit au ClientManager que c'est CE contrôleur qui gère les messages maintenant
        NetworkManager.getInstance().addObserver(this);
    }

    @FXML
    private void togglePret() {
        isReady = !isReady; // On inverse l'état
        String monPseudo = iut.clientside.model.PlayerConfig.getInstance().getPseudo();

        if (isReady) {
            // Mode "Annuler" (Rouge)
            btnPret.setText("Annuler");
            btnPret.setStyle("-fx-font-size: 18px; -fx-background-color: #f44336; -fx-text-fill: white; -fx-min-width: 200px;");

            // On prévient le serveur !
            NetworkManager.getInstance().send(new iut.messages.PlayerReadyMessage(monPseudo));
        } else {
            // Mode "Prêt" (Vert)
            btnPret.setText("Je suis Prêt !");
            btnPret.setStyle("-fx-font-size: 18px; -fx-background-color: #4CAF50; -fx-text-fill: white; -fx-min-width: 200px;");

            // On prévient le serveur qu'on annule !
            NetworkManager.getInstance().send(new iut.messages.PlayerUnreadyMessage(monPseudo));
        }
    }

    @FXML
    private void envoyerMessageChat() {
        String msg = messageField.getText().trim();
        if (!msg.isEmpty()) {
            String monPseudo = iut.clientside.model.PlayerConfig.getInstance().getPseudo();

            // On envoie le texte au serveur
            NetworkManager.getInstance().send(new ChatMessage(monPseudo, msg));

            // On vide le petit champ de texte
            messageField.clear();
        }
    }

    @FXML
    private void quitterSalon() {
        // 1. On récupère notre pseudo
        String pseudo = iut.clientside.model.PlayerConfig.getInstance().getPseudo();

        // 2. On prévient le serveur qu'on part !
        // (Vérifie dans PlayerLeaveMessage s'il faut juste le pseudo, ou s'il faut autre chose comme paramètre)
        NetworkManager.getInstance().send(new iut.messages.PlayerLeaveMessage(pseudo));

        // 3. On retourne au menu
        changerDeScene("/iut/clientside/lobbyView.fxml");
    }

    private void changerDeScene(String fxmlPath) {
        try {
            NetworkManager.getInstance().removeObserver(this);
            Stage stage = (Stage) racinePane.getScene().getWindow();
            double targetWidth = Math.max(stage.getWidth(), 1280);
            double targetHeight = Math.max(stage.getHeight(), 720);
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Scene scene = new Scene(loader.load(), targetWidth, targetHeight);
            stage.setScene(scene);

            if (fxmlPath.contains("jeu")) {
                Object controller = loader.getController();
                if (controller instanceof JeuController jeuController) {
                    jeuController.initKeyboard(scene);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML private Label titreSalonLabel; // On va lier ça au FXML

    // Méthode pour recevoir le nom du salon depuis l'écran précédent
    public void setLobbyInfo(String nomSalon) {
        if (titreSalonLabel != null) {
            titreSalonLabel.setText("SALON : " + nomSalon.toUpperCase());
        }

        NetworkManager.getInstance().send(new LobbyUpdateMessage(nomSalon, new java.util.ArrayList<>(), 0));
    }

    @Override
    public void onMessageReceived(Message message) {
        Platform.runLater(() -> {
            switch (message.getType()) {
                case CHAT:
                    ChatMessage chat = (ChatMessage) message;
                    // On affiche le pseudo et le message dans la grosse zone de texte
                    chatArea.appendText(chat.getPlayerId() + " : " + chat.getContent() + "\n");
                    break;

                case LOBBY_UPDATE:
                    LobbyUpdateMessage update = (LobbyUpdateMessage) message;

                    // 1. On met à jour la liste visuelle (les noms)
                    listeJoueurs.getItems().clear();
                    listeJoueurs.getItems().addAll(update.getPlayerIds());

                    // 2. 🚨 LA CORRECTION : On met à jour le compteur de joueurs !
                    int nbActuel = update.getPlayerIds().size();
                    int nbMax = update.getMaxPlayers();

                    titreJoueursLabel.setText("Joueurs (" + nbActuel + "/" + nbMax + ")");
                    break;
                case GAME_START:
                    GameStartMessage startMsg = (GameStartMessage) message;

                    OnlineGameConfig onlineConfig = OnlineGameConfig.getInstance();
                    onlineConfig.setMapSeed(startMsg.getMapSeed());
                    onlineConfig.setWithBreakableWalls(startMsg.isWithBreakableWalls());
                    onlineConfig.setSpawnCellX(startMsg.getSpawnCellX());
                    onlineConfig.setSpawnCellY(startMsg.getSpawnCellY());

                    changerDeScene("/iut/clientside/jeuOnlineView.fxml");
                    break;
                default:
                    break;
            }
        });
    }
}
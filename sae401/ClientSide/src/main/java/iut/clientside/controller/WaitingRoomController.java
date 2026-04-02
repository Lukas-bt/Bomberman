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

/**
 * Contrôleur JavaFX pour la salle d'attente (salon) avant le lancement d'une partie multijoueur.
 * Implémente {@link NetworkObserver} pour recevoir et traiter les messages du serveur
 * tels que le chat, les mises à jour des joueurs connectés et le lancement de la partie.
 */
public class WaitingRoomController implements NetworkObserver {

    /** Conteneur principal de la vue de la salle d'attente. */
    @FXML private StackPane racinePane;
    
    /** Liste affichant les pseudonymes des joueurs présents dans le salon. */
    @FXML private ListView<String> listeJoueurs;
    
    /** Zone de texte affichant l'historique du chat. */
    @FXML private TextArea chatArea;
    
    /** Champ de saisie pour envoyer un message dans le chat. */
    @FXML private TextField messageField;
    
    /** Étiquette affichant le compte à rebours avant le lancement (si géré). */
    @FXML private Label countdownLabel;
    
    /** Bouton permettant de basculer son état entre "Prêt" et "Annuler". */
    @FXML private Button btnPret; 

    /** Étiquette affichant le nombre de joueurs (ex: "Joueurs (2/4)"). */
    @FXML private Label titreJoueursLabel;
    
    /** État indiquant si le joueur local est prêt pour le lancement. */
    private boolean isReady = false;

    /**
     * Initialise la vue de la salle d'attente.
     * Ajoute un message de bienvenue dans le chat et enregistre le contrôleur comme
     * observateur réseau pour recevoir les événements du serveur.
     */
    @FXML
    public void initialize() {
        chatArea.appendText("Bienvenue dans le salon !\n");
        // 2. On dit au ClientManager que c'est CE contrôleur qui gère les messages maintenant
        NetworkManager.getInstance().addObserver(this);
    }

    /**
     * Alterne l'état "Prêt" / "Pas prêt" du joueur lorsque le bouton est cliqué.
     * Met à jour visuellement le bouton (couleur, texte) et notifie le serveur par
     * un message {@link iut.messages.PlayerReadyMessage} ou {@link iut.messages.PlayerUnreadyMessage}.
     */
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

    /**
     * Lit le texte saisi par l'utilisateur et l'envoie via un {@link ChatMessage}
     * vers le serveur, puis vide le champ de saisie locale.
     */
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

    /**
     * Envoie la requête au serveur stipulant que le joueur en cours quitte
     * la salle d'attente (soit volontairement, soit déconnexion). Puis charge le lobby.
     */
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

    /**
     * Utilisitaire interne pour changer manuellement de scène (fichier FXML).
     * Supprime également ce contrôleur des observateurs du réseau.
     * @param fxmlPath Le chemin d'accès au fichier FXML cible.
     */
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

    /** Étiquette affichant le nom du salon actuellement rejoint. */
    @FXML private Label titreSalonLabel;

    /**
     * Reçoit le nom du salon cliqué depuis l'écran précédent (LobbyView)
     * afin de le définir visuellement dans la salle d'attente et demander
     * les infos initiales au serveur.
     * @param nomSalon Le nom textuel du salon réseau rejoint.
     */
    public void setLobbyInfo(String nomSalon) {
        if (titreSalonLabel != null) {
            titreSalonLabel.setText("SALON : " + nomSalon.toUpperCase());
        }

        NetworkManager.getInstance().send(new LobbyUpdateMessage(nomSalon, new java.util.ArrayList<>(), 0));
    }

    /**
     * Méthode de rappel (callback) appelée lorsqu'un message réseau arrive depuis le serveur.
     * Met à jour l'IU via le thread {@link Platform#runLater} : liste des joueurs,
     * messages chat entrants et démarrage éventuel de la partie.
     * @param message Message abstrait formatté depuis le serveur (ex: {Chat/Lobby_Update/Start}).
     */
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
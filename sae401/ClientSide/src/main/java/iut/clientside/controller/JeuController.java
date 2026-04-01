package iut.clientside.controller;

import iut.Direction;
import iut.clientside.Client;
import iut.clientside.ClientManager;
import iut.clientside.model.PlayerConfig;
import iut.clientside.network.NetworkManager;
import iut.clientside.network.NetworkObserver;
import iut.messages.*;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.util.Duration;

import java.net.URL;

import iut.Content;
import iut.Map;
import iut.PerfectMapFactory;
import iut.Cell;

public class JeuController implements NetworkObserver {

    @FXML private GridPane plateauGrid;
    @FXML private Label labelScore;
    @FXML private Label labelTemps;
    @FXML private Label labelPseudo;

    private final int NB_COLONNES = 15;
    private final int NB_LIGNES = 13;
    private final int TAILLE_TUILE = 48;

    private Image imgSolHerbe;
    private Image imgMurIndestructible;
    private Map gameMap; // Stocker la map générée

    private ImageView joueurView;
    private AnimationJoueur animationPerso;
    private int tempsRestant = 180;
    private int playerX = 0;
    private int playerY = 0;
    private boolean isMoving = false;

    @FXML
    public void initialize() {
        labelPseudo.setText(PlayerConfig.getInstance().getPseudo());

        // Set this as message handler
        NetworkManager.getInstance().addObserver(this);

        chargerSprites();
        genererPlateauProcedural();
        creerJoueur();
        demarrerChrono();
    }


    private void updatePlayerPosition(int x, int y) {
        GridPane.setColumnIndex(joueurView, x);
        GridPane.setRowIndex(joueurView, y);
        joueurView.setTranslateX(0);
        joueurView.setTranslateY(0);
        playerX = x;
        playerY = y;
        isMoving = false;
    }

    private void movePlayerAnimated(int newX, int newY) {
        if (isMoving) return; // Ne pas bouger si déjà en mouvement
        
        isMoving = true;
        
        double deltaX = (newX - playerX) * TAILLE_TUILE;
        double deltaY = (newY - playerY) * TAILLE_TUILE;
        
        TranslateTransition transition = new TranslateTransition(Duration.millis(200), joueurView);
        transition.setByX(deltaX);
        transition.setByY(deltaY);
        transition.setOnFinished(e -> updatePlayerPosition(newX, newY));
        transition.play();
    }

    private void chargerSprites() {
        try {
            URL solUrl = getClass().getResource("/iut/clientside/output/ground/ground_01.png");
            URL murUrl = getClass().getResource("/iut/clientside/output/walls/block_01.png");

            if (solUrl != null) imgSolHerbe = new Image(solUrl.toExternalForm());
            if (murUrl != null) imgMurIndestructible = new Image(murUrl.toExternalForm());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void genererPlateauTest() {
        for (int y = 0; y < NB_LIGNES; y++) {
            for (int x = 0; x < NB_COLONNES; x++) {
                ImageView viewTuile = new ImageView();

                if (x % 2 != 0 && y % 2 != 0) {
                    viewTuile.setImage(imgMurIndestructible);
                } else {
                    viewTuile.setImage(imgSolHerbe);
                }

                viewTuile.setFitWidth(TAILLE_TUILE);
                viewTuile.setFitHeight(TAILLE_TUILE);
                plateauGrid.add(viewTuile, x, y);
            }
        }
    }

    private void genererPlateauProcedural() {
        // Créer une map procédurale
        PerfectMapFactory factory = new PerfectMapFactory();
        gameMap = factory.createMap(NB_LIGNES / 2, NB_COLONNES / 2); // Dimensions logiques
        gameMap.generateLabyrinthByRandomPathMerging();

        // Convertir la map en visuels
        var mapData = gameMap.getMap();
        for (int y = 0; y < mapData.size() && y < NB_LIGNES; y++) {
            var row = mapData.get(y);
            for (int x = 0; x < row.size() && x < NB_COLONNES; x++) {
                Cell cell = row.get(x);
                ImageView viewTuile = new ImageView();

                // Choisir l'image selon le contenu
                switch (cell.getContent()) {
                    case WALL -> viewTuile.setImage(imgMurIndestructible);
                    case EMPTY -> viewTuile.setImage(imgSolHerbe);
                    default -> viewTuile.setImage(imgSolHerbe); // Par défaut
                }

                viewTuile.setFitWidth(TAILLE_TUILE);
                viewTuile.setFitHeight(TAILLE_TUILE);
                plateauGrid.add(viewTuile, x, y);
            }
        }
    }

    private void creerJoueur() {
        joueurView = new ImageView();
        joueurView.setFitWidth(TAILLE_TUILE);
        joueurView.setFitHeight(TAILLE_TUILE);

        String selected = PlayerConfig.getInstance().getSelectedSprite();
        int idPerso;
        try {
            idPerso = Integer.parseInt(selected);
        } catch (NumberFormatException e) {
            idPerso = 0;
        }

        animationPerso = new AnimationJoueur(joueurView, idPerso);
        plateauGrid.add(joueurView, playerX, playerY);
    }

    private void demarrerChrono() {
        Timeline chrono = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (tempsRestant > 0) {
                tempsRestant--;
                int mins = tempsRestant / 60;
                int secs = tempsRestant % 60;
                labelTemps.setText(String.format("Temps: %d:%02d", mins, secs));
            }
        }));
        chrono.setCycleCount(Timeline.INDEFINITE);
        chrono.play();
    }

    private void poserBombeGraphique() {
        ImageView bombeView = new ImageView();
        bombeView.setFitWidth(TAILLE_TUILE);
        bombeView.setFitHeight(TAILLE_TUILE);

        plateauGrid.add(bombeView, playerX, playerY);
        bombeView.toFront();

        String folder = "/iut/clientside/output/bomb/";
        AnimationClient anim = new AnimationClient(bombeView, folder, "B2_", 11);
        anim.play();

        // Send bomb placed message
        String playerId = PlayerConfig.getInstance().getPseudo();
        BombPlacedMessage bombMsg = new BombPlacedMessage(playerId, playerX, playerY);
        NetworkManager.getInstance().send(bombMsg);

        System.out.println("BOMBE POSÉE VISUELLEMENT : " + folder + "B2_0.png");
    }

    public void initKeyboard(Scene scene) {
        scene.setOnKeyPressed(event -> {
            int newX = playerX;
            int newY = playerY;
            String direction = "";
            switch (event.getCode()) {
                case Z, UP -> {
                    newY = playerY - 1;
                    direction = "N";
                    animationPerso.changerEtat("N");
                }
                case S, DOWN -> {
                    newY = playerY + 1;
                    direction = "S";
                    animationPerso.changerEtat("S");
                }
                case Q, LEFT -> {
                    newX = playerX - 1;
                    direction = "W";
                    animationPerso.changerEtat("W");
                }
                case D, RIGHT -> {
                    newX = playerX + 1;
                    direction = "E";
                    animationPerso.changerEtat("E");
                }
                case SPACE -> poserBombeGraphique();
                default -> {}
            }

            // Vérifier si le mouvement est valide
            if (isValidMove(newX, newY)) {
                movePlayerAnimated(newX, newY);
                
                // Convertir la direction string en Direction enum
                Direction dirEnum = switch (direction) {
                    case "N" -> Direction.NORTH;
                    case "S" -> Direction.SOUTH;
                    case "W" -> Direction.WEST;
                    case "E" -> Direction.EAST;
                    default -> Direction.NORTH;
                };
                
                // Envoyer le message de mouvement au serveur
                String playerId = PlayerConfig.getInstance().getPseudo();
                MoveMessage moveMsg = new MoveMessage(playerId, newX, newY, dirEnum);
                ClientManager.sendMessage(moveMsg);
            }
        });
    }

    private boolean isValidMove(int x, int y) {
        // Vérifier les limites du plateau
        if (x < 0 || x >= NB_COLONNES || y < 0 || y >= NB_LIGNES) {
            return false;
        }
        
        // Vérifier dans la map générée si c'est un mur
        if (gameMap != null) {
            var mapData = gameMap.getMap();
            if (y < mapData.size() && x < mapData.get(y).size()) {
                Cell cell = mapData.get(y).get(x);
                return cell.getContent() != Content.WALL;
            }
        }
        
        // Fallback au motif fixe si pas de map
        return !(x % 2 != 0 && y % 2 != 0);
    }
    @Override
    public void onMessageReceived(Message message) {
        Platform.runLater(() -> {
            switch (message.getType()) {
                case BOMB_EXPLODED -> {
                    if (message instanceof BombExplodedMessage bombMsg) {
                        applyBombExplosionState(bombMsg);
                    }
                }
                default -> {
                }
            }
        });
    }

    private void applyBombExplosionState(BombExplodedMessage bombMsg) {
        for (GridPosition destroyedWall : bombMsg.getDestroyedWalls()) {
            setGroundTile(destroyedWall.getX(), destroyedWall.getY());
        }

        highlightFireCells(bombMsg);

        System.out.println(
                "Explosion sync @(" + bombMsg.getX() + ", " + bombMsg.getY() + ")"
                        + " | feu=" + bombMsg.getFireCells().size()
                        + " | murs=" + bombMsg.getDestroyedWalls().size()
                        + " | touchés=" + bombMsg.getAffectedPlayerIds()
                        + " | morts=" + bombMsg.getDeadPlayerIds()
        );
    }

    private void highlightFireCells(BombExplodedMessage bombMsg) {
        for (GridPosition fireCell : bombMsg.getFireCells()) {
            Node tile = getNodeAt(fireCell.getX(), fireCell.getY());
            if (tile != null) {
                tile.setStyle("-fx-effect: dropshadow(gaussian, rgba(255,120,0,0.9), 25, 0.6, 0, 0);");
            }
        }

        Timeline clearEffectTimeline = new Timeline(new KeyFrame(Duration.millis(450), event -> {
            for (GridPosition fireCell : bombMsg.getFireCells()) {
                Node tile = getNodeAt(fireCell.getX(), fireCell.getY());
                if (tile != null) {
                    tile.setStyle("");
                }
            }
        }));
        clearEffectTimeline.setCycleCount(1);
        clearEffectTimeline.play();
    }

    private void setGroundTile(int x, int y) {
        Node node = getNodeAt(x, y);
        if (node instanceof ImageView imageView) {
            imageView.setImage(imgSolHerbe);
        }
    }

    private Node getNodeAt(int column, int row) {
        for (Node node : plateauGrid.getChildren()) {
            Integer nodeCol = GridPane.getColumnIndex(node);
            Integer nodeRow = GridPane.getRowIndex(node);
            int currentCol = nodeCol == null ? 0 : nodeCol;
            int currentRow = nodeRow == null ? 0 : nodeRow;

            if (currentCol == column && currentRow == row) {
                return node;
            }
        }
        return null;
    }
}

package iut.Entites.AI;

import java.util.Random;

/**
 * Deep Q-Network (DQN) - Réseau de neurones avec apprentissage par renforcement Q-Learning
 * 
 * DEEP Q-LEARNING (Combines le Q-Learning avec les réseaux de neurones) :
 * 
 * Contrairement aux table Q tabulaires, cette version utilise un réseau de neurones
 * pour prédire les Q-values directement à partir de l'état continu.
 * 
 * Équation de Bellman appliquée via rétropropagation :
 *     Perte = (r + γ·max(Q(s', a')) - Q_réseau(s, a))²
 * 
 * Où :
 *   - Q(s,a) = Prédiction du réseau de neurones
 *   - α = Taux d'apprentissage (learning rate) [0-1]
 *   - r = Récompense immédiate obtenue
 *   - γ = Facteur de discount (importance du futur) [0-1]
 *   - Q(s',a') = Meilleure prédiction du réseau pour l'état suivant
 * 
 * SYSTÈME DE RÉCOMPENSE IMMÉDIATE :
 *   - Tuer un ennemi : +100
 *   - Collecter powerup : +10
 *   - Casser un mur : +2
 *   - Chaque tick de survie : +1
 *   - Être touché par une bombe : -50
 *   - Rester immobile trop longtemps : -1 par tick
 * 
 * ARCHITECTURE DU RÉSEAU :
 *   - Entrée : 6 neurones (état discrétisé)
 *   - Couche cachée : 20 neurones (avec activation ReLU)
 *   - Sortie : 5 neurones (une Q-value par action)
 */
public class QLearningNetwork {

    // ============================================================
    // CONFIGURATION D'APPRENTISSAGE
    // ============================================================

    private double learningRate = 0.01;       // α : Taux d'apprentissage (plus bas avec réseau)
    private double discountFactor = 0.99;     // γ : Facteur de discount
    private double explorationRate = 0.2;     // ε : Epsilon-greedy exploration
    private static Random random = new Random();

    // ============================================================
    // RÉSEAU DE NEURONES (Deep Q-Network)
    // ============================================================
    
    // Couche d'entrée → Couche cachée (6 → 20)
    private double[][] weightsInputHidden;
    private double[] biasHidden;
    
    // Couche cachée → Couche de sortie (20 → 5)
    private double[][] weightsHiddenOutput;
    private double[] biasOutput;
    
    // Cache pour la rétropropagation
    private double[] hiddenValues;
    private double[] outputValues;
    private double[] hiddenGradients;
    private double[] outputGradients;

    // Actions possibles
    private static final String[] ACTIONS = {"MOVE_NORTH", "MOVE_SOUTH", "MOVE_EAST", "MOVE_WEST", "PLACE_BOMB"};

    // ============================================================
    // SYSTÈME DE RÉCOMPENSE
    // ============================================================

    public class Reward {
        public double immediate = 0.0;  // Récompense immédiate
        public String reason = "";      // Raison de la récompense
        
        public Reward(double value, String reason) {
            this.immediate = value;
            this.reason = reason;
        }
    }

    // ============================================================
    // ÉTATS ET ACTIONS
    // ============================================================

    /**
     * Représentation discrétisée de l'état (capteurs normalisés)
     * Pour Q-Learning, on doit discrétiser les états continus
     */
    public static class State {
        public int bombProximity;      // 0=loin, 1=modéré, 2=proche
        public int playerProximity;    // 0=loin, 1=modéré, 2=proche
        public int wallDensity;        // 0=peu, 1=modéré, 2=beaucoup
        public int powerupAvailable;   // 0=aucun, 1=disponible
        public int healthStatus;       // 0=bas, 1=moyen, 2=bon
        public int bombStock;          // 0=vide, 1=peu, 2=beaucoup

        @Override
        public String toString() {
            return String.format("S%d_%d_%d_%d_%d_%d", 
                bombProximity, playerProximity, wallDensity, 
                powerupAvailable, healthStatus, bombStock);
        }

        public static State fromSensors(double bombDist, double playerDist, 
                                       double wallDensity, double powerupDensity,
                                       double health, double bombStock) {
            State s = new State();
            s.bombProximity = discretize(bombDist, 0.33, 0.66);
            s.playerProximity = discretize(playerDist, 0.33, 0.66);
            s.wallDensity = discretize(wallDensity, 0.33, 0.66);
            s.powerupAvailable = powerupDensity > 0.3 ? 1 : 0;
            s.healthStatus = discretize(health, 0.33, 0.66);
            s.bombStock = discretize(bombStock, 0.33, 0.66);
            return s;
        }

        private static int discretize(double value, double t1, double t2) {
            if (value < t1) return 0;
            if (value < t2) return 1;
            return 2;
        }
        
        /**
         * Convertir l'état discrétisé en vecteur d'entrée normalisé pour le réseau
         */
        public double[] toInputVector() {
            return new double[] {
                bombProximity / 2.0,       // 0-1
                playerProximity / 2.0,     // 0-1
                wallDensity / 2.0,         // 0-1
                powerupAvailable,          // 0-1
                healthStatus / 2.0,        // 0-1
                bombStock / 2.0            // 0-1
            };
        }
    }

    // ============================================================
    // CONSTRUCTEUR - Initialisation du réseau de neurones
    // ============================================================

    public QLearningNetwork() {
        this(0.01, 0.99, 0.2);
    }

    public QLearningNetwork(double learningRate, double discountFactor, double explorationRate) {
        this.learningRate = learningRate;
        this.discountFactor = discountFactor;
        this.explorationRate = explorationRate;
        
        // Initialiser le réseau de neurones
        initializeNetwork();
    }

    /**
     * Initialise les poids et biais du réseau avec des valeurs aléatoires
     */
    private void initializeNetwork() {
        final int INPUT_SIZE = 6;
        final int HIDDEN_SIZE = 20;
        final int OUTPUT_SIZE = 5;
        
        // Couche d'entrée → Couche cachée (6 → 20)
        weightsInputHidden = new double[INPUT_SIZE][HIDDEN_SIZE];
        biasHidden = new double[HIDDEN_SIZE];
        
        // Couche cachée → Couche de sortie (20 → 5)
        weightsHiddenOutput = new double[HIDDEN_SIZE][OUTPUT_SIZE];
        biasOutput = new double[OUTPUT_SIZE];
        
        // Cache pour forward/backward pass
        hiddenValues = new double[HIDDEN_SIZE];
        outputValues = new double[OUTPUT_SIZE];
        hiddenGradients = new double[HIDDEN_SIZE];
        outputGradients = new double[OUTPUT_SIZE];
        
        // Initialiser avec Xavier initialization
        for (int i = 0; i < INPUT_SIZE; i++) {
            for (int j = 0; j < HIDDEN_SIZE; j++) {
                weightsInputHidden[i][j] = (random.nextDouble() - 0.5) * 2.0 / Math.sqrt(INPUT_SIZE);
            }
        }
        
        for (int i = 0; i < HIDDEN_SIZE; i++) {
            biasHidden[i] = 0.0;
            for (int j = 0; j < OUTPUT_SIZE; j++) {
                weightsHiddenOutput[i][j] = (random.nextDouble() - 0.5) * 2.0 / Math.sqrt(HIDDEN_SIZE);
            }
        }
        
        for (int j = 0; j < OUTPUT_SIZE; j++) {
            biasOutput[j] = 0.0;
        }
    }

    // ============================================================
    // PRÉDICTION : Forward Pass du réseau
    // ============================================================

    /**
     * Prédit les Q-values pour chaque action via le réseau de neurones
     */
    private double[] forwardPass(State state) {
        double[] input = state.toInputVector();
        
        // Forward pass couche cachée (avec ReLU)
        for (int j = 0; j < hiddenValues.length; j++) {
            hiddenValues[j] = biasHidden[j];
            for (int i = 0; i < input.length; i++) {
                hiddenValues[j] += input[i] * weightsInputHidden[i][j];
            }
            // ReLU activation
            hiddenValues[j] = Math.max(0, hiddenValues[j]);
        }
        
        // Forward pass couche sortie (linéaire)
        for (int k = 0; k < outputValues.length; k++) {
            outputValues[k] = biasOutput[k];
            for (int j = 0; j < hiddenValues.length; j++) {
                outputValues[k] += hiddenValues[j] * weightsHiddenOutput[j][k];
            }
        }
        
        return outputValues.clone();
    }

    /**
     * Sélectionne une action via epsilon-greedy
     */
    public String selectAction(State state) {
        if (random.nextDouble() < explorationRate) {
            // Exploration : action aléatoire
            return ACTIONS[random.nextInt(ACTIONS.length)];
        } else {
            // Exploitation : meilleure Q-value prédite
            return getBestAction(state);
        }
    }

    /**
     * Retourne l'action avec la meilleure Q-value prédite
     */
    private String getBestAction(State state) {
        double[] qValues = forwardPass(state);
        
        int bestActionIndex = 0;
        double bestValue = qValues[0];
        
        for (int i = 1; i < qValues.length; i++) {
            if (qValues[i] > bestValue) {
                bestValue = qValues[i];
                bestActionIndex = i;
            }
        }
        
        return ACTIONS[bestActionIndex];
    }

    /**
     * Obtient la meilleure Q-value prédite pour un état
     */
    public double getMaxQValue(State state) {
        double[] qValues = forwardPass(state);
        
        double maxQ = qValues[0];
        for (int i = 1; i < qValues.length; i++) {
            maxQ = Math.max(maxQ, qValues[i]);
        }
        return maxQ;
    }

    /**
     * Obtient la Q-value prédite pour une action spécifique
     */
    public double getQValue(State state, String action) {
        double[] qValues = forwardPass(state);
        
        for (int i = 0; i < ACTIONS.length; i++) {
            if (ACTIONS[i].equals(action)) {
                return qValues[i];
            }
        }
        return 0.0;
    }

    // ============================================================
    // APPRENTISSAGE : Rétropropagation avec Bellman
    // ============================================================

    /**
     * Met à jour le réseau via l'équation de Bellman et rétropropagation
     * 
     * Perte = (r + γ·max(Q(s', a')) - Q_réseau(s, a))²
     */
    public void updateQValue(State currentState, String action, double reward, State nextState) {
        // Forward pass couche actuelle
        double[] currentQ = forwardPass(currentState);
        
        // Trouver l'index de l'action
        int actionIndex = -1;
        for (int i = 0; i < ACTIONS.length; i++) {
            if (ACTIONS[i].equals(action)) {
                actionIndex = i;
                break;
            }
        }
        
        // Calculer la cible avec Bellman
        double maxNextQ = getMaxQValue(nextState);
        double targetQ = reward + discountFactor * maxNextQ;
        
        // Calculer l'erreur (TD error)
        double error = targetQ - currentQ[actionIndex];
        
        // Rétropropagation
        backpropagation(currentState, actionIndex, error);
    }

    /**
     * Rétropropagation pour mettre à jour les poids du réseau
     */
    private void backpropagation(State state, int actionIndex, double error) {
        double[] input = state.toInputVector();
        
        // Gradient de sortie
        for (int k = 0; k < outputGradients.length; k++) {
            if (k == actionIndex) {
                outputGradients[k] = -error;  // Négatif car on minimise l'erreur
            } else {
                outputGradients[k] = 0;
            }
        }
        
        // Mettre à jour les poids couche cachée → sortie
        for (int j = 0; j < hiddenValues.length; j++) {
            for (int k = 0; k < outputGradients.length; k++) {
                double gradient = outputGradients[k] * hiddenValues[j];
                weightsHiddenOutput[j][k] -= learningRate * gradient;
            }
        }
        
        // Mettre à jour les biais de sortie
        for (int k = 0; k < outputGradients.length; k++) {
            biasOutput[k] -= learningRate * outputGradients[k];
        }
        
        // Calculer gradients pour la couche cachée (ReLU derivative)
        for (int j = 0; j < hiddenGradients.length; j++) {
            hiddenGradients[j] = 0;
            for (int k = 0; k < outputGradients.length; k++) {
                hiddenGradients[j] += outputGradients[k] * weightsHiddenOutput[j][k];
            }
            // ReLU derivative
            if (hiddenValues[j] <= 0) {
                hiddenGradients[j] = 0;
            }
        }
        
        // Mettre à jour les poids entrée → cachée
        for (int i = 0; i < input.length; i++) {
            for (int j = 0; j < hiddenGradients.length; j++) {
                double gradient = hiddenGradients[j] * input[i];
                weightsInputHidden[i][j] -= learningRate * gradient;
            }
        }
        
        // Mettre à jour les biais cachés
        for (int j = 0; j < hiddenGradients.length; j++) {
            biasHidden[j] -= learningRate * hiddenGradients[j];
        }
    }

    // ============================================================
    // SYSTÈME DE RÉCOMPENSE IMMÉDIATE
    // ============================================================

    /**
     * Calcule la récompense immédiate basée sur les événements du dernier tick
     */
    public Reward calculateReward(int deltaKills, int deltaPowerups, int deltaWalls, 
                                   boolean bombHit, boolean wasStuck) {
        double reward = 0.0;
        String reason = "";

        // Survie de base
        reward += 1.0;
        reason += "survie(+1) ";

        // Kills
        if (deltaKills > 0) {
            reward += deltaKills * 100.0;
            reason += String.format("kills(+%d*100) ", deltaKills);
        }

        // Powerups collectés
        if (deltaPowerups > 0) {
            reward += deltaPowerups * 10.0;
            reason += String.format("powerups(+%d*10) ", deltaPowerups);
        }

        // Murs cassés
        if (deltaWalls > 0) {
            reward += deltaWalls * 2.0;
            reason += String.format("walls(+%d*2) ", deltaWalls);
        }

        // Pénalité pour bombe
        if (bombHit) {
            reward -= 50.0;
            reason += "bombHit(-50) ";
        }

        // Pénalité pour inactivité
        if (wasStuck) {
            reward -= 1.0;
            reason += "stuck(-1) ";
        }

        return new Reward(reward, reason);
    }

    // ============================================================
    // DÉCISION D'ACTION
    // ============================================================

    /**
     * Décide l'action à prendre basée sur Q-Learning
     */
    public String decideAction(double bombDist, double playerDist, double wallDensity,
                               double powerupDensity, double health, double bombStock) {
        State state = State.fromSensors(bombDist, playerDist, wallDensity, 
                                        powerupDensity, health, bombStock);
        return selectAction(state);
    }

    /**
     * Traite l'expérience : Effectue apprentissage via Bellman
     */
    public void learn(double bombDist, double playerDist, double wallDensity,
                     double powerupDensity, double health, double bombStock,
                     double reward, double nextBombDist, double nextPlayerDist,
                     double nextWallDensity, double nextPowerupDensity,
                     double nextHealth, double nextBombStock, String actionTaken) {
        
        State currentState = State.fromSensors(bombDist, playerDist, wallDensity, 
                                               powerupDensity, health, bombStock);
        State nextState = State.fromSensors(nextBombDist, nextPlayerDist, nextWallDensity,
                                            nextPowerupDensity, nextHealth, nextBombStock);
        
        // Appliquer équation de Bellman
        updateQValue(currentState, actionTaken, reward, nextState);
    }

    // ============================================================
    // STATISTIQUES & DEBUG
    // ============================================================

    /**
     * Retourne le nombre de poids dans le réseau
     */
    public int getNetworkSize() {
        final int INPUT_SIZE = 6;
        final int HIDDEN_SIZE = 20;
        final int OUTPUT_SIZE = 5;
        
        return (INPUT_SIZE * HIDDEN_SIZE) + HIDDEN_SIZE +
               (HIDDEN_SIZE * OUTPUT_SIZE) + OUTPUT_SIZE;
    }

    /**
     * Affiche les statistiques du réseau (debug)
     */
    public void printNetworkStats() {
        System.out.println("\n=== RÉSEAU DE NEURONES ===");
        System.out.println("Nombre de poids: " + getNetworkSize());
        System.out.println("Taux d'apprentissage: " + learningRate);
        System.out.println("Facteur de discount: " + discountFactor);
        System.out.println("Taux d'exploration: " + explorationRate);
    }

    /**
     * Calcule la norme L2 des poids (pour vérifier la convergence)
     */
    public double getWeightsNorm() {
        double norm = 0.0;
        
        // Poids input → hidden
        for (int i = 0; i < weightsInputHidden.length; i++) {
            for (int j = 0; j < weightsInputHidden[i].length; j++) {
                norm += weightsInputHidden[i][j] * weightsInputHidden[i][j];
            }
        }
        
        // Poids hidden → output
        for (int i = 0; i < weightsHiddenOutput.length; i++) {
            for (int j = 0; j < weightsHiddenOutput[i].length; j++) {
                norm += weightsHiddenOutput[i][j] * weightsHiddenOutput[i][j];
            }
        }
        
        return Math.sqrt(norm);
    }

    /**
     * Réinitialise le réseau (remet les poids à zéro aléatoirement)
     */
    public void resetNetwork() {
        initializeNetwork();
    }

    // ============================================================
    // PARAMÈTRES D'APPRENTISSAGE
    // ============================================================

    public void setLearningRate(double alpha) {
        this.learningRate = Math.max(0.0, Math.min(1.0, alpha));
    }

    public void setDiscountFactor(double gamma) {
        this.discountFactor = Math.max(0.0, Math.min(1.0, gamma));
    }

    public void setExplorationRate(double epsilon) {
        this.explorationRate = Math.max(0.0, Math.min(1.0, epsilon));
    }

    public double getLearningRate() { return learningRate; }
    public double getDiscountFactor() { return discountFactor; }
    public double getExplorationRate() { return explorationRate; }
}

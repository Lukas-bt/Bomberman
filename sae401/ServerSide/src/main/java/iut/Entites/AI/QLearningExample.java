package iut.Entites.AI;

/**
 * Exemple démontrant le système Q-Learning avec équation de Bellman
 * 
 * Ce programme illustre :
 * 1. L'équation de Bellman : Q(s,a) ← Q(s,a) + α[r + γ·max(Q(s',a')) - Q(s,a)]
 * 2. Le système de récompenses immédiate
 * 3. L'apprentissage par différence temporelle
 * 4. La politique epsilon-greedy
 */
public class QLearningExample {

    public static void main(String[] args) {
        System.out.println("╔════════════════════════════════════════════════════════╗");
        System.out.println("║   Q-Learning avec Équation de Bellman - Démonstration  ║");
        System.out.println("╚════════════════════════════════════════════════════════╝\n");

        demonstrateRewardSystem();
        System.out.println("\n" + "═".repeat(56) + "\n");
        demonstrateBellmanEquation();
        System.out.println("\n" + "═".repeat(56) + "\n");
        demonstrateEpsilonGreedy();
        System.out.println("\n" + "═".repeat(56) + "\n");
        demonstrateLearningProcess();
    }

    /**
     * Démontre le système de récompenses multiples
     */
    private static void demonstrateRewardSystem() {
        System.out.println("1️⃣  SYSTÈME DE RÉCOMPENSES");
        System.out.println("─".repeat(56));
        
        System.out.println("\n📋 Critères de récompense :");
        System.out.println("  • Survie         : +1.0   par tick");
        System.out.println("  • Bomb hit       : -50.0  (perdre de la vie)");
        System.out.println("  • Stuck          : -1.0   (rester immobile)");
        System.out.println("  • Kill           : +100.0 (ennemis tués)");
        System.out.println("  • Powerup        : +10.0  (items collectés)");
        System.out.println("  • Wall destroyed : +2.0   (murs explosés)");

        System.out.println("\n🎯 Exemple de récompense composite :");
        System.out.println("  État 1: Survie seule");
        System.out.println("    → Récompense = +1.0");
        
        System.out.println("\n  État 2: Tue un ennemi (survie + 1 kill)");
        System.out.println("    → Récompense = +1.0 (survie) + 100.0 (kill)");
        System.out.println("    → Total = +101.0");
        
        System.out.println("\n  État 3: Se fait toucher par une bombe");
        System.out.println("    → Récompense = +1.0 (survie) - 50.0 (bomb hit)");
        System.out.println("    → Total = -49.0");

        System.out.println("\n✅ Conclusions :");
        System.out.println("  • La récompense est IMMÉDIATE (calculée ce tick)");
        System.out.println("  • Elle combine PLUSIEURS critères");
        System.out.println("  • Elle guide le bot vers les bons comportements");
    }

    /**
     * Explique l'équation de Bellman en détail
     */
    private static void demonstrateBellmanEquation() {
        System.out.println("2️⃣  ÉQUATION DE BELLMAN");
        System.out.println("─".repeat(56));

        System.out.println("\n📐 Formule mathématique :");
        System.out.println("   Q(s,a) ← Q(s,a) + α[r + γ·max(Q(s',a')) - Q(s,a)]");

        System.out.println("\n📊 Composants :");
        System.out.println("  • Q(s,a)              : Valeur actuelle (avant apprentissage)");
        System.out.println("  • α (alpha)           : 0.1 = Taux d'apprentissage");
        System.out.println("  • r                   : Récompense immédiate");
        System.out.println("  • γ (gamma)           : 0.9 = Facteur de réduction");
        System.out.println("  • max(Q(s',a'))       : Meilleure action du prochain état");

        System.out.println("\n🔢 Exemple numérique :");
        System.out.println("  Supposons :");
        System.out.println("    Q(state1, MOVE_NORTH) = 10.0");
        System.out.println("    Récompense immédiate r = +5.0");
        System.out.println("    État suivant best Q(state2, *) = 15.0");
        System.out.println("    α = 0.1, γ = 0.9");

        System.out.println("\n  Calcul :");
        double q_old = 10.0;
        double alpha = 0.1;
        double r = 5.0;
        double gamma = 0.9;
        double q_next_best = 15.0;
        
        System.out.println("    1. Calculer TD (Temporal Difference) :");
        double td = r + gamma * q_next_best - q_old;
        System.out.printf("       TD = r + γ·max(Q(s',a')) - Q(s,a) = 5 + 0.9*15 - 10 = %.1f\n", td);
        
        System.out.println("    2. Appliquer le taux d'apprentissage :");
        double delta = alpha * td;
        System.out.printf("       δ = α·TD = 0.1 * %.1f = %.2f\n", td, delta);
        
        System.out.println("    3. Mettre à jour Q :");
        double q_new = q_old + delta;
        System.out.printf("       Q_new = Q_old + δ = 10.0 + %.2f = %.2f\n", delta, q_new);

        System.out.println("\n✅ Interprétation :");
        System.out.printf("  • L'action MOVE_NORTH passe de %.1f → %.2f\n", q_old, q_new);
        System.out.println("  • Elle est renforcée car elle mène à un état prometteur");
        System.out.println("  • L'apprentissage est GRADUEL (α=0.1) plutôt qu'abrupt");
    }

    /**
     * Démontre la politique epsilon-greedy
     */
    private static void demonstrateEpsilonGreedy() {
        System.out.println("3️⃣  POLITIQUE EPSILON-GREEDY");
        System.out.println("─".repeat(56));

        System.out.println("\n🎲 Équilibre Exploitation/Exploration :");
        System.out.println("  • ε (epsilon) = 0.2 = 20% de probabilité d'explorer");
        System.out.println("  • 1-ε = 0.8 = 80% de probabilité d'exploiter");

        System.out.println("\n📈 Processus de sélection d'action :");
        System.out.println("  1. Générer nombre aléatoire entre 0.0 et 1.0");
        System.out.println("  2. Si aléatoire < 0.2 → ACTION ALÉATOIRE (explorer)");
        System.out.println("  3. Sinon → MEILLEURE ACTION CONNUE (exploiter)");

        System.out.println("\n🎯 Exemple - État avec Q-values :");
        System.out.println("  Q(state1, MOVE_N)    = 10.5");
        System.out.println("  Q(state1, MOVE_S)    = 8.3");
        System.out.println("  Q(state1, MOVE_E)    = 12.1  ← MEILLEURE");
        System.out.println("  Q(state1, MOVE_W)    = 9.7");
        System.out.println("  Q(state1, BOMB)      = 7.2");

        System.out.println("\n  Scénario 1 : aléatoire = 0.15 (< 0.2)");
        System.out.println("    → EXPLORER : choisir action aléatoire (ex: MOVE_S)");

        System.out.println("\n  Scénario 2 : aléatoire = 0.75 (> 0.2)");
        System.out.println("    → EXPLOITER : choisir MOVE_E (Q=12.1)");

        System.out.println("\n✅ Avantages :");
        System.out.println("  • 80% : Utiliser les meilleures stratégies apprises");
        System.out.println("  • 20% : Découvrir de nouvelles stratégies");
        System.out.println("  • Équilibre optimal pour la convergence");
    }

    /**
     * Simule un processus complet d'apprentissage
     */
    private static void demonstrateLearningProcess() {
        System.out.println("4️⃣  PROCESSUS D'APPRENTISSAGE EN TEMPS RÉEL");
        System.out.println("─".repeat(56));

        QLearningNetwork network = new QLearningNetwork();

        System.out.println("\n🔄 Cycle d'apprentissage d'une action :");
        System.out.println("  ┌─────────────────────────────────────────┐");
        System.out.println("  │ Tick 1 : État initial                  │");
        System.out.println("  │ Position: (5,5), Santé: 100, Bombes: 2 │");
        System.out.println("  └─────────────────────────────────────────┘");

        // Créer les états depuis capteurs
        QLearningNetwork.State state1 = QLearningNetwork.State.fromSensors(
            0.5, 0.3, 0.4, 0.2, 1.0, 0.5
        );

        System.out.println("\n  ┌─────────────────────────────────────────┐");
        System.out.println("  │ Décision : Choisir action               │");
        System.out.println("  │ → Epsilon-greedy → MOVE_EAST           │");
        System.out.println("  └─────────────────────────────────────────┘");

        String action = "MOVE_EAST";

        System.out.println("\n  ┌─────────────────────────────────────────┐");
        System.out.println("  │ Exécuter : Le bot se déplace vers l'est │");
        System.out.println("  │ Nouvelles coordonnées: (6,5)             │");
        System.out.println("  └─────────────────────────────────────────┘");

        System.out.println("\n  ┌─────────────────────────────────────────┐");
        System.out.println("  │ Tick 2 : Observer résultats             │");
        System.out.println("  │ Position: (6,5), Santé: 100, Bombes: 2 │");
        System.out.println("  │ Événements: aucun (survie seule)        │");
        System.out.println("  │ Récompense immédiate: r = +1.0          │");
        System.out.println("  └─────────────────────────────────────────┘");

        double reward = 1.0;

        System.out.println("\n  ┌─────────────────────────────────────────┐");
        System.out.println("  │ Nouvel état observé                     │");
        System.out.println("  │ État2: (position=1, threat=1, ...)      │");
        System.out.println("  │ Meilleure Q-value future: Q(S2,*) = 8.0 │");
        System.out.println("  └─────────────────────────────────────────┘");

        QLearningNetwork.State state2 = QLearningNetwork.State.fromSensors(
            0.4, 0.5, 0.3, 0.3, 1.0, 0.6
        );

        System.out.println("\n  ┌─────────────────────────────────────────┐");
        System.out.println("  │ Appliquer Bellman pour apprendre        │");
        System.out.println("  │ Q_avant(S1, MOVE_E) = 5.0                │");
        System.out.println("  │ Q_après = 5.0 + 0.1[1.0 + 0.9*8.0 - 5.0]│");
        System.out.println("  │ Q_après = 5.0 + 0.1[1.0 + 7.2 - 5.0]    │");
        System.out.println("  │ Q_après = 5.0 + 0.1 * 3.2               │");
        System.out.println("  │ Q_après = 5.32                          │");
        System.out.println("  └─────────────────────────────────────────┘");

        System.out.println("\n  ✅ Résultat : Q(S1, MOVE_EAST) améliorée");
        System.out.println("     Cette action est maintenant plus valorisée");
        System.out.println("     Car elle mène à un bon état futur");

        System.out.println("\n🎓 Après 1000 ticks d'apprentissage :");
        System.out.println("  • Le bot aura exploré ~200 états différents");
        System.out.println("  • Chaque action aura été testée plusieurs fois");
        System.out.println("  • Les Q-values convergeront vers les valeurs optimales");
        System.out.println("  • Le comportement devra s'améliorer progressivement");

        System.out.println("\n📊 Comparaison des approches :");
        System.out.println("┌──────────────────┬─────────────┬──────────────┐");
        System.out.println("│ Aspect           │ Génétique   │ Q-Learning   │");
        System.out.println("├──────────────────┼─────────────┼──────────────┤");
        System.out.println("│ Apprentissage    │ Inter-parties│ En temps réel│");
        System.out.println("│ Récompense       │ Finale      │ Immédiate    │");
        System.out.println("│ Équation         │ Mutation    │ Bellman      │");
        System.out.println("│ État             │ Continu     │ Discret (6D) │");
        System.out.println("│ Convergence      │ Lente       │ Plus rapide  │");
        System.out.println("└──────────────────┴─────────────┴──────────────┘");
    }
}

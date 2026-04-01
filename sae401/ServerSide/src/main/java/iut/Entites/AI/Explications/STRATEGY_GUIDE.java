/**
 * GUIDE COMPARATIF : SafeStrategy vs AggressiveStrategy
 * 
 * ============================================================
 * SAFEBOT : Joue pour survivre
 * ============================================================
 * 
 * PHASE 1 : SURVIE (Plus de 2 joueurs)
 * Hiérarchie stricte :
 * 1️⃣ FUIR les bombes (survie absolue)
 * 2️⃣ ÉVITER les joueurs (fuite)
 * 3️⃣ Chercher powerups (augmente survie)
 * 4️⃣ Explorer prudemment (sauve les bombes)
 * 
 * PHASE 2 : AFFRONTEMENT (2 joueurs)
 * Hiérarchie offensive :
 * 1️⃣ FUIR les bombes
 * 2️⃣ ATTAQUER l'adversaire
 * 3️⃣ Chercher powerups
 * 4️⃣ Explorer agressivement
 * 
 * Caractéristiques :
 * ├─ Conserve les bombes pour la fuite
 * ├─ Détecte les menaces
 * ├─ Priorité = SURVIVRE LONGTEMPS
 * └─ Devient agressif seulement en 1v1
 * 
 * ============================================================
 * AGGRESSIVEBOT : Joue pour tuer
 * ============================================================
 * 
 * PHASE 1 : CHAOS (Plus de 2 joueurs)
 * Hiérarchie offensive :
 * 1️⃣ Poser une bombe OFFENSIVE (créer du chaos)
 * 2️⃣ ATTAQUER les joueurs visibles
 * 3️⃣ Chercher powerups (pour devenir plus fort)
 * 4️⃣ Détruire les murs agressivement
 * 
 * PHASE 2 : DUEL À MORT (2 joueurs)
 * Hiérarchie ultra-offensive :
 * 1️⃣ FUIR SEULEMENT si très en danger
 * 2️⃣ ATTAQUER intensément l'adversaire
 * 3️⃣ Chercher powerups (dominer)
 * 4️⃣ Destruction agressive
 * 
 * Caractéristiques :
 * ├─ Pose des bombes constamment
 * ├─ Attaque les joueurs proactivement
 * ├─ Priorité = TUER LE MAXIMUM
 * └─ Peut mourir en prenant des risques
 * 
 * ============================================================
 * COMPARAISON PAR DIFFICULTÉ
 * ============================================================
 * 
 * 📊 EASY
 * ┌─────────────────────────────────────────┐
 * │ SafeBot EASY                             │
 * ├─────────────────────────────────────────┤
 * │ • Vision: 2                              │
 * │ • Ignore les menaces fréquemment        │
 * │ • Casse murs: 15-30%                    │
 * │ • Réaction fuite: 70%                   │
 * │ • Force: Peut survivre longtemps        │
 * │ • Faiblesse: Peu offensif                │
 * └─────────────────────────────────────────┘
 * 
 * ┌─────────────────────────────────────────┐
 * │ AggressiveBot EASY                       │
 * ├─────────────────────────────────────────┤
 * │ • Vision: 4                              │
 * │ • Pose des bombes partout: 50%          │
 * │ • Casse murs: 95%!                      │
 * │ • Réaction fuite: 50%                   │
 * │ • Force: Tue beaucoup, crée du chaos    │
 * │ • Faiblesse: Meurt souvent (stupide)    │
 * └─────────────────────────────────────────┘
 * 
 * 📊 MEDIUM
 * ┌─────────────────────────────────────────┐
 * │ SafeBot MEDIUM                           │
 * ├─────────────────────────────────────────┤
 * │ • Vision: 3                              │
 * │ • Équilibré, détecte bien               │
 * │ • Casse murs: 35-60%                    │
 * │ • Force: Bon équilibre survie/attaque   │
 * │ • Faiblesse: Manque d'agressivité       │
 * └─────────────────────────────────────────┘
 * 
 * ┌─────────────────────────────────────────┐
 * │ AggressiveBot MEDIUM                     │
 * ├─────────────────────────────────────────┤
 * │ • Vision: 5                              │
 * │ • Pose des bombes: 65%                  │
 * │ • Casse murs: 75%                       │
 * │ • Force: Bon ratio kills/morts          │
 * │ • Faiblesse: Peut être vu venir         │
 * └─────────────────────────────────────────┘
 * 
 * 📊 HARD
 * ┌─────────────────────────────────────────┐
 * │ SafeBot HARD                             │
 * ├─────────────────────────────────────────┤
 * │ • Vision: 5                              │
 * │ • Très prudent, esquive bien            │
 * │ • Casse murs: 50%                       │
 * │ • Caution: 90%                          │
 * │ • Force: Difficile à tuer               │
 * │ • Faiblesse: Peut être trop défensif    │
 * └─────────────────────────────────────────┘
 * 
 * ┌─────────────────────────────────────────┐
 * │ AggressiveBot HARD                       │
 * ├─────────────────────────────────────────┤
 * │ • Vision: 6                              │
 * │ • Pose des bombes stratégiquement: 30%  │
 * │ • Casse murs: 60%                       │
 * │ • Fuite intelligente                    │
 * │ • Force: Tueur impitoyable et intelligent│
 * │ • Faiblesse: Peut manquer d'opportunités│
 * └─────────────────────────────────────────┘
 * 
 * ============================================================
 * STATISTIQUES COMPARÉES
 * ============================================================
 * 
 * Métrique              | SafeBot | AggressiveBot
 * ──────────────────────┼─────────┼──────────────
 * Survie longue         | ⭐⭐⭐⭐⭐ | ⭐⭐
 * Kills                 | ⭐⭐    | ⭐⭐⭐⭐⭐
 * Risk-taking           | ⭐      | ⭐⭐⭐⭐⭐
 * Bomb usage            | ⭐⭐    | ⭐⭐⭐⭐⭐
 * Wall destruction      | ⭐⭐    | ⭐⭐⭐⭐
 * Powerup seeking       | ⭐⭐⭐  | ⭐⭐⭐⭐
 * Intelligence          | ⭐⭐⭐⭐ | ⭐⭐⭐
 * Evasion               | ⭐⭐⭐⭐ | ⭐⭐⭐⭐
 * 
 * ============================================================
 * UTILISATION
 * ============================================================
 * 
 * // Bot SafeBot EASY
 * Player safeEasy = new Player(..., true, new SafeStrategy(), BotDifficulty.EASY);
 * 
 * // Bot AggressiveBot HARD
 * Player aggressiveHard = new Player(..., true, new AggressiveStrategy(), BotDifficulty.HARD);
 * 
 * // Changer de stratégie en jeu
 * player.setStrategy(new AggressiveStrategy());
 * 
 * ============================================================
 * RECOMMANDATIONS DE MATCHUP
 * ============================================================
 * 
 * Contexte de jeu      | Recommandation
 * ─────────────────────┼────────────────────────────────
 * Jeu coopératif       | SafeBot MEDIUM/HARD
 * Deathmatch sauvage   | AggressiveBot HARD
 * Débutant             | SafeBot EASY
 * Joueur expérimenté   | AggressiveBot HARD
 * Match équilibré      | Mélanger les deux stratégies
 * Tournament           | Mix de tous les niveaux
 * 
 */

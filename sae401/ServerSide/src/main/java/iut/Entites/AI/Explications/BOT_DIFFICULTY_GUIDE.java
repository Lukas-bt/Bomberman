/**
 * GUIDE DES NIVEAUX DE DIFFICULTÉ BOT
 * 
 * ============================================================
 * 3 NIVEAUX DE DIFFICULTÉ DISPONIBLES
 * ============================================================
 * 
 * 1. EASY (Facile) - Pour les débutants
 *    ├─ Vision réduite (rayon 2)
 *    ├─ Danger détecté (rayon 2)
 *    ├─ Réaction lente aux bombes (30% de chance)
 *    ├─ Ignore les autres joueurs sauf attaque directe
 *    ├─ Cherche rarement les powerups (70% si pas de menace)
 *    ├─ Casse peu de murs (30% de chance)
 *    ├─ Se déplace aléatoirement (60% de chance)
 *    └─ Peu prudent face aux dangers (30% cautélon)
 * 
 * 2. MEDIUM (Moyen) - Équilibré
 *    ├─ Vision normale (rayon 3)
 *    ├─ Danger détecté (rayon 3)
 *    ├─ Réaction normale aux bombes (normal)
 *    ├─ Détecte les joueurs menaçants
 *    ├─ Cherche activement les powerups
 *    ├─ Casse les murs régulièrement (60% de chance)
 *    ├─ Se déplace fréquemment (80% de chance)
 *    └─ Prudent face aux dangers (60% caution)
 * 
 * 3. HARD (Difficile) - Pour les experts
 *    ├─ Vision large (rayon 4)
 *    ├─ Danger détecté (rayon 5)
 *    ├─ Réaction très rapide aux bombes
 *    ├─ Agressif envers les autres joueurs
 *    ├─ Recherche activement les powerups
 *    ├─ Casse presque tous les murs (85% de chance)
 *    ├─ Se déplace presque toujours (95% de chance)
 *    └─ Très prudent face aux dangers (90% caution)
 *    └─ Agressivité maximale (90% pour poser bombe)
 * 
 * ============================================================
 * UTILISATION
 * ============================================================
 * 
 * // Créer un bot EASY
 * Player easyBot = new Player(
 *     "Easy Bot", 10, 10, PlayerState.ALIVE, 3.0, 100, 5,
 *     map, 5, 3, true, new SafeStrategy(), BotDifficulty.EASY
 * );
 * 
 * // Créer un bot MEDIUM (défaut)
 * Player mediumBot = new Player(
 *     "Medium Bot", 20, 20, PlayerState.ALIVE, 3.0, 100, 5,
 *     map, 5, 3, true, new SafeStrategy()
 * );
 * 
 * // Créer un bot HARD
 * Player hardBot = new Player(
 *     "Hard Bot", 30, 30, PlayerState.ALIVE, 3.0, 100, 5,
 *     map, 5, 3, true, new SafeStrategy(), BotDifficulty.HARD
 * );
 * 
 * // Changer la difficulté d'un bot
 * easyBot.setBotDifficulty(BotDifficulty.HARD);
 * 
 * ============================================================
 * ENUM BotDifficulty
 * ============================================================
 * 
 * enum BotDifficulty {
 *     EASY(2, 2, 0.5),      // dangerRadius, visionRadius, aggressiveness
 *     MEDIUM(3, 3, 0.7),
 *     HARD(5, 4, 0.9)
 * }
 * 
 * - dangerRadius : Distance pour détecter les bombes
 * - visionRadius : Distance pour voir les powerups et joueurs
 * - aggressiveness : 0.0 à 1.0, probabilité de poser une bombe face à une menace
 * 
 * ============================================================
 * COMPORTEMENTS PAR DIFFICULTÉ
 * ============================================================
 * 
 * ARBRE DÉCISIONNEL ADAPTATIF :
 * 
 * 1️⃣ Détecte bombe nearby ?
 *    ├─ EASY : Réagit 70% du temps
 *    ├─ MEDIUM : Réagit toujours
 *    └─ HARD : Réagit toujours + calcule meilleure direction
 * 
 * 2️⃣ Joueur hostile nearby ? (MEDIUM et HARD seulement)
 *    ├─ EASY : Ignore complètement
 *    ├─ MEDIUM : Pose bombe si menace
 *    └─ HARD : Pose bombe 90% du temps
 * 
 * 3️⃣ Powerup visible ?
 *    ├─ EASY : Cherche si pas de menace
 *    ├─ MEDIUM : Cherche activement
 *    └─ HARD : Cherche prioritairement
 * 
 * 4️⃣ Action par défaut (exploration)
 *    ├─ EASY : Exploration aléatoire, peu de murs cassés
 *    ├─ MEDIUM : Exploration + destruction équilibrée
 *    └─ HARD : Exploration + destruction agressive
 * 
 * ============================================================
 */

package iut.clientside.controller;

import iut.clientside.model.SoloGameConfig;

/**
 * Contrôleur désigné pour gérer spécifiquement une partie en mode Solo (Hors ligne).
 * Surcharge les méthodes de la classe abstraite {@link JeuController} pour exploiter
 * directement les variables du modèle {@link SoloGameConfig}.
 * Gère ses informations (bombes, vies, durées) strictement en local, sans communication réseau.
 */
public class JeuSoloController extends JeuController {

	/**
	 * Retourne la durée de la partie configurée par le joueur dans son interface Solo.
	 * @return La durée impartie en minutes.
	 */
	@Override
	protected int getConfiguredDurationMinutes() {
		return SoloGameConfig.getInstance().getDurationMinutes();
	}

	/**
	 * Retourne le nombre de vies défini par le joueur pour sa partie Solo.
	 * @return Le nombre de vies du joueur.
	 */
	@Override
	protected int getConfiguredPlayerLives() {
		return SoloGameConfig.getInstance().getPlayerLives();
	}

	/**
	 * Vérifie si la carte configurée doit intégrer des blocs destructibles.
	 * @return true si des blocs destructibles doivent être générés.
	 */
	@Override
	protected boolean useBreakableWalls() {
		return SoloGameConfig.getInstance().getMapType() == SoloGameConfig.MapTypeOption.WITH_BREAKABLE_WALLS;
	}

	/**
	 * Désactive l'autorité du serveur pour le placement et l'explosion des bombes.
	 * Permet un calcul de la logique d'explosion 100% côté client pour le mode hors-ligne.
	 * @return Toujours false en solo.
	 */
	@Override
	protected boolean isServerAuthoritativeBombs() {
		return false;
	}
}


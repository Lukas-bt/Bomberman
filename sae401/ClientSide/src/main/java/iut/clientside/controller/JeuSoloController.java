package iut.clientside.controller;

import iut.clientside.model.SoloGameConfig;

public class JeuSoloController extends JeuController {

	@Override
	protected int getConfiguredDurationMinutes() {
		return SoloGameConfig.getInstance().getDurationMinutes();
	}

	@Override
	protected int getConfiguredPlayerLives() {
		return SoloGameConfig.getInstance().getPlayerLives();
	}

	@Override
	protected boolean useBreakableWalls() {
		return SoloGameConfig.getInstance().getMapType() == SoloGameConfig.MapTypeOption.WITH_BREAKABLE_WALLS;
	}

	@Override
	protected boolean isServerAuthoritativeBombs() {
		return false;
	}
}


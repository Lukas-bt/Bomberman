package iut.Entites.AI;

import java.util.Locale;

public enum SupervisedAction {
    MOVE_NORTH,
    MOVE_SOUTH,
    MOVE_EAST,
    MOVE_WEST,
    PLACE_BOMB,
    WAIT;

    public static SupervisedAction fromString(String rawLabel) {
        if (rawLabel == null || rawLabel.isBlank()) {
            throw new IllegalArgumentException("Label d'action vide");
        }

        String normalized = rawLabel.trim().toUpperCase(Locale.ROOT)
                .replace(" ", "_")
                .replace("-", "_");

        if ("N".equals(normalized) || "NORTH".equals(normalized)) {
            return MOVE_NORTH;
        }
        if ("S".equals(normalized) || "SOUTH".equals(normalized)) {
            return MOVE_SOUTH;
        }
        if ("E".equals(normalized) || "EAST".equals(normalized)) {
            return MOVE_EAST;
        }
        if ("W".equals(normalized) || "WEST".equals(normalized)) {
            return MOVE_WEST;
        }
        if ("BOMB".equals(normalized) || "PUT_BOMB".equals(normalized)) {
            return PLACE_BOMB;
        }

        return SupervisedAction.valueOf(normalized);
    }

    public String toBotCommand() {
        return switch (this) {
            case MOVE_NORTH -> "N";
            case MOVE_SOUTH -> "S";
            case MOVE_EAST -> "E";
            case MOVE_WEST -> "W";
            case PLACE_BOMB -> "BOMB";
            case WAIT -> "WAIT";
        };
    }
}

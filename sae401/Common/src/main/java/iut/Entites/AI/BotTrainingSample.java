package iut.Entites.AI;

public record BotTrainingSample(
        double bombDistance,
        double playerDistance,
        double wallDensity,
        double powerupDensity,
        double health,
        double bombStock,
        SupervisedAction action
) {
    public static final int FEATURE_COUNT = 6;

    public double[] featureVector() {
        return new double[]{
                clamp(bombDistance),
                clamp(playerDistance),
                clamp(wallDensity),
                clamp(powerupDensity),
                clamp(health),
                clamp(bombStock)
        };
    }

    private double clamp(double value) {
        if (value < 0.0) {
            return 0.0;
        }
        if (value > 1.0) {
            return 1.0;
        }
        return value;
    }
}

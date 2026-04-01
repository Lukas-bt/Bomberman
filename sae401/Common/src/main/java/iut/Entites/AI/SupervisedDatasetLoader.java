package iut.Entites.AI;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class SupervisedDatasetLoader {

    private SupervisedDatasetLoader() {
    }

    public static List<BotTrainingSample> loadFromCsv(Path csvPath) throws IOException {
        if (!Files.exists(csvPath)) {
            throw new IllegalArgumentException("Fichier dataset introuvable: " + csvPath);
        }

        List<BotTrainingSample> samples = new ArrayList<>();
        List<String> lines = Files.readAllLines(csvPath);

        int lineNumber = 0;
        for (String line : lines) {
            lineNumber++;
            if (line == null || line.isBlank()) {
                continue;
            }

            String trimmedLine = line.trim();
            if (trimmedLine.startsWith("#") || trimmedLine.startsWith("//")) {
                continue;
            }

            String[] tokens = trimmedLine.split(",");
            if (tokens.length == 7 && isHeader(tokens)) {
                continue;
            }

            if (tokens.length != 7) {
                throw new IllegalArgumentException(
                        "Ligne " + lineNumber + " invalide. Format attendu: 6 features + 1 action");
            }

            BotTrainingSample sample = new BotTrainingSample(
                    parseDouble(tokens[0], lineNumber),
                    parseDouble(tokens[1], lineNumber),
                    parseDouble(tokens[2], lineNumber),
                    parseDouble(tokens[3], lineNumber),
                    parseDouble(tokens[4], lineNumber),
                    parseDouble(tokens[5], lineNumber),
                    SupervisedAction.fromString(tokens[6])
            );
            samples.add(sample);
        }

        if (samples.isEmpty()) {
            throw new IllegalArgumentException("Aucun échantillon exploitable dans " + csvPath);
        }

        return samples;
    }

    public static List<BotTrainingSample> createSyntheticDataset(int sampleCount, long seed) {
        if (sampleCount <= 0) {
            throw new IllegalArgumentException("sampleCount doit être > 0");
        }

        Random random = new Random(seed);
        List<BotTrainingSample> samples = new ArrayList<>(sampleCount);

        for (int sampleIndex = 0; sampleIndex < sampleCount; sampleIndex++) {
            double bombDistance = random.nextDouble();
            double playerDistance = random.nextDouble();
            double wallDensity = random.nextDouble();
            double powerupDensity = random.nextDouble();
            double health = random.nextDouble();
            double bombStock = random.nextDouble();

            SupervisedAction label = labelBySimpleHeuristic(
                    bombDistance,
                    playerDistance,
                    wallDensity,
                    powerupDensity,
                    health,
                    bombStock,
                    random
            );

            samples.add(new BotTrainingSample(
                    bombDistance,
                    playerDistance,
                    wallDensity,
                    powerupDensity,
                    health,
                    bombStock,
                    label
            ));
        }

        return samples;
    }

    private static SupervisedAction labelBySimpleHeuristic(
            double bombDistance,
            double playerDistance,
            double wallDensity,
            double powerupDensity,
            double health,
            double bombStock,
            Random random
    ) {
        if (bombDistance < 0.25) {
            return randomDirection(random);
        }

        if (playerDistance < 0.35 && bombStock > 0.45 && health > 0.30) {
            return SupervisedAction.PLACE_BOMB;
        }

        if (powerupDensity > 0.60 && health < 0.65) {
            return randomDirection(random);
        }

        if (wallDensity > 0.60 && bombStock > 0.35) {
            return SupervisedAction.PLACE_BOMB;
        }

        if (playerDistance < 0.40) {
            return randomDirection(random);
        }

        if (health < 0.25) {
            return SupervisedAction.WAIT;
        }

        return randomDirection(random);
    }

    private static SupervisedAction randomDirection(Random random) {
        return switch (random.nextInt(4)) {
            case 0 -> SupervisedAction.MOVE_NORTH;
            case 1 -> SupervisedAction.MOVE_SOUTH;
            case 2 -> SupervisedAction.MOVE_EAST;
            default -> SupervisedAction.MOVE_WEST;
        };
    }

    private static boolean isHeader(String[] tokens) {
        return tokens[0].trim().equalsIgnoreCase("bombDistance")
                && tokens[1].trim().equalsIgnoreCase("playerDistance")
                && tokens[2].trim().equalsIgnoreCase("wallDensity")
                && tokens[3].trim().equalsIgnoreCase("powerupDensity")
                && tokens[4].trim().equalsIgnoreCase("health")
                && tokens[5].trim().equalsIgnoreCase("bombStock");
    }

    private static double parseDouble(String rawValue, int lineNumber) {
        try {
            return Double.parseDouble(rawValue.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Ligne " + lineNumber + " invalide: " + rawValue, exception);
        }
    }
}

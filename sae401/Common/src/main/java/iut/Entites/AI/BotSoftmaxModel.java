package iut.Entites.AI;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class BotSoftmaxModel {

    private final double[][] weights;
    private final SupervisedAction[] classes;

    public BotSoftmaxModel() {
        this.classes = SupervisedAction.values();
        this.weights = new double[classes.length][BotTrainingSample.FEATURE_COUNT + 1];
    }

    public TrainingStats train(
            List<BotTrainingSample> samples,
            int epochs,
            double learningRate,
            double l2Regularization,
            long seed
    ) {
        if (samples == null || samples.isEmpty()) {
            throw new IllegalArgumentException("Le dataset d'apprentissage est vide");
        }
        if (epochs <= 0) {
            throw new IllegalArgumentException("epochs doit être > 0");
        }

        Random random = new Random(seed);
        List<BotTrainingSample> shuffledSamples = new ArrayList<>(samples);

        double finalLoss = 0.0;
        double finalAccuracy = 0.0;

        for (int epochIndex = 0; epochIndex < epochs; epochIndex++) {
            Collections.shuffle(shuffledSamples, random);

            for (BotTrainingSample sample : shuffledSamples) {
                double[] features = sample.featureVector();
                int trueLabelIndex = sample.action().ordinal();
                double[] probabilities = predictProbabilities(features);

                for (int classIndex = 0; classIndex < classes.length; classIndex++) {
                    double expected = classIndex == trueLabelIndex ? 1.0 : 0.0;
                    double error = probabilities[classIndex] - expected;

                    for (int featureIndex = 0; featureIndex < BotTrainingSample.FEATURE_COUNT; featureIndex++) {
                        double gradient = error * features[featureIndex] + l2Regularization * weights[classIndex][featureIndex];
                        weights[classIndex][featureIndex] -= learningRate * gradient;
                    }

                    int biasIndex = BotTrainingSample.FEATURE_COUNT;
                    weights[classIndex][biasIndex] -= learningRate * error;
                }
            }

            finalLoss = loss(shuffledSamples, l2Regularization);
            finalAccuracy = accuracy(shuffledSamples);
        }

        return new TrainingStats(finalLoss, finalAccuracy, epochs, samples.size());
    }

    public SupervisedAction predict(BotTrainingSample sample) {
        return predict(sample.featureVector());
    }

    public SupervisedAction predict(double[] features) {
        double[] probabilities = predictProbabilities(features);
        int bestIndex = 0;
        double bestScore = probabilities[0];

        for (int classIndex = 1; classIndex < probabilities.length; classIndex++) {
            if (probabilities[classIndex] > bestScore) {
                bestScore = probabilities[classIndex];
                bestIndex = classIndex;
            }
        }
        return classes[bestIndex];
    }

    public double accuracy(List<BotTrainingSample> samples) {
        int goodPredictions = 0;
        for (BotTrainingSample sample : samples) {
            if (predict(sample) == sample.action()) {
                goodPredictions++;
            }
        }
        return samples.isEmpty() ? 0.0 : (double) goodPredictions / samples.size();
    }

    public double loss(List<BotTrainingSample> samples, double l2Regularization) {
        if (samples.isEmpty()) {
            return 0.0;
        }

        double totalLoss = 0.0;
        for (BotTrainingSample sample : samples) {
            double[] probabilities = predictProbabilities(sample.featureVector());
            int trueLabelIndex = sample.action().ordinal();
            double correctClassProbability = Math.max(probabilities[trueLabelIndex], 1e-12);
            totalLoss += -Math.log(correctClassProbability);
        }

        double l2Penalty = 0.0;
        for (int classIndex = 0; classIndex < classes.length; classIndex++) {
            for (int featureIndex = 0; featureIndex < BotTrainingSample.FEATURE_COUNT; featureIndex++) {
                double weightValue = weights[classIndex][featureIndex];
                l2Penalty += weightValue * weightValue;
            }
        }

        return (totalLoss / samples.size()) + (l2Regularization * l2Penalty / 2.0);
    }

    public void save(Path outputPath, TrainingStats stats, String datasetOrigin) throws IOException {
        if (outputPath.getParent() != null) {
            Files.createDirectories(outputPath.getParent());
        }

        StringBuilder builder = new StringBuilder();
        builder.append("# Supervised Bot Model\n");
        builder.append("# type=softmax\n");
        builder.append("# dataset=").append(datasetOrigin).append("\n");
        builder.append("# epochs=").append(stats.epochs()).append("\n");
        builder.append(String.format(Locale.ROOT, "# accuracy=%.6f%n", stats.accuracy()));
        builder.append(String.format(Locale.ROOT, "# loss=%.6f%n", stats.loss()));
        builder.append("action,w_bombDistance,w_playerDistance,w_wallDensity,w_powerupDensity,w_health,w_bombStock,bias\n");

        for (int classIndex = 0; classIndex < classes.length; classIndex++) {
            builder.append(classes[classIndex].name());
            for (int featureIndex = 0; featureIndex <= BotTrainingSample.FEATURE_COUNT; featureIndex++) {
                builder.append(',').append(String.format(Locale.ROOT, "%.8f", weights[classIndex][featureIndex]));
            }
            builder.append('\n');
        }

        Files.writeString(outputPath, builder.toString());
    }

    private double[] predictProbabilities(double[] features) {
        if (features.length != BotTrainingSample.FEATURE_COUNT) {
            throw new IllegalArgumentException("Nombre de features invalide: " + features.length);
        }

        double[] logits = new double[classes.length];
        double maxLogit = Double.NEGATIVE_INFINITY;

        for (int classIndex = 0; classIndex < classes.length; classIndex++) {
            double linearScore = 0.0;
            for (int featureIndex = 0; featureIndex < BotTrainingSample.FEATURE_COUNT; featureIndex++) {
                linearScore += weights[classIndex][featureIndex] * features[featureIndex];
            }
            linearScore += weights[classIndex][BotTrainingSample.FEATURE_COUNT];
            logits[classIndex] = linearScore;
            if (linearScore > maxLogit) {
                maxLogit = linearScore;
            }
        }

        double total = 0.0;
        double[] expScores = new double[classes.length];
        for (int classIndex = 0; classIndex < classes.length; classIndex++) {
            expScores[classIndex] = Math.exp(logits[classIndex] - maxLogit);
            total += expScores[classIndex];
        }

        double[] probabilities = new double[classes.length];
        for (int classIndex = 0; classIndex < classes.length; classIndex++) {
            probabilities[classIndex] = expScores[classIndex] / total;
        }

        return probabilities;
    }

    public record TrainingStats(double loss, double accuracy, int epochs, int sampleCount) {
    }
}

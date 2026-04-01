package iut.Entites.AI;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class SupervisedBotTrainingScript {

    private static final int DEFAULT_EPOCHS = 120;
    private static final double DEFAULT_LEARNING_RATE = 0.08;
    private static final double DEFAULT_L2 = 0.0005;
    private static final int DEFAULT_SYNTHETIC_SAMPLES = 5000;
    private static final long DEFAULT_SEED = 42L;

    private SupervisedBotTrainingScript() {
    }

    public static void main(String[] args) {
        CliConfig config = CliConfig.fromArgs(args);

        try {
            List<BotTrainingSample> allSamples;
            String datasetOrigin;

            if (config.datasetPath() != null) {
                allSamples = SupervisedDatasetLoader.loadFromCsv(config.datasetPath());
                datasetOrigin = config.datasetPath().toString();
            } else {
                allSamples = SupervisedDatasetLoader.createSyntheticDataset(config.syntheticSamples(), config.seed());
                datasetOrigin = "synthetic:" + config.syntheticSamples();
            }

            if (allSamples.size() < 10) {
                throw new IllegalArgumentException("Dataset trop petit: au moins 10 échantillons requis");
            }

            List<BotTrainingSample> shuffled = new ArrayList<>(allSamples);
            Collections.shuffle(shuffled, new Random(config.seed()));

            int splitIndex = (int) Math.floor(shuffled.size() * 0.8);
            splitIndex = Math.max(1, Math.min(splitIndex, shuffled.size() - 1));

            List<BotTrainingSample> trainSamples = shuffled.subList(0, splitIndex);
            List<BotTrainingSample> validationSamples = shuffled.subList(splitIndex, shuffled.size());

            BotSoftmaxModel model = new BotSoftmaxModel();
            BotSoftmaxModel.TrainingStats trainStats = model.train(
                    trainSamples,
                    config.epochs(),
                    config.learningRate(),
                    config.l2Regularization(),
                    config.seed()
            );

            double validationAccuracy = model.accuracy(validationSamples);
            double validationLoss = model.loss(validationSamples, config.l2Regularization());

            model.save(config.outputModelPath(), trainStats, datasetOrigin);

            System.out.println("=== Supervised Bot Training terminé ===");
            System.out.println("Dataset     : " + datasetOrigin);
            System.out.println("Train size  : " + trainSamples.size());
            System.out.println("Val size    : " + validationSamples.size());
            System.out.printf("Train acc   : %.4f%n", trainStats.accuracy());
            System.out.printf("Train loss  : %.4f%n", trainStats.loss());
            System.out.printf("Val acc     : %.4f%n", validationAccuracy);
            System.out.printf("Val loss    : %.4f%n", validationLoss);
            System.out.println("Modèle écrit: " + config.outputModelPath());

        } catch (Exception exception) {
            System.err.println("Erreur entraînement supervisé: " + exception.getMessage());
            exception.printStackTrace();
            System.exit(1);
        }
    }

    private record CliConfig(
            Path datasetPath,
            Path outputModelPath,
            int epochs,
            double learningRate,
            double l2Regularization,
            int syntheticSamples,
            long seed
    ) {
        private static CliConfig fromArgs(String[] args) {
            Path datasetPath = null;
            Path outputModelPath = Paths.get("Common", "target", "supervised", "bot-supervised-model.csv");
            int epochs = DEFAULT_EPOCHS;
            double learningRate = DEFAULT_LEARNING_RATE;
            double l2Regularization = DEFAULT_L2;
            int syntheticSamples = DEFAULT_SYNTHETIC_SAMPLES;
            long seed = DEFAULT_SEED;

            for (String argument : args) {
                if (argument.startsWith("--dataset=")) {
                    datasetPath = Paths.get(argument.substring("--dataset=".length())).normalize();
                } else if (argument.startsWith("--output=")) {
                    outputModelPath = Paths.get(argument.substring("--output=".length())).normalize();
                } else if (argument.startsWith("--epochs=")) {
                    epochs = Integer.parseInt(argument.substring("--epochs=".length()));
                } else if (argument.startsWith("--lr=")) {
                    learningRate = Double.parseDouble(argument.substring("--lr=".length()));
                } else if (argument.startsWith("--l2=")) {
                    l2Regularization = Double.parseDouble(argument.substring("--l2=".length()));
                } else if (argument.startsWith("--synthetic=")) {
                    syntheticSamples = Integer.parseInt(argument.substring("--synthetic=".length()));
                } else if (argument.startsWith("--seed=")) {
                    seed = Long.parseLong(argument.substring("--seed=".length()));
                } else if ("--help".equals(argument) || "-h".equals(argument)) {
                    printHelpAndExit();
                }
            }

            return new CliConfig(
                    datasetPath,
                    outputModelPath,
                    epochs,
                    learningRate,
                    l2Regularization,
                    syntheticSamples,
                    seed
            );
        }

        private static void printHelpAndExit() {
            System.out.println("Usage: SupervisedBotTrainingScript [options]");
            System.out.println("--dataset=<path>     CSV de dataset supervisé (optionnel)");
            System.out.println("--output=<path>      Fichier modèle de sortie (défaut: Common/target/supervised/bot-supervised-model.csv)");
            System.out.println("--epochs=<int>       Nombre d'époques (défaut: 120)");
            System.out.println("--lr=<double>        Learning rate SGD (défaut: 0.08)");
            System.out.println("--l2=<double>        L2 regularization (défaut: 0.0005)");
            System.out.println("--synthetic=<int>    Taille dataset synthétique si --dataset absent (défaut: 5000)");
            System.out.println("--seed=<long>        Seed aléatoire (défaut: 42)");
            System.exit(0);
        }
    }
}

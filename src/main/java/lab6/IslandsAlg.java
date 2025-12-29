package lab6;

import org.uncommons.watchmaker.framework.*;
import org.uncommons.watchmaker.framework.islands.IslandEvolution;
import org.uncommons.watchmaker.framework.islands.IslandEvolutionObserver;
import org.uncommons.watchmaker.framework.islands.Migration;
import org.uncommons.watchmaker.framework.islands.RingMigration;
import org.uncommons.watchmaker.framework.operators.EvolutionPipeline;
import org.uncommons.watchmaker.framework.selection.RouletteWheelSelection;
import org.uncommons.watchmaker.framework.termination.GenerationCount;

import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;

public class IslandsAlg {
    static RunResult runIslandAlgorithm(
            int dimension,
            int complexity,
            int populationSize,
            int generations,
            int islandCount,
            long seed
    ) {
        Random random = new Random(seed);

        CandidateFactory<double[]> factory = new MyFactory(dimension);

        ArrayList<EvolutionaryOperator<double[]>> operators = new ArrayList<>();
        operators.add(new MyCrossover());
        operators.add(new MyMutation());
        EvolutionPipeline<double[]> pipeline = new EvolutionPipeline<>(operators);

        SelectionStrategy<Object> selection = new RouletteWheelSelection();
        FitnessEvaluator<double[]> evaluator =
                new MultiFitnessFunction(dimension, complexity);

        Migration migration = new RingMigration();

        IslandEvolution<double[]> islandModel = new IslandEvolution<>(
                islandCount,
                migration,
                factory,
                pipeline,
                evaluator,
                selection,
                random
        );

        final double[] bestFitness = {Double.MAX_VALUE};

        islandModel.addEvolutionObserver(new IslandEvolutionObserver<double[]>() {
            @Override
            public void populationUpdate(PopulationData populationData) {
                bestFitness[0] = Math.min(
                        bestFitness[0],
                        populationData.getBestCandidateFitness()
                );
            }

            @Override
            public void islandPopulationUpdate(int i, PopulationData populationData) {
                // intentionally empty — avoid I/O overhead
            }
        });

        TerminationCondition terminate = new GenerationCount(generations);

        long start = System.nanoTime();
        islandModel.evolve(populationSize, 1, 50, 2, terminate);
        long end = System.nanoTime();

        double timeSeconds = (end - start) / 1e9;

        return new RunResult(timeSeconds, bestFitness[0]);
    }

    public static void main(String[] args) {
        int dimension = 20;
        int populationSize = 100;
        int generations = 2000;
        int islandCount = 3;

        int[] complexities = {1, 5, 10, 20, 50, 100, 200};

        int runsPerPoint = 3; // average over runs

        try (FileWriter writer = new FileWriter("data/island_complexity.csv")) {
            writer.write("complexity,time_seconds,best_fitness\n");

            // JVM warm-up
            runIslandAlgorithm(
                    dimension, 1, populationSize, generations, islandCount, 0L
            );

            for (int complexity : complexities) {

                double sumTime = 0.0;
                double sumFitness = 0.0;

                for (int r = 0; r < runsPerPoint; r++) {
                    RunResult result = runIslandAlgorithm(
                            dimension,
                            complexity,
                            populationSize,
                            generations,
                            islandCount,
                            1000L + r
                    );

                    sumTime += result.timeSeconds;
                    sumFitness += result.bestFitness;
                }

                double avgTime = sumTime / runsPerPoint;
                double avgFitness = sumFitness / runsPerPoint;

                writer.write(
                        complexity + "," + avgTime + "," + avgFitness + "\n"
                );
                writer.flush();

                System.out.printf(
                        "Complexity %d → time=%.3fs, fitness=%.6f%n",
                        complexity, avgTime, avgFitness
                );
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        System.out.println("Saved results to island_complexity.csv");
    }
}

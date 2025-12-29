package lab6;

import org.uncommons.watchmaker.framework.*;
import org.uncommons.watchmaker.framework.operators.EvolutionPipeline;
import org.uncommons.watchmaker.framework.selection.RouletteWheelSelection;
import org.uncommons.watchmaker.framework.termination.GenerationCount;

import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

public class MasterSlaveAlg {
    static RunResult runSteadyStateAlgorithm(
            int dimension,
            int complexity,
            int populationSize,
            int generations,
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

        AbstractEvolutionEngine<double[]> algorithm =
                new SteadyStateEvolutionEngine<>(
                        factory,
                        pipeline,
                        evaluator,
                        selection,
                        populationSize,
                        false,
                        random
                );

        algorithm.setSingleThreaded(false);

        final double[] bestFitness = {Double.MAX_VALUE};

        algorithm.addEvolutionObserver(populationData -> {
            bestFitness[0] = Math.min(
                    bestFitness[0],
                    populationData.getBestCandidateFitness()
            );
        });

        TerminationCondition terminate = new GenerationCount(generations);

        long start = System.nanoTime();
        algorithm.evolve(populationSize, 1, terminate);
        long end = System.nanoTime();

        double timeSeconds = (end - start) / 1e9;

        return new RunResult(timeSeconds, bestFitness[0]);
    }


    public static void main(String[] args) {
        int dimension = 20;
        int populationSize = 100;
        int generations = 2000;

        int[] complexities = {1, 5, 10, 20, 50, 100, 200};
        int runsPerPoint = 3;

        try (FileWriter writer = new FileWriter("data/steady_state_complexity.csv")) {
            writer.write("complexity,time_seconds,best_fitness\n");

            // JVM warm-up
            runSteadyStateAlgorithm(
                    dimension, 1, populationSize, generations, 0L
            );

            for (int complexity : complexities) {

                double sumTime = 0.0;
                double sumFitness = 0.0;

                for (int r = 0; r < runsPerPoint; r++) {
                    RunResult rsl = runSteadyStateAlgorithm(
                            dimension,
                            complexity,
                            populationSize,
                            generations,
                            1000L + r
                    );

                    sumTime += rsl.timeSeconds;
                    sumFitness += rsl.bestFitness;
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
    }
}

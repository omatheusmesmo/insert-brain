package dev.omatheusmesmo.insertbrain;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * A genetic algorithm over the weights of networks: the best ones stay as they are, and their changed copies replace the
 * others.
 *
 * @param population how many networks play in each generation
 * @param parents    how many of the best ones have children
 * @param elite      how many of the best ones play again without a change
 */
record Evolution(int population, int parents, int elite) {

    private static final double CHANCE_OF_TWO_PARENTS = 0.3;
    private static final double SMALLEST_SHARE = 0.02;
    private static final double SMALLEST_STEP = 0.02;
    private static final double LARGEST_STEP = 0.5;

    List<float[]> first(RandomGenerator random) {
        List<float[]> networks = new ArrayList<>(population);
        for (int i = 0; i < population; i++) {
            networks.add(Network.randomWeights(random));
        }
        return networks;
    }

    /** @param ranked the weights of the previous generation, from the best one on */
    List<float[]> next(List<float[]> ranked, RandomGenerator random) {
        List<float[]> networks = new ArrayList<>(ranked.subList(0, elite));
        while (networks.size() < population) {
            float[] child = ranked.get(random.nextInt(parents)).clone();
            if (random.nextDouble() < CHANCE_OF_TWO_PARENTS) {
                mix(child, ranked.get(random.nextInt(parents)), random);
            }
            mutate(child, random);
            networks.add(child);
        }
        return networks;
    }

    /** Takes whole hidden units from the other parent, because a unit only makes sense with all its weights. */
    private static void mix(float[] child, float[] other, RandomGenerator random) {
        int outputStart = (Senses.SIZE + 1) * Network.HIDDEN;
        for (int unit = 0; unit < Network.HIDDEN; unit++) {
            if (random.nextBoolean()) {
                for (int weight = unit; weight < outputStart; weight += Network.HIDDEN) {
                    child[weight] = other[weight];
                }
                int moves = Move.ALL.length;
                System.arraycopy(other, outputStart + unit * moves, child, outputStart + unit * moves, moves);
            }
        }
    }

    /** Few weights or many, a little or a lot: what helps changes during the training, so each child tries its own. */
    private static void mutate(float[] weights, RandomGenerator random) {
        double share = between(SMALLEST_SHARE, 1, random);
        double step = between(SMALLEST_STEP, LARGEST_STEP, random);
        for (int i = 0; i < weights.length; i++) {
            if (random.nextDouble() < share) {
                weights[i] += (float) (step * random.nextGaussian());
            }
        }
    }

    /** Every order of magnitude is as likely as the others. */
    private static double between(double low, double high, RandomGenerator random) {
        return low * Math.pow(high / low, random.nextDouble());
    }
}

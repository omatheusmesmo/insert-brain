package dev.omatheusmesmo.insertbrain;

import java.util.random.RandomGenerator;

/**
 * A network with one hidden layer. All weights are in one array, which is what evolution changes.
 *
 * <p>The weights of an input are next to each other, so the inner loop adds a scaled row to the sums. The JIT compiler
 * can turn that into SIMD instructions, which it may not do for a sum of products, and inputs that are zero cost nothing.
 */
final class Network {

    static final int HIDDEN = 32;
    static final int WEIGHTS = (Senses.SIZE + 1) * HIDDEN + (HIDDEN + 1) * Move.ALL.length;

    private static final int OUTPUT_START = (Senses.SIZE + 1) * HIDDEN;

    private final float[] weights;
    private final float[] hidden = new float[HIDDEN];
    private final float[] output = new float[Move.ALL.length];

    Network(float[] weights) {
        if (weights.length != WEIGHTS) {
            throw new IllegalArgumentException("Expected " + WEIGHTS + " weights, not " + weights.length);
        }
        this.weights = weights;
    }

    static float[] randomWeights(RandomGenerator random) {
        float[] weights = new float[WEIGHTS];
        double inputScale = 1 / Math.sqrt(HIDDEN);
        double outputScale = 1 / Math.sqrt(HIDDEN);
        for (int i = 0; i < WEIGHTS; i++) {
            weights[i] = (float) (random.nextGaussian() * (i < OUTPUT_START ? inputScale : outputScale));
        }
        return weights;
    }

    /** @return The move with the highest score. */
    Move decide(float[] senses) {
        System.arraycopy(weights, Senses.SIZE * HIDDEN, hidden, 0, HIDDEN);
        for (int input = 0; input < Senses.SIZE; input++) {
            if (senses[input] != 0) {
                addScaled(senses[input], input * HIDDEN, hidden);
            }
        }
        int moves = output.length;
        System.arraycopy(weights, OUTPUT_START + HIDDEN * moves, output, 0, moves);
        for (int unit = 0; unit < HIDDEN; unit++) {
            addScaled((float) Math.tanh(hidden[unit]), OUTPUT_START + unit * moves, output);
        }
        int best = 0;
        for (int move = 1; move < moves; move++) {
            if (output[move] > output[best]) {
                best = move;
            }
        }
        return Move.ALL[best];
    }

    private void addScaled(float scale, int start, float[] sums) {
        for (int i = 0; i < sums.length; i++) {
            sums[i] += scale * weights[start + i];
        }
    }
}

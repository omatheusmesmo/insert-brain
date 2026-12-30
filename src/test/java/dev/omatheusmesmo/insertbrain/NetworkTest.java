package dev.omatheusmesmo.insertbrain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NetworkTest {

    private static final int OUTPUT_START = (Senses.SIZE + 1) * Network.HIDDEN;

    @Test
    @DisplayName("an input reaches a move through the weights of one hidden unit")
    void followsTheWeights() {
        int input = 7;
        int unit = 3;
        float[] weights = new float[Network.WEIGHTS];
        weights[input * Network.HIDDEN + unit] = 2;
        weights[OUTPUT_START + unit * Move.ALL.length + Move.RUNNING_JUMP.ordinal()] = 1;
        weights[OUTPUT_START + Network.HIDDEN * Move.ALL.length + Move.BACK.ordinal()] = 0.5f;
        Network network = new Network(weights);

        float[] senses = new float[Senses.SIZE];
        assertEquals(Move.BACK, network.decide(senses));

        senses[input] = 1;
        assertEquals(Move.RUNNING_JUMP, network.decide(senses));

        senses[input] = -1;
        assertEquals(Move.BACK, network.decide(senses));
    }

    @Test
    @DisplayName("weights of another size are refused")
    void refusesOtherSizes() {
        assertThrows(IllegalArgumentException.class, () -> new Network(new float[Network.WEIGHTS - 1]));
    }
}

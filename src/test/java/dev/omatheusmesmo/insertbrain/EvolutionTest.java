package dev.omatheusmesmo.insertbrain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvolutionTest {

    private static final Evolution EVOLUTION = new Evolution(32, 4, 2);
    private static final int WEIGHTS_THAT_COUNT = 20;

    @Test
    @DisplayName("the best networks play again without a change")
    void keepsTheElite() {
        List<float[]> ranked = EVOLUTION.first(Training.random(1));

        List<float[]> next = EVOLUTION.next(ranked, Training.random(2));

        assertEquals(32, next.size());
        assertSame(ranked.get(0), next.get(0));
        assertSame(ranked.get(1), next.get(1));
    }

    @Test
    @DisplayName("the same seed gives the same networks")
    void isReproducible() {
        List<float[]> ranked = EVOLUTION.first(Training.random(1));

        List<float[]> once = EVOLUTION.next(ranked, Training.random(3));
        List<float[]> again = EVOLUTION.next(EVOLUTION.first(Training.random(1)), Training.random(3));

        for (int i = 0; i < once.size(); i++) {
            assertArrayEquals(once.get(i), again.get(i));
        }
    }

    @Test
    @DisplayName("it gets closer to a goal that only the score knows")
    void improves() {
        var random = Training.random(4);
        Comparator<float[]> closest = Comparator.comparingDouble(EvolutionTest::distanceToOnes);
        List<float[]> networks = EVOLUTION.first(random).stream().sorted(closest).toList();
        double before = distanceToOnes(networks.getFirst());

        for (int generation = 0; generation < 60; generation++) {
            networks = EVOLUTION.next(networks, random).stream().sorted(closest).toList();
        }

        assertTrue(distanceToOnes(networks.getFirst()) < before / 2);
    }

    private static double distanceToOnes(float[] weights) {
        double sum = 0;
        for (int i = 0; i < WEIGHTS_THAT_COUNT; i++) {
            sum += (weights[i] - 1) * (weights[i] - 1);
        }
        return sum;
    }
}

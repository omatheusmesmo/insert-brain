package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.insertbrain.Attempt.End;
import dev.omatheusmesmo.insertbrain.LevelRun.Snapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlacesTest {

    private static final Snapshot EASY = new Snapshot(260, new byte[0]);
    private static final Snapshot HARD = new Snapshot(520, new byte[0]);

    private final RandomGenerator random = Training.random(1);
    private final Places places = new Places();

    @Test
    @DisplayName("before anyone gets anywhere, the level begins at its start")
    void knowsNothingAtFirst() {
        assertNull(places.choose(random));
    }

    @Test
    @DisplayName("tries begin more often at the place after which most fail")
    void prefersTheHardPlace() {
        LevelRun run = new LevelRun(0, new Attempt(End.DIED, 700, 500, 0), List.of(EASY, HARD));
        places.learn(List.of(run, run, run), random);

        int hard = 0;
        for (int i = 0; i < 1_000; i++) {
            hard += places.choose(random) == HARD ? 1 : 0;
        }

        assertTrue(hard > 900, hard + " of 1000");
        assertTrue(hard < 1_000, "the easy place is still practised");
    }
}

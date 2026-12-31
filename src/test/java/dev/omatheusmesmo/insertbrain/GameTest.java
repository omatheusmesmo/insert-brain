package dev.omatheusmesmo.insertbrain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Needs a cartridge, which this project does not contain. */
@EnabledIfEnvironmentVariable(named = "MARIO_ROM", matches = ".+")
class GameTest {

    private static final int NETWORKS = 6;

    private Path rom;

    @BeforeEach
    void findCartridge() {
        rom = Path.of(System.getenv("MARIO_ROM"));
    }

    @Test
    @DisplayName("a try ends the same with and without somebody who watches")
    void watchingChangesNothing() throws IOException {
        Game alone = new Game(rom);
        Game watched = new Game(rom);
        watched.onFrame(nes -> { });

        for (int seed = 0; seed < NETWORKS; seed++) {
            Network network = new Network(Network.randomWeights(Training.random(seed)));

            assertEquals(watched.playMenu(network, Training.random(seed)), alone.playMenu(network, Training.random(seed)));
            assertEquals(watched.playLevel(network, Training.random(seed)), alone.playLevel(network, Training.random(seed)));
        }
    }

    @Test
    @DisplayName("somebody who presses nothing stays at the selection of the game")
    void waitsForSomebodyToChoose() throws IOException {
        Attempt attempt = new Game(rom).playMenu(new Network(new float[Network.WEIGHTS]), Training.random(1));

        assertEquals(Attempt.End.STUCK_AT_THE_SELECTION, attempt.end());
        assertEquals(0, attempt.screensLeft());
    }

    @Test
    @DisplayName("a try does not depend on the ones before it")
    void triesAreIndependent() throws IOException {
        Game used = new Game(rom);
        Network network = new Network(Network.randomWeights(Training.random(1)));
        Attempt first = used.playLevel(network, Training.random(7));
        used.playMenu(network, Training.random(8));
        used.playFromPowerOn(network, Training.random(9));

        assertEquals(first, used.playLevel(network, Training.random(7)));
        assertTrue(first.distance() > 0);
    }

    @Test
    @DisplayName("a try from a snapshot begins where the snapshot was taken and always goes the same way")
    void continuesFromASnapshot() throws IOException {
        Game game = new Game(rom);
        LevelRun.Snapshot snapshot = IntStream.range(0, 100)
                .mapToObj(seed -> game.playLevelFrom(null, hopper(), Training.random(seed)).snapshots())
                .filter(found -> !found.isEmpty())
                .findFirst().orElseThrow().getLast();

        LevelRun once = game.playLevelFrom(snapshot, hopper(), Training.random(5));
        LevelRun again = new Game(rom).playLevelFrom(snapshot, hopper(), Training.random(5));

        assertEquals(snapshot.x(), once.from());
        assertTrue(once.attempt().distance() >= snapshot.x());
        assertEquals(once.attempt(), again.attempt());
    }

    /** Runs, and jumps again each time it has let the button go. */
    private static Network hopper() {
        float[] weights = new float[Network.WEIGHTS];
        int outputs = (Senses.SIZE + 1) * Network.HIDDEN;
        int jumpedBefore = Senses.SIZE - Move.ALL.length + Move.RUNNING_JUMP.ordinal();
        weights[jumpedBefore * Network.HIDDEN] = 1;
        weights[outputs + Move.RUN.ordinal()] = 1;
        weights[outputs + Network.HIDDEN * Move.ALL.length + Move.RUNNING_JUMP.ordinal()] = 0.5f;
        return new Network(weights);
    }
}

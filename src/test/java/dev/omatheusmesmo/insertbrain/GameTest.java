package dev.omatheusmesmo.insertbrain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;
import java.nio.file.Path;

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
}

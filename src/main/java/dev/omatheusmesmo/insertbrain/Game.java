package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.selfmat.nes.emulator.core.Nes;
import dev.omatheusmesmo.selfmat.nes.emulator.core.input.Button;
import dev.omatheusmesmo.selfmat.nes.emulator.core.rom.RomLoader;
import dev.omatheusmesmo.insertbrain.Attempt.End;
import dev.omatheusmesmo.insertbrain.MarioMemory.Screen;

import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;

/**
 * A console with Super Mario Bros. and Duck Hunt, without a window. One thread can use it at a time.
 *
 * <p>The game always does the same for the same buttons, so a network could learn one sequence by heart. Each try
 * therefore begins after a random wait, and now and then the console keeps the previous move for one decision more.
 */
final class Game {

    static final int FRAMES_PER_DECISION = 4;

    private static final int LONGEST_WAIT = 32;
    private static final double CHANCE_TO_KEEP_A_MOVE = 0.1;
    private static final int PATIENCE = 180;
    private static final int LONGEST_MENU = 240;
    private static final int LONGEST_RUN = 60 * 180;
    private static final int FRAMES_UNTIL_THE_SELECTION = 150;
    private static final int LONGEST_SETUP = 1_200;

    private final Nes nes;
    private final MarioMemory memory;
    private final Senses senses = new Senses();
    private final byte[] powerOn;
    private final byte[] selection;
    private final byte[] level;

    private Consumer<Nes> onFrame;
    private boolean complete;
    private long frames;

    Game(Path rom) throws IOException {
        nes = new Nes(new RomLoader().loadRom(rom.toString()));
        nes.apu().setRecording(false);
        memory = new MarioMemory(nes.bus());
        powerOn = nes.saveState();
        hold(Move.NOTHING, FRAMES_UNTIL_THE_SELECTION);
        selection = nes.saveState();
        while (!memory.isPlaying()) {
            nes.controller1().setPressed(frames / 8 % 4 == 0 ? Button.START.mask() : 0);
            runFrame();
            if (frames > LONGEST_SETUP) {
                throw new IOException("This is not the cartridge with Super Mario Bros. and Duck Hunt: " + rom);
            }
        }
        level = nes.saveState();
    }

    /** @param action receives the console after each frame, for example to record the picture. */
    void onFrame(Consumer<Nes> action) {
        onFrame = action;
        nes.apu().setRecording(true);
    }

    /** @return All frames that this console ran. */
    long frames() {
        return frames;
    }

    /** Leaves the selection of the game and the title. */
    Attempt playMenu(Network network, RandomGenerator random) {
        long start = begin(selection, random);
        Player player = new Player(network, random);
        while (memory.screen() != Screen.LEVEL) {
            if (frames - start > LONGEST_MENU) {
                End end = memory.screen() == Screen.TITLE ? End.STUCK_AT_THE_TITLE : End.STUCK_AT_THE_SELECTION;
                return new Attempt(end, 0, (int) (frames - start));
            }
            player.decide();
        }
        return new Attempt(End.FINISHED, 0, (int) (frames - start));
    }

    /** Plays level 1-1 until Mario holds the pole, dies or gets no further for three seconds. */
    Attempt playLevel(Network network, RandomGenerator random) {
        return playLevel(new Player(network, random), begin(level, random));
    }

    /**
     * Turns the console on and leaves everything to the network, until level 1-2 begins. The console does all its work
     * here, also the part that nobody sees, because these runs are the ones that count.
     */
    Attempt playFromPowerOn(Network network, RandomGenerator random) {
        complete = true;
        try {
            return playEverything(network, random);
        } finally {
            complete = false;
        }
    }

    private Attempt playEverything(Network network, RandomGenerator random) {
        long start = begin(powerOn, random);
        Player player = new Player(network, random);
        while (!memory.isPlaying() || memory.screen() != Screen.LEVEL) {
            if (frames - start > LONGEST_SETUP) {
                End end = switch (memory.screen()) {
                    case SELECTION -> End.STUCK_AT_THE_SELECTION;
                    case TITLE -> End.STUCK_AT_THE_TITLE;
                    case LEVEL -> End.STUCK;
                };
                return new Attempt(end, 0, (int) (frames - start));
            }
            player.decide();
        }
        Attempt attempt = playLevel(player, frames);
        while (attempt.end() == End.FINISHED && memory.finishedLevels() == 0) {
            if (frames - start > LONGEST_RUN) {
                return new Attempt(End.STUCK, attempt.distance(), (int) (frames - start));
            }
            player.decide();
        }
        return new Attempt(attempt.end(), attempt.distance(), (int) (frames - start));
    }

    private Attempt playLevel(Player player, long start) {
        int distance = memory.x();
        long lastProgress = frames;
        while (true) {
            player.decide();
            int duration = (int) (frames - start);
            if (memory.isDead()) {
                return new Attempt(End.DIED, distance, duration);
            }
            if (memory.x() > distance) {
                distance = memory.x();
                lastProgress = frames;
            }
            if (memory.isOnThePole()) {
                return new Attempt(End.FINISHED, distance, duration);
            }
            if (frames - lastProgress > PATIENCE) {
                return new Attempt(End.STUCK, distance, duration);
            }
        }
    }

    private long begin(byte[] state, RandomGenerator random) {
        nes.loadState(state);
        long start = frames;
        hold(Move.NOTHING, random.nextInt(LONGEST_WAIT));
        return start;
    }

    private void hold(Move move, int count) {
        nes.controller1().setPressed(move.buttons());
        for (int frame = 0; frame < count; frame++) {
            runFrame();
        }
    }

    private void runFrame() {
        frames++;
        if (onFrame != null) {
            nes.runFrame();
            onFrame.accept(nes);
        } else if (complete) {
            nes.runFrame();
        } else {
            nes.runFrameUnseen();
        }
    }

    private final class Player {

        private final Network network;
        private final RandomGenerator random;
        private Move move = Move.NOTHING;

        Player(Network network, RandomGenerator random) {
            this.network = network;
            this.random = random;
        }

        void decide() {
            Move wanted = network.decide(senses.read(memory, move));
            if (random.nextDouble() >= CHANCE_TO_KEEP_A_MOVE) {
                move = wanted;
            }
            hold(move, FRAMES_PER_DECISION);
        }
    }
}

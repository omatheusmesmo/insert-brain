package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.selfmat.nes.emulator.core.Nes;
import dev.omatheusmesmo.selfmat.nes.emulator.core.input.Button;
import dev.omatheusmesmo.selfmat.nes.emulator.core.rom.RomLoader;
import dev.omatheusmesmo.insertbrain.Attempt.End;
import dev.omatheusmesmo.insertbrain.LevelRun.Snapshot;
import dev.omatheusmesmo.insertbrain.MarioMemory.Screen;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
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
    /** In the middle of the level a long wait could be the reason why Mario dies. */
    private static final int LONGEST_WAIT_AT_A_PLACE = 8;
    /** A moment is only worth keeping if Mario got this much further, because otherwise he may have been lost already. */
    private static final int PROOF_THAT_IT_GOES_ON = 128;
    private static final double CHANCE_TO_KEEP_A_MOVE = 0.1;
    private static final int PATIENCE = 180;
    private static final int LONGEST_RUN = 60 * 180;
    private static final int FRAMES_UNTIL_THE_SELECTION = 150;
    private static final int LONGEST_MENU = FRAMES_UNTIL_THE_SELECTION + 240;
    private static final int LONGEST_SETUP = 1_200;

    private final Nes nes;
    private final MarioMemory memory;
    private final Senses senses = new Senses();
    private final byte[] powerOn;
    private final byte[] level;

    private Consumer<Nes> onFrame;
    private boolean complete;
    private long frames;

    Game(Path rom) throws IOException {
        nes = new Nes(new RomLoader().loadRom(rom.toString()));
        nes.apu().setRecording(false);
        memory = new MarioMemory(nes.bus());
        powerOn = nes.saveState();
        hold(Move.NOTHING.buttons(), FRAMES_UNTIL_THE_SELECTION);
        while (!memory.isPlaying()) {
            nes.controller1().setPressed(frames / 8 % 4 == 0 ? Button.START.mask() : 0);
            runFrame();
            if (frames > LONGEST_SETUP) {
                throw new IOException("This is not the cartridge with Super Mario Bros. and Duck Hunt: " + rom);
            }
        }
        level = nes.saveState();
        frames = 0;
    }

    /** @param action receives the console after each frame, for example to record the picture. */
    void onFrame(Consumer<Nes> action) {
        onFrame = action;
        nes.apu().setRecording(true);
    }

    /** @return All frames that networks played on this console. */
    long frames() {
        return frames;
    }

    /**
     * Turns the console on, and leaves the selection of the game and the title. It begins where the complete runs begin,
     * because a network that only knew the finished picture of the menu could be lost before it.
     */
    Attempt playMenu(Network network, RandomGenerator random) {
        long start = begin(powerOn, LONGEST_WAIT, random);
        Player player = new Player(network, random);
        while (memory.screen() != Screen.LEVEL) {
            if (frames - start > LONGEST_MENU) {
                End end = memory.screen() == Screen.TITLE ? End.STUCK_AT_THE_TITLE : End.STUCK_AT_THE_SELECTION;
                return new Attempt(end, 0, (int) (frames - start), 0);
            }
            player.decide();
        }
        return new Attempt(End.FINISHED, 0, (int) (frames - start), 0);
    }

    /** Plays level 1-1 until Mario holds the pole, dies or gets no further for three seconds. */
    Attempt playLevel(Network network, RandomGenerator random) {
        return playLevel(new Player(network, random), begin(level, LONGEST_WAIT, random), null);
    }

    /**
     * Like {@link #playLevel(Network, RandomGenerator)}, and also keeps moments from which others can begin.
     *
     * @param from where to begin, or null for the start of the level
     */
    LevelRun playLevelFrom(Snapshot from, Network network, RandomGenerator random) {
        long start = from == null ? begin(level, LONGEST_WAIT, random)
                : begin(from.state(), LONGEST_WAIT_AT_A_PLACE, random);
        List<Snapshot> snapshots = new ArrayList<>();
        int startX = from == null ? 0 : from.x();
        Attempt attempt = playLevel(new Player(network, random), start, snapshots);
        snapshots.removeIf(snapshot -> attempt.end() != End.FINISHED
                && attempt.distance() < snapshot.x() + PROOF_THAT_IT_GOES_ON);
        return new LevelRun(startX, attempt, snapshots);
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
        long start = begin(powerOn, LONGEST_WAIT, random);
        Player player = new Player(network, random);
        while (!memory.isPlaying() || memory.screen() != Screen.LEVEL) {
            if (frames - start > LONGEST_SETUP) {
                End end = switch (memory.screen()) {
                    case SELECTION -> End.STUCK_AT_THE_SELECTION;
                    case TITLE -> End.STUCK_AT_THE_TITLE;
                    case LEVEL -> End.STUCK;
                };
                return new Attempt(end, 0, (int) (frames - start), 0);
            }
            player.decide();
        }
        Attempt attempt = playLevel(player, frames, null);
        while (attempt.end() == End.FINISHED && memory.finishedLevels() == 0) {
            if (frames - start > LONGEST_RUN) {
                return new Attempt(End.STUCK, attempt.distance(), (int) (frames - start), attempt.defeated());
            }
            player.decide();
        }
        return new Attempt(attempt.end(), attempt.distance(), (int) (frames - start), attempt.defeated());
    }

    /** @param snapshots receives the first moment on the ground in each new place, or null if nobody needs them */
    private Attempt playLevel(Player player, long start, List<Snapshot> snapshots) {
        int distance = memory.x();
        int place = distance / Places.WIDTH;
        long lastProgress = frames;
        int defeated = 0;
        boolean[] counted = new boolean[MarioMemory.ENEMIES];
        while (true) {
            player.decide();
            int duration = (int) (frames - start);
            for (int slot = 0; slot < counted.length; slot++) {
                boolean out = memory.isDefeated(slot);
                if (out && !counted[slot]) {
                    defeated++;
                }
                counted[slot] = memory.hasEnemy(slot) && (counted[slot] || out);
            }
            if (memory.isDead()) {
                return new Attempt(End.DIED, distance, duration, defeated);
            }
            if (memory.x() > distance) {
                distance = memory.x();
                lastProgress = frames;
            }
            if (memory.isOnThePole()) {
                return new Attempt(End.FINISHED, distance, duration, defeated);
            }
            if (snapshots != null && distance / Places.WIDTH > place && memory.isPlaying() && memory.isOnTheGround()) {
                place = distance / Places.WIDTH;
                snapshots.add(new Snapshot(memory.x(), nes.saveState()));
            }
            if (frames - lastProgress > PATIENCE) {
                return new Attempt(End.STUCK, distance, duration, defeated);
            }
        }
    }

    private long begin(byte[] state, int longestWait, RandomGenerator random) {
        nes.loadState(state);
        long start = frames;
        hold(Move.NOTHING.buttons(), random.nextInt(longestWait));
        return start;
    }

    private void hold(int buttons, int count) {
        nes.controller1().setPressed(buttons);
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
            Move before = move;
            Move wanted = network.decide(senses.read(memory, move));
            if (random.nextDouble() >= CHANCE_TO_KEEP_A_MOVE) {
                move = wanted;
            }
            if (memory.screen() == Screen.LEVEL) {
                hold(move.buttonsAtFirst(before, memory.isPlaying() && memory.isStandingStill()), 1);
                hold(move.buttonsInTheLevel(), FRAMES_PER_DECISION - 1);
            } else {
                hold(move.buttons(), FRAMES_PER_DECISION);
            }
        }
    }
}

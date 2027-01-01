package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.selfmat.nes.emulator.core.memory.Bus;

/**
 * The variables of Super Mario Bros. in the memory of the console. The addresses come from the disassembly of the game
 * by doppelganger. The cartridge with Duck Hunt uses the same ones once Super Mario Bros. runs.
 */
final class MarioMemory {

    static final int ENEMIES = 5;
    static final int TILE = 16;

    private static final int SCREENS_IN_MEMORY = 2;
    private static final int COLUMNS_PER_SCREEN = 16;
    private static final int ROWS = 13;
    private static final int FIRST_ROW_Y = 32;

    private static final int PLAYER_STATE = 0x0E;
    private static final int ENEMY_ACTIVE = 0x0F;
    private static final int FLOAT_STATE = 0x1D;
    private static final int ENEMY_STATE = 0x1E;
    private static final int SPEED_X = 0x57;
    private static final int ENEMY_SPEED_X = 0x58;
    private static final int PAGE_X = 0x6D;
    private static final int ENEMY_PAGE_X = 0x6E;
    private static final int X = 0x86;
    private static final int ENEMY_X = 0x87;
    private static final int SPEED_Y = 0x9F;
    private static final int PAGE_Y = 0xB5;
    private static final int Y = 0xCE;
    private static final int ENEMY_Y = 0xCF;
    private static final int BLOCKS = 0x500;
    private static final int SIZE = 0x756;
    private static final int LIVES = 0x75A;
    private static final int WORLD = 0x75F;
    private static final int LEVEL = 0x760;
    private static final int MODE = 0x770;
    private static final int TASK = 0x772;

    private static final int LOSING_A_LIFE = 0x06;
    private static final int PLAYING = 0x08;
    private static final int DYING = 0x0B;
    private static final int SLIDING_DOWN_THE_POLE = 3;
    private static final int LIVES_AT_THE_START = 2;
    private static final int STOMPED = 4;
    private static final int KNOCKED_OUT = 0x20;

    private final Bus bus;

    MarioMemory(Bus bus) {
        this.bus = bus;
    }

    Screen screen() {
        if (peek(LIVES) != LIVES_AT_THE_START && peek(MODE) == 0) {
            return Screen.SELECTION;
        }
        return peek(MODE) == 0 ? Screen.TITLE : Screen.LEVEL;
    }

    /** @return Whether Mario obeys the controller. */
    boolean isPlaying() {
        return peek(MODE) == 1 && peek(TASK) == 3 && peek(PLAYER_STATE) == PLAYING;
    }

    boolean isDead() {
        int state = peek(PLAYER_STATE);
        return peek(MODE) == 1 && peek(TASK) == 3 && (state == LOSING_A_LIFE || state == DYING || peek(PAGE_Y) > 1);
    }

    boolean isOnThePole() {
        return peek(MODE) == 1 && peek(FLOAT_STATE) == SLIDING_DOWN_THE_POLE;
    }

    /** @return How many levels were finished, 4 in each world. */
    int finishedLevels() {
        return peek(WORLD) * 4 + peek(LEVEL);
    }

    int x() {
        return peek(PAGE_X) * 256 + peek(X);
    }

    /** @return Larger further down, and continuous above and below the screen. */
    int y() {
        return (peek(PAGE_Y) - 1) * 256 + peek(Y);
    }

    int speedX() {
        return (byte) peek(SPEED_X);
    }

    int speedY() {
        return (byte) peek(SPEED_Y);
    }

    boolean isOnTheGround() {
        return peek(FLOAT_STATE) == 0;
    }

    boolean isStandingStill() {
        return isOnTheGround() && speedX() == 0;
    }

    boolean isBig() {
        return peek(SIZE) != 0;
    }

    boolean hasEnemy(int slot) {
        return peek(ENEMY_ACTIVE + slot) != 0;
    }

    /** @return Whether Mario jumped on this enemy, or hit it with something else. */
    boolean isDefeated(int slot) {
        int state = peek(ENEMY_STATE + slot);
        return hasEnemy(slot) && (state == STOMPED || (state & KNOCKED_OUT) != 0);
    }

    int enemyX(int slot) {
        return peek(ENEMY_PAGE_X + slot) * 256 + peek(ENEMY_X + slot);
    }

    int enemyY(int slot) {
        return peek(ENEMY_Y + slot);
    }

    int enemySpeedX(int slot) {
        return (byte) peek(ENEMY_SPEED_X + slot);
    }

    /** @return Whether something solid, or a coin, is at this position of the level. */
    boolean isBlock(int x, int y) {
        int row = Math.floorDiv(y - FIRST_ROW_Y, TILE);
        if (x < 0 || row < 0 || row >= ROWS) {
            return false;
        }
        int column = x / TILE;
        int screen = column / COLUMNS_PER_SCREEN % SCREENS_IN_MEMORY;
        return peek(BLOCKS + (screen * ROWS + row) * COLUMNS_PER_SCREEN + column % COLUMNS_PER_SCREEN) != 0;
    }

    private int peek(int address) {
        return bus.peek(address);
    }

    enum Screen {
        /** The first screen of the cartridge, where the player chooses the game. */
        SELECTION,
        TITLE,
        LEVEL
    }
}

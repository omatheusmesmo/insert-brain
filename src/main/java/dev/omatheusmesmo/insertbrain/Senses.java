package dev.omatheusmesmo.insertbrain;

import java.util.Arrays;

/** Turns the memory of the game into the numbers that the network sees. */
final class Senses {

    static final int COLUMNS_BEHIND = 2;
    static final int COLUMNS = 11;
    static final int ROWS_ABOVE = 5;
    static final int ROWS = 9;

    private static final int NEAREST = 2;
    private static final int NUMBERS_PER_ENEMY = 4;
    private static final int NUMBERS_OF_MARIO = 6;
    private static final int SCREENS = MarioMemory.Screen.values().length;

    static final int SIZE = COLUMNS * ROWS
            + NEAREST * NUMBERS_PER_ENEMY
            + NUMBERS_OF_MARIO
            + SCREENS
            + Move.ALL.length;

    private static final int CENTER = MarioMemory.TILE / 2;
    private static final float HIGHEST_SPEED_X = 40;
    private static final float HIGHEST_SPEED_Y = 5;
    private static final float ENEMY_RANGE = 160;

    private final float[] values = new float[SIZE];

    /** @return The same array each time, with new numbers of about -1 to 1. */
    float[] read(MarioMemory memory, Move previous) {
        Arrays.fill(values, 0);
        int next = COLUMNS * ROWS;
        if (memory.isPlaying()) {
            readBlocks(memory);
            readEnemies(memory, next);
            readMario(memory, next + NEAREST * NUMBERS_PER_ENEMY);
        }
        next += NEAREST * NUMBERS_PER_ENEMY + NUMBERS_OF_MARIO;
        values[next + memory.screen().ordinal()] = 1;
        values[next + SCREENS + previous.ordinal()] = 1;
        return values;
    }

    private void readBlocks(MarioMemory memory) {
        int left = memory.x() + CENTER - COLUMNS_BEHIND * MarioMemory.TILE;
        int top = memory.y() + MarioMemory.TILE + CENTER - ROWS_ABOVE * MarioMemory.TILE;
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                if (memory.isBlock(left + column * MarioMemory.TILE, top + row * MarioMemory.TILE)) {
                    values[row * COLUMNS + column] = 1;
                }
            }
        }
    }

    /** The ones that are the closest, from the closest one on. */
    private void readEnemies(MarioMemory memory, int start) {
        int seen = 0;
        for (int place = 0; place < NEAREST; place++) {
            int nearest = -1;
            int distance = (int) ENEMY_RANGE;
            for (int slot = 0; slot < MarioMemory.ENEMIES; slot++) {
                if ((seen & 1 << slot) == 0 && memory.hasEnemy(slot)) {
                    int away = Math.abs(memory.enemyX(slot) - memory.x());
                    if (away < distance) {
                        nearest = slot;
                        distance = away;
                    }
                }
            }
            if (nearest < 0) {
                return;
            }
            seen |= 1 << nearest;
            int next = start + place * NUMBERS_PER_ENEMY;
            values[next] = 1;
            values[next + 1] = (memory.enemyX(nearest) - memory.x()) / ENEMY_RANGE;
            values[next + 2] = (memory.enemyY(nearest) - memory.y()) / ENEMY_RANGE;
            values[next + 3] = memory.enemySpeedX(nearest) / HIGHEST_SPEED_X;
        }
    }

    private void readMario(MarioMemory memory, int start) {
        values[start] = memory.speedX() / HIGHEST_SPEED_X;
        values[start + 1] = memory.speedY() / HIGHEST_SPEED_Y;
        values[start + 2] = memory.isOnTheGround() ? 1 : 0;
        values[start + 3] = memory.isBig() ? 1 : 0;
        values[start + 4] = memory.x() % MarioMemory.TILE / (float) MarioMemory.TILE;
        values[start + 5] = memory.y() / 240f;
    }
}

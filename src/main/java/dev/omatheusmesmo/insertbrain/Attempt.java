package dev.omatheusmesmo.insertbrain;

/**
 * How one try ended.
 *
 * @param distance the furthest position in the level, in pixels
 * @param frames   how long it took
 * @param defeated how many enemies Mario defeated, each one once
 */
record Attempt(End end, int distance, int frames, int defeated) {

    private static final double POINTS_FOR_THE_POLE = 1_000;
    private static final double POINTS_FOR_THE_GOAL = 10_000;
    /** What the game itself gives for the first one. It is far less than the goal, so hunting never beats finishing. */
    private static final double POINTS_FOR_AN_ENEMY = 100;
    private static final double POINTS_FOR_EACH_SCREEN = 200;
    private static final double POINTS_PER_FRAME = 0.1;

    /** Rewards getting further, finishing, and doing both quickly. */
    double levelScore() {
        return distance + (end == End.FINISHED ? POINTS_FOR_THE_POLE : 0) - frames * POINTS_PER_FRAME;
    }

    /**
     * Rewards getting further, and finishing far more than that. Time only counts in finished tries, so to die quickly is
     * not better than to keep trying.
     */
    double goalScore() {
        return distance + (end == End.FINISHED ? POINTS_FOR_THE_GOAL - frames * POINTS_PER_FRAME : 0);
    }

    double enemyScore() {
        return defeated * POINTS_FOR_AN_ENEMY;
    }

    /** Rewards each of the two screens before the level that was left. */
    double menuScore() {
        return switch (end) {
            case FINISHED -> 2 * POINTS_FOR_EACH_SCREEN;
            case STUCK_AT_THE_TITLE -> POINTS_FOR_EACH_SCREEN;
            default -> 0;
        } - frames * POINTS_PER_FRAME;
    }

    enum End { FINISHED, DIED, STUCK, STUCK_AT_THE_SELECTION, STUCK_AT_THE_TITLE }
}

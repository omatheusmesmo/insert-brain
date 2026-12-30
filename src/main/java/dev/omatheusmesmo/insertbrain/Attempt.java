package dev.omatheusmesmo.insertbrain;

/**
 * How one try ended.
 *
 * @param distance the furthest position in the level, in pixels
 * @param frames   how long it took
 */
record Attempt(End end, int distance, int frames) {

    private static final double POINTS_FOR_THE_POLE = 1_000;
    private static final double POINTS_FOR_EACH_SCREEN = 200;
    private static final double POINTS_PER_FRAME = 0.1;

    /** Rewards getting further, finishing, and doing both quickly. */
    double levelScore() {
        return distance + (end == End.FINISHED ? POINTS_FOR_THE_POLE : 0) - frames * POINTS_PER_FRAME;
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

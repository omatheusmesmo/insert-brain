package dev.omatheusmesmo.insertbrain;

import java.util.List;

/**
 * A try in the level.
 *
 * @param from      where it began, in pixels
 * @param snapshots moments on the way from which another try can begin
 */
record LevelRun(int from, Attempt attempt, List<Snapshot> snapshots) {

    /** The console at a moment in which Mario stood on the ground at this position. */
    record Snapshot(int x, byte[] state) { }
}

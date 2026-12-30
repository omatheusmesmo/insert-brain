package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.insertbrain.Attempt.End;
import dev.omatheusmesmo.insertbrain.LevelRun.Snapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.random.RandomGenerator;

/**
 * The places of the level that the networks have reached. New tries can begin there, so nobody has to replay the easy
 * part to practise the hard one. They come from the networks themselves: nobody shows them the way.
 */
final class Places {

    /** The distance between two places, in pixels. */
    static final int WIDTH = 256;

    private static final int KEPT = 8;
    private static final double MEMORY = 0.7;
    private static final double SMALLEST_WEIGHT = 0.05;

    private final Map<Integer, Place> places = new TreeMap<>();

    /** Learns from tries where a place is passed and where not, and keeps some of the moments they went through. */
    void learn(List<LevelRun> runs, RandomGenerator random) {
        Map<Integer, int[]> counts = new TreeMap<>();
        for (LevelRun run : runs) {
            int distance = run.attempt().distance();
            boolean finished = run.attempt().end() == End.FINISHED;
            for (int place = run.from() / WIDTH; place <= distance / WIDTH; place++) {
                int[] count = counts.computeIfAbsent(place, key -> new int[2]);
                count[0]++;
                count[1] += finished || distance / WIDTH > place ? 1 : 0;
            }
            for (Snapshot snapshot : run.snapshots()) {
                place(snapshot.x() / WIDTH).keep(snapshot, random);
            }
        }
        counts.forEach((place, count) -> place(place).remember(count[1] / (double) count[0]));
    }

    /** @return A moment to begin from, more likely one after which many fail, or null if there is none yet. */
    Snapshot choose(RandomGenerator random) {
        List<Place> known = places.values().stream().filter(place -> !place.snapshots.isEmpty()).toList();
        double left = random.nextDouble() * known.stream().mapToDouble(Place::weight).sum();
        for (Place place : known) {
            left -= place.weight();
            if (left < 0) {
                return place.snapshots.get(random.nextInt(place.snapshots.size()));
            }
        }
        return null;
    }

    private Place place(int number) {
        return places.computeIfAbsent(number, key -> new Place());
    }

    private static final class Place {

        private final List<Snapshot> snapshots = new ArrayList<>();
        private double passed = -1;

        void keep(Snapshot snapshot, RandomGenerator random) {
            if (snapshots.size() < KEPT) {
                snapshots.add(snapshot);
            } else {
                snapshots.set(random.nextInt(KEPT), snapshot);
            }
        }

        void remember(double share) {
            passed = passed < 0 ? share : MEMORY * passed + (1 - MEMORY) * share;
        }

        double weight() {
            return 1 - Math.max(passed, 0) + SMALLEST_WEIGHT;
        }
    }
}

package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.insertbrain.Attempt.End;
import dev.omatheusmesmo.insertbrain.LevelRun.Snapshot;
import dev.omatheusmesmo.insertbrain.Recipe.Idea;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.BiFunction;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

/**
 * Teaches networks to play from the selection of the game to the end of level 1-1.
 *
 * <p>All networks of a generation meet the same random waits and kept moves, so their scores compare what they can do.
 * The best one also plays complete runs with other random numbers, which no training used.
 */
public final class Training {

    private static final int LEVELS_PER_NETWORK = 2;
    private static final int LEVELS_PER_FINALIST = 6;
    private static final int GENERATIONS_BETWEEN_EXAMS = 5;
    private static final int RUNS_PER_EXAM = 20;
    private static final long EXAM_SEED = 0x5E1F_0A7L;
    /** About a third of the level: one lucky run is worth 50 pixels of the mean, and not more than all the others. */
    private static final double POINTS_FOR_A_FINISHED_EXAM = 1_000;
    private static final int RUNS_FOR_THE_VERDICT = 100;
    private static final long VERDICT_SEED = 0xF1A6_901EL;

    /**
     * The menus come first, because no distance in the level is worth anything to a network that cannot get there. As one
     * sum, the level pays so much more that a population can forget the menus.
     */
    private final Comparator<Result> bestFirst =
            Comparator.<Result>comparingInt(result -> result.menu().screensLeft())
                    .thenComparingDouble(this::score).reversed();
    private final Evolution evolution;
    private final Recipe recipe;
    private final Places places = new Places();
    private final Path folder;
    private final long seed;
    private final List<Game> games;
    private final BlockingQueue<Game> idle;
    private final ExecutorService threads;

    private double bestExam = -1;
    private float[] champion;

    private Training(Path rom, Path folder, long seed, int threadCount, Evolution evolution, Recipe recipe)
            throws IOException {
        this.evolution = evolution;
        this.recipe = recipe;
        this.folder = Files.createDirectories(folder);
        this.seed = seed;
        this.games = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            games.add(new Game(rom));
        }
        this.idle = new LinkedBlockingQueue<>(games);
        this.threads = Executors.newFixedThreadPool(threadCount);
    }

    /**
     * @param args the ROM, the folder for the results, how many million frames to play, the seed, the threads, the
     *             population and the {@link Recipe}
     */
    public static void main(String[] args) throws Exception {
        Path folder = Path.of(args[1]);
        long frames = Math.round(Double.parseDouble(args[2]) * 1e6);
        long seed = Long.parseLong(args[3]);
        int threads = Integer.parseInt(args[4]);
        int population = Integer.parseInt(args[5]);
        Evolution evolution = new Evolution(population, population / 8, Math.max(2, population / 32));
        Training training = new Training(Path.of(args[0]), folder, seed, threads, evolution,
                Recipe.parse(args[6]));
        try {
            training.run(frames);
        } finally {
            training.threads.shutdownNow();
        }
    }

    /** Ends after a number of frames and not after some time, so the result does not depend on how busy the computer is. */
    private void run(long budget) throws IOException, InterruptedException {
        write("config.txt", "seed=" + seed + "\nthreads=" + games.size() + "\nweights=" + Network.WEIGHTS
                + "\ninputs=" + Senses.SIZE + "\nhidden=" + Network.HIDDEN + "\n" + evolution + "\nlevelsPerNetwork="
                + LEVELS_PER_NETWORK + "\nfinalists=" + finalists() + "\nlevelsPerFinalist=" + LEVELS_PER_FINALIST
                + "\nframes=" + budget + "\n" + recipe + "\njava=" + Runtime.version() + "\n");
        write("generations.csv",
                "generation,seconds,frames,best,median,best_distance,median_distance,finished,through_menu\n");
        write("exams.csv", "generation,seconds,frames,finished,runs,mean_distance,mean_frames\n");
        RandomGenerator random = random(seed);
        List<float[]> networks = evolution.first(random);
        long start = System.nanoTime();
        for (int generation = 0; generation == 0 || frames() < budget; generation++) {
            long tries = random.nextLong();
            List<Snapshot> starts = starts(LEVELS_PER_NETWORK, random);
            List<Result> results = inParallel(networks, (game, weights) -> play(game, weights, starts, tries));
            results.sort(bestFirst);
            if (recipe.uses(Idea.FINAL)) {
                playFinal(results, starts(LEVELS_PER_FINALIST, random), random.nextLong());
            }
            if (recipe.uses(Idea.PLACES)) {
                List<Result> best = results.subList(0, finalists());
                places.learn(best.stream().flatMap(result -> result.levels().stream()).toList(), random);
            }
            report(generation, seconds(start), results);
            if (generation % GENERATIONS_BETWEEN_EXAMS == 0) {
                examine(generation, results.getFirst().weights(), start);
            }
            networks = evolution.next(results.stream().map(Result::weights).toList(), random);
        }
        judge();
    }

    /** All networks begin at the same places. Null stands for the start of the level, where at least half of the tries begin. */
    private List<Snapshot> starts(int count, RandomGenerator random) {
        List<Snapshot> starts = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            starts.add(recipe.uses(Idea.PLACES) && i % 2 == 1 ? places.choose(random) : null);
        }
        return starts;
    }

    /**
     * Lets the best networks play again before they become parents. Few tries make a lucky network look good, and the
     * highest of many scores is lucky more often than not.
     */
    private void playFinal(List<Result> ranked, List<Snapshot> starts, long tries) throws InterruptedException {
        List<Result> best = ranked.subList(0, finalists());
        List<Result> confirmed = inParallel(List.copyOf(best), (game, result) ->
                result.and(playLevels(game, new Network(result.weights()), starts, random(tries))));
        confirmed.sort(bestFirst);
        for (int i = 0; i < confirmed.size(); i++) {
            best.set(i, confirmed.get(i));
        }
    }

    private int finalists() {
        return Math.min(2 * evolution.parents(), evolution.population());
    }

    private static Result play(Game game, float[] weights, List<Snapshot> starts, long tries) {
        Network network = new Network(weights);
        RandomGenerator random = random(tries);
        Attempt menu = game.playMenu(network, random);
        return new Result(weights, menu, playLevels(game, network, starts, random));
    }

    private static List<LevelRun> playLevels(Game game, Network network, List<Snapshot> starts, RandomGenerator random) {
        List<LevelRun> levels = new ArrayList<>(starts.size());
        for (Snapshot start : starts) {
            levels.add(game.playLevelFrom(start, network, random));
        }
        return levels;
    }

    private double score(Result result) {
        return result.menu().menuScore() + result.levels().stream()
                .mapToDouble(run -> score(run.attempt()) - run.from()).average().orElse(0);
    }

    private double score(Attempt attempt) {
        return (recipe.uses(Idea.GOAL) ? attempt.goalScore() : attempt.levelScore())
                + (recipe.uses(Idea.STOMP) ? attempt.enemyScore() : 0);
    }

    private void examine(int generation, float[] weights, long start) throws IOException, InterruptedException {
        List<Attempt> runs = playComplete(weights, EXAM_SEED, RUNS_PER_EXAM);
        long finished = finished(runs);
        double distance = runs.stream().mapToInt(Attempt::distance).average().orElse(0);
        double duration = runs.stream().mapToInt(Attempt::frames).average().orElse(0);
        String line = String.format(Locale.ROOT, "%d,%d,%d,%d,%d,%.0f,%.0f%n",
                generation, seconds(start), frames(), finished, RUNS_PER_EXAM, distance, duration);
        append("exams.csv", line);
        System.out.print("exam " + line);
        save(folder.resolve("latest.bin"), weights);
        double exam = distance + POINTS_FOR_A_FINISHED_EXAM * finished / RUNS_PER_EXAM;
        if (exam > bestExam) {
            bestExam = exam;
            champion = weights;
            save(folder.resolve("champion.bin"), weights);
            save(folder.resolve(String.format("generation-%04d.bin", generation)), weights);
        }
    }

    /**
     * The exam chose the champion, so it is a little kind to it. The verdict is played once, at the end, with random
     * numbers that nothing else uses.
     */
    private void judge() throws IOException, InterruptedException {
        List<Attempt> runs = playComplete(champion, VERDICT_SEED, RUNS_FOR_THE_VERDICT);
        StringBuilder table = new StringBuilder("end,distance,frames,defeated\n");
        runs.forEach(run -> table.append(run.end()).append(',').append(run.distance()).append(',').append(run.frames())
                .append(',').append(run.defeated()).append('\n'));
        write("verdict.csv", table.toString());
        System.out.printf(Locale.ROOT, "verdict: %d of %d finished, mean distance %.0f%n", finished(runs), runs.size(),
                runs.stream().mapToInt(Attempt::distance).average().orElse(0));
    }

    private List<Attempt> playComplete(float[] weights, long seed, int count) throws InterruptedException {
        List<Long> seeds = random(seed).longs(count).boxed().toList();
        return inParallel(seeds, (game, runSeed) -> game.playFromPowerOn(new Network(weights), random(runSeed)));
    }

    private static long finished(List<Attempt> runs) {
        return runs.stream().filter(run -> run.end() == End.FINISHED).count();
    }

    private long frames() {
        return games.stream().mapToLong(Game::frames).sum();
    }

    private void report(int generation, long seconds, List<Result> results) throws IOException {
        Result best = results.getFirst();
        Result median = results.get(results.size() / 2);
        String line = String.format(Locale.ROOT, "%d,%d,%d,%.0f,%.0f,%d,%d,%d,%d%n",
                generation, seconds, frames(), score(best), score(median),
                results.stream().mapToInt(Result::distance).max().orElse(0), median.distance(),
                results.stream().mapToLong(Result::finished).sum(),
                results.stream().filter(Result::throughMenu).count());
        append("generations.csv", line);
        System.out.print(line);
    }

    /** Each try has a console for itself. The results are in the order of the inputs, so a seed always gives the same. */
    private <I, O> List<O> inParallel(List<I> inputs, BiFunction<Game, I, O> action) throws InterruptedException {
        List<O> results = new ArrayList<>(inputs.size());
        List<Future<O>> futures = new ArrayList<>(inputs.size());
        for (I input : inputs) {
            futures.add(threads.submit(() -> {
                Game game = idle.take();
                try {
                    return action.apply(game, input);
                } finally {
                    idle.add(game);
                }
            }));
        }
        for (Future<O> future : futures) {
            try {
                results.add(future.get());
            } catch (ExecutionException e) {
                throw new IllegalStateException("A game stopped", e.getCause());
            }
        }
        return results;
    }

    static float[] load(Path file) throws IOException {
        ByteBuffer bytes = ByteBuffer.wrap(Files.readAllBytes(file));
        float[] weights = new float[bytes.remaining() / Float.BYTES];
        bytes.asFloatBuffer().get(weights);
        return weights;
    }

    private static void save(Path file, float[] weights) throws IOException {
        ByteBuffer bytes = ByteBuffer.allocate(weights.length * Float.BYTES);
        bytes.asFloatBuffer().put(weights);
        Files.write(file, bytes.array());
    }

    static RandomGenerator random(long seed) {
        return RandomGeneratorFactory.of("L64X128MixRandom").create(seed);
    }

    private static long seconds(long start) {
        return Duration.ofNanos(System.nanoTime() - start).toSeconds();
    }

    private void write(String name, String text) throws IOException {
        Files.writeString(folder.resolve(name), text);
    }

    private void append(String name, String text) throws IOException {
        Files.writeString(folder.resolve(name), text, StandardOpenOption.APPEND);
    }

    /** What a network did in its tries of a generation. */
    private record Result(float[] weights, Attempt menu, List<LevelRun> levels) {

        Result and(List<LevelRun> more) {
            List<LevelRun> all = new ArrayList<>(levels);
            all.addAll(more);
            return new Result(weights, menu, all);
        }

        /** @return The mean of the tries that began at the start of the level. */
        int distance() {
            return (int) levels.stream().filter(run -> run.from() == 0)
                    .mapToInt(run -> run.attempt().distance()).average().orElse(0);
        }

        long finished() {
            return levels.stream().filter(run -> run.attempt().end() == End.FINISHED).count();
        }

        boolean throughMenu() {
            return menu.end() == End.FINISHED;
        }
    }
}

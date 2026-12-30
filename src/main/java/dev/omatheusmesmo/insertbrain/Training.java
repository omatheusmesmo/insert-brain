package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.insertbrain.Attempt.End;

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
    private static final int GENERATIONS_BETWEEN_EXAMS = 5;
    private static final int RUNS_PER_EXAM = 20;
    private static final long EXAM_SEED = 0x5E1F_0A7L;

    private final Evolution evolution;
    private final Path folder;
    private final long seed;
    private final List<Game> games;
    private final BlockingQueue<Game> idle;
    private final ExecutorService threads;

    private double bestExam = -1;

    private Training(Path rom, Path folder, long seed, int threadCount, Evolution evolution) throws IOException {
        this.evolution = evolution;
        this.folder = Files.createDirectories(folder);
        this.seed = seed;
        this.games = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            games.add(new Game(rom));
        }
        this.idle = new LinkedBlockingQueue<>(games);
        this.threads = Executors.newFixedThreadPool(threadCount);
    }

    /** @param args the ROM, the folder for the results, the minutes, the seed, the threads and the population */
    public static void main(String[] args) throws Exception {
        Path folder = Path.of(args[1]);
        Duration time = Duration.ofMinutes(Long.parseLong(args[2]));
        long seed = Long.parseLong(args[3]);
        int threads = Integer.parseInt(args[4]);
        int population = Integer.parseInt(args[5]);
        Evolution evolution = new Evolution(population, population / 8, Math.max(2, population / 32));
        Training training = new Training(Path.of(args[0]), folder, seed, threads, evolution);
        try {
            training.run(time);
        } finally {
            training.threads.shutdownNow();
        }
    }

    private void run(Duration time) throws IOException, InterruptedException {
        write("config.txt", "seed=" + seed + "\nthreads=" + games.size() + "\nweights=" + Network.WEIGHTS
                + "\ninputs=" + Senses.SIZE + "\nhidden=" + Network.HIDDEN + "\n" + evolution + "\nlevelsPerNetwork="
                + LEVELS_PER_NETWORK + "\njava=" + Runtime.version() + "\n");
        write("generations.csv",
                "generation,seconds,frames,best,median,best_distance,median_distance,finished,through_menu\n");
        write("exams.csv", "generation,seconds,finished,runs,mean_distance,mean_frames\n");
        RandomGenerator random = random(seed);
        List<float[]> networks = evolution.first(random);
        long start = System.nanoTime();
        for (int generation = 0; System.nanoTime() - start < time.toNanos(); generation++) {
            long tries = random.nextLong();
            List<Result> results = inParallel(networks, (game, weights) -> play(game, weights, tries));
            results.sort(Comparator.comparingDouble(Result::score).reversed());
            report(generation, seconds(start), results);
            if (generation % GENERATIONS_BETWEEN_EXAMS == 0) {
                examine(generation, results.getFirst().weights(), start);
            }
            networks = evolution.next(results.stream().map(Result::weights).toList(), random);
        }
    }

    private static Result play(Game game, float[] weights, long tries) {
        Network network = new Network(weights);
        RandomGenerator random = random(tries);
        Attempt menu = game.playMenu(network, random);
        double score = menu.menuScore();
        int distance = 0;
        int finished = 0;
        for (int level = 0; level < LEVELS_PER_NETWORK; level++) {
            Attempt attempt = game.playLevel(network, random);
            score += attempt.levelScore() / LEVELS_PER_NETWORK;
            distance += attempt.distance() / LEVELS_PER_NETWORK;
            finished += attempt.end() == End.FINISHED ? 1 : 0;
        }
        return new Result(weights, score, distance, finished, menu.end() == End.FINISHED);
    }

    private void examine(int generation, float[] weights, long start) throws IOException, InterruptedException {
        List<Long> seeds = random(EXAM_SEED).longs(RUNS_PER_EXAM).boxed().toList();
        List<Attempt> runs = inParallel(seeds,
                (game, seed) -> game.playFromPowerOn(new Network(weights), random(seed)));
        long finished = runs.stream().filter(run -> run.end() == End.FINISHED).count();
        double distance = runs.stream().mapToInt(Attempt::distance).average().orElse(0);
        double frames = runs.stream().mapToInt(Attempt::frames).average().orElse(0);
        String line = String.format(Locale.ROOT, "%d,%d,%d,%d,%.0f,%.0f%n",
                generation, seconds(start), finished, RUNS_PER_EXAM, distance, frames);
        append("exams.csv", line);
        System.out.print("exam " + line);
        double exam = finished * 10_000 + distance;
        if (exam > bestExam) {
            bestExam = exam;
            save(folder.resolve("champion.bin"), weights);
            save(folder.resolve(String.format("generation-%04d.bin", generation)), weights);
        }
    }

    private void report(int generation, long seconds, List<Result> results) throws IOException {
        Result best = results.getFirst();
        Result median = results.get(results.size() / 2);
        long frames = games.stream().mapToLong(Game::frames).sum();
        String line = String.format(Locale.ROOT, "%d,%d,%d,%.0f,%.0f,%d,%d,%d,%d%n",
                generation, seconds, frames, best.score(), median.score(),
                results.stream().mapToInt(Result::distance).max().orElse(0), median.distance(),
                results.stream().mapToInt(Result::finished).sum(),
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

    private record Result(float[] weights, double score, int distance, int finished, boolean throughMenu) { }
}

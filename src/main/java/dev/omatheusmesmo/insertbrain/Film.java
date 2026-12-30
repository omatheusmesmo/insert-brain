package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.selfmat.nes.emulator.core.Nes;
import dev.omatheusmesmo.selfmat.nes.emulator.core.apu.Apu;
import dev.omatheusmesmo.selfmat.nes.emulator.core.ppu.Ppu;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

/** Records a complete run, from the power button on, as a video. It needs FFmpeg. */
public final class Film implements AutoCloseable {

    private static final int SCALE = 4;

    private final Path pictures;
    private final Path sound;
    private final OutputStream pictureStream;
    private final OutputStream soundStream;
    private final byte[] picture = new byte[Ppu.SCREEN_WIDTH * Ppu.SCREEN_HEIGHT * 3];
    private final short[] samples = new short[Apu.SAMPLE_RATE / 10];
    private double framesPerSecond;

    private Film(Path folder) throws IOException {
        pictures = folder.resolve("pictures.rgb");
        sound = folder.resolve("sound.pcm");
        pictureStream = new BufferedOutputStream(Files.newOutputStream(pictures));
        soundStream = new BufferedOutputStream(Files.newOutputStream(sound));
    }

    /** @param args the ROM, the weights, the seed of the run and the video to write */
    public static void main(String[] args) throws Exception {
        Path folder = Files.createTempDirectory(Path.of(args[3]).toAbsolutePath().getParent(), "film");
        try (Film film = new Film(folder)) {
            Game game = new Game(Path.of(args[0]));
            game.onFrame(film::add);
            Network network = new Network(Training.load(Path.of(args[1])));
            System.out.println(game.playFromPowerOn(network, Training.random(Long.parseLong(args[2]))));
            film.save(Path.of(args[3]));
        } finally {
            Files.deleteIfExists(folder.resolve("pictures.rgb"));
            Files.deleteIfExists(folder.resolve("sound.pcm"));
            Files.delete(folder);
        }
    }

    private void add(Nes nes) {
        framesPerSecond = nes.region().framesPerSecond();
        int[] pixels = nes.ppu().frameBuffer();
        for (int i = 0; i < pixels.length; i++) {
            picture[i * 3] = (byte) (pixels[i] >> 16);
            picture[i * 3 + 1] = (byte) (pixels[i] >> 8);
            picture[i * 3 + 2] = (byte) pixels[i];
        }
        int count = nes.apu().drainSamples(samples);
        ByteBuffer bytes = ByteBuffer.allocate(count * Short.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        bytes.asShortBuffer().put(samples, 0, count);
        try {
            pictureStream.write(picture);
            soundStream.write(bytes.array());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void save(Path video) throws IOException, InterruptedException {
        close();
        int exit = new ProcessBuilder("ffmpeg", "-y", "-v", "error",
                "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", Ppu.SCREEN_WIDTH + "x" + Ppu.SCREEN_HEIGHT,
                "-r", String.valueOf(framesPerSecond), "-i", pictures.toString(),
                "-f", "s16le", "-ar", String.valueOf(Apu.SAMPLE_RATE), "-ac", "1", "-i", sound.toString(),
                "-vf", "scale=iw*" + SCALE + ":ih*" + SCALE + ":flags=neighbor",
                "-c:v", "libx264", "-preset", "fast", "-crf", "16", "-pix_fmt", "yuv420p", "-threads", "2",
                "-c:a", "aac", "-b:a", "160k", "-shortest", "-movflags", "+faststart", video.toString())
                .inheritIO().start().waitFor();
        if (exit != 0) {
            throw new IOException("FFmpeg stopped with " + exit);
        }
    }

    @Override
    public void close() throws IOException {
        pictureStream.close();
        soundStream.close();
    }
}

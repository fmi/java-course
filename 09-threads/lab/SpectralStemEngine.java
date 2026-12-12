package bg.sofia.uni.fmi.mjt.stems.demo;

import be.tarsos.dsp.AudioDispatcher;
import be.tarsos.dsp.AudioEvent;
import be.tarsos.dsp.AudioProcessor;
import be.tarsos.dsp.io.jvm.AudioDispatcherFactory;
import be.tarsos.dsp.io.jvm.WaveformWriter;
import bg.sofia.uni.fmi.mjt.stems.engine.RawTrack;
import bg.sofia.uni.fmi.mjt.stems.engine.StemEngine;
import org.jtransforms.fft.DoubleFFT_1D;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The real stem-separation engine. You are given this ready-made; you do not implement or change
 * it. It loads a WAV file into mono samples with TarsosDSP, then, for each frequency band, runs a
 * Fourier transform with JTransforms, keeps only the frequencies of that band, transforms back,
 * and writes the result as a new WAV file. The three bands are bass, mid and treble.
 * <p>
 * This class is NOT part of what the autograder tests; it lives in the {@code demo} folder and is
 * used only by {@link DemoAudioStemSplitter} so you can actually listen to the stems your separator produces.
 */
public final class SpectralStemEngine implements StemEngine {

    private record Band(String name, double lowHz, double highHz) {
    }

    private static final List<Band> BANDS = List.of(
            new Band("bass", 0.0, 250.0),
            new Band("mid", 250.0, 4_000.0),
            new Band("treble", 4_000.0, Double.POSITIVE_INFINITY));

    private static final int BUFFER_SIZE = 4096;

    @Override
    public RawTrack load(Path track) {
        try {
            AudioDispatcher dispatcher = AudioDispatcherFactory.fromFile(track.toFile(), BUFFER_SIZE, 0);
            int sampleRate = Math.round(dispatcher.getFormat().getSampleRate());
            List<float[]> chunks = new ArrayList<>();

            dispatcher.addAudioProcessor(new AudioProcessor() {
                @Override
                public boolean process(AudioEvent audioEvent) {
                    chunks.add(audioEvent.getFloatBuffer().clone());
                    return true;
                }

                @Override
                public void processingFinished() {
                    // nothing to finalize
                }
            });
            dispatcher.run();

            return new RawTrack(nameWithoutExtension(track), track, sampleRate, flatten(chunks));
        } catch (IOException | javax.sound.sampled.UnsupportedAudioFileException e) {
            throw new RuntimeException("could not load " + track, e);
        }
    }

    @Override
    public List<Path> separate(RawTrack track, Path outputDir) {
        List<Path> stems = new ArrayList<>();
        for (Band band : BANDS) {
            float[] filtered = bandPass(track.samples(), track.sampleRate(), band);
            Path out = outputDir.resolve(track.name() + "-" + band.name() + ".wav");
            writeWav(filtered, track.sampleRate(), out);
            stems.add(out);
        }
        return stems;
    }

    private static float[] bandPass(float[] samples, int sampleRate, Band band) {
        int n = samples.length;
        int fftN = (n % 2 == 0) ? n : n + 1;
        double[] a = new double[fftN];
        for (int i = 0; i < n; i++) {
            a[i] = samples[i];
        }

        DoubleFFT_1D fft = new DoubleFFT_1D(fftN);
        fft.realForward(a);

        double binHz = (double) sampleRate / fftN;
        if (isOutOfBand(0.0, band)) {
            a[0] = 0.0;
        }
        if (isOutOfBand(sampleRate / 2.0, band)) {
            a[1] = 0.0;
        }
        for (int k = 1; k < fftN / 2; k++) {
            if (isOutOfBand(k * binHz, band)) {
                a[2 * k] = 0.0;
                a[2 * k + 1] = 0.0;
            }
        }

        fft.realInverse(a, true);

        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            out[i] = (float) Math.clamp(a[i], -1.0, 1.0);
        }
        return out;
    }

    private static boolean isOutOfBand(double frequencyHz, Band band) {
        return !(frequencyHz >= band.lowHz()) || !(frequencyHz < band.highHz());
    }

    private void writeWav(float[] samples, int sampleRate, Path out) {
        try {
            AudioDispatcher dispatcher =
                    AudioDispatcherFactory.fromFloatArray(samples, sampleRate, BUFFER_SIZE, 0);
            dispatcher.addAudioProcessor(new WaveformWriter(dispatcher.getFormat(), out.toString()));
            dispatcher.run();
        } catch (javax.sound.sampled.UnsupportedAudioFileException e) {
            throw new RuntimeException("could not write " + out, e);
        }
    }

    private static float[] flatten(List<float[]> chunks) {
        int total = 0;
        for (float[] chunk : chunks) {
            total += chunk.length;
        }
        float[] all = new float[total];
        int offset = 0;
        for (float[] chunk : chunks) {
            System.arraycopy(chunk, 0, all, offset, chunk.length);
            offset += chunk.length;
        }
        return all;
    }

    private static String nameWithoutExtension(Path track) {
        String fileName = track.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? fileName : fileName.substring(0, dot);
    }
}

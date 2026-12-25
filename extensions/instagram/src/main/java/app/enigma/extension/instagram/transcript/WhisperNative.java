package app.enigma.extension.instagram.transcript;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class WhisperNative {
    public interface Listener {
        void onProgress(int percent);

        boolean isCancelled();
    }

    private static boolean loaded;

    private WhisperNative() {
    }

    private static native byte[] transcribe(String modelPath, float[] samples, int threads, Listener listener);

    static String run(File model, float[] samples, Listener listener) throws IOException {
        load();
        int threads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() / 2));
        byte[] text = transcribe(model.getAbsolutePath(), samples, threads, listener);
        if (text == null) {
            if (listener.isCancelled()) return null;
            throw new IOException("Whisper failed");
        }
        return new String(text, StandardCharsets.UTF_8);
    }

    private static synchronized void load() {
        if (loaded) return;
        System.loadLibrary(supportsArmV82() ? "enigma_whisper_v82" : "enigma_whisper");
        loaded = true;
    }

    private static boolean supportsArmV82() {
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/cpuinfo"))) {
            boolean found = false;
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("Features")) continue;
                String features = line + " ";
                if (!features.contains(" asimddp ") || !features.contains(" asimdhp ")
                        || !features.contains(" fphp ")) return false;
                found = true;
            }
            return found;
        } catch (IOException e) {
            return false;
        }
    }
}

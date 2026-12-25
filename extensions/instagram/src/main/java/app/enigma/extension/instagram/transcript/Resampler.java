package app.enigma.extension.instagram.transcript;

import java.util.Arrays;

public final class Resampler {
    public static final int TARGET_RATE = 16_000;

    private float[] output = new float[TARGET_RATE * 30];
    private int size;
    private int sourceRate;
    private double windowEnd;
    private double weight;
    private double sum;

    public void add(float sample, int rate) {
        if (rate != sourceRate) {
            sourceRate = rate;
            windowEnd = (double) rate / TARGET_RATE;
            weight = 0;
            sum = 0;
        }
        double remaining = 1;
        double window = (double) rate / TARGET_RATE;
        while (remaining > 1e-9) {
            double part = Math.min(remaining, windowEnd - weight);
            sum += sample * part;
            weight += part;
            remaining -= part;
            if (windowEnd - weight <= 1e-9) {
                append((float) (sum / window));
                weight = 0;
                sum = 0;
                windowEnd = window;
            }
        }
    }

    public int size() {
        return size;
    }

    public float[] samples() {
        return Arrays.copyOf(output, size);
    }

    private void append(float value) {
        if (size == output.length) output = Arrays.copyOf(output, output.length * 2);
        output[size++] = value;
    }
}

package app.enigma.extension.instagram.transcript;

import android.media.AudioFormat;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

final class AudioDecoder {
    private static final long TIMEOUT_US = 10_000;
    private static final int MAX_IDLE_POLLS = 1_000;
    private static final int MAX_SECONDS = 60 * 30;

    private AudioDecoder() {
    }

    static float[] decode(File file, WhisperNative.Listener listener) throws IOException {
        MediaExtractor extractor = new MediaExtractor();
        MediaCodec codec = null;
        try {
            extractor.setDataSource(file.getAbsolutePath());
            MediaFormat format = selectAudio(extractor);
            if (format == null) return new float[0];
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
            codec.configure(format, null, null, 0);
            codec.start();
            return drain(extractor, codec, format, listener);
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw new IOException(e);
        } finally {
            if (codec != null) codec.release();
            extractor.release();
        }
    }

    private static MediaFormat selectAudio(MediaExtractor extractor) {
        for (int i = 0; i < extractor.getTrackCount(); i++) {
            MediaFormat format = extractor.getTrackFormat(i);
            String mime = format.getString(MediaFormat.KEY_MIME);
            if (mime != null && mime.startsWith("audio/")) {
                extractor.selectTrack(i);
                return format;
            }
        }
        return null;
    }

    private static float[] drain(MediaExtractor extractor, MediaCodec codec, MediaFormat format,
                                 WhisperNative.Listener listener) throws IOException {
        Resampler resampler = new Resampler();
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        int rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE);
        int channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
        boolean floats = false;
        boolean inputDone = false;
        int idle = 0;
        while (true) {
            if (listener.isCancelled()) throw new Http.CancelledException();
            if (!inputDone) {
                int index = codec.dequeueInputBuffer(TIMEOUT_US);
                if (index >= 0) {
                    ByteBuffer input = codec.getInputBuffer(index);
                    int count = input == null ? -1 : extractor.readSampleData(input, 0);
                    if (count < 0) {
                        codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        inputDone = true;
                    } else {
                        codec.queueInputBuffer(index, 0, count, extractor.getSampleTime(), 0);
                        extractor.advance();
                    }
                }
            }
            int index = codec.dequeueOutputBuffer(info, TIMEOUT_US);
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                MediaFormat output = codec.getOutputFormat();
                rate = output.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                channels = output.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                floats = output.containsKey(MediaFormat.KEY_PCM_ENCODING)
                        && output.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT;
                idle = 0;
            } else if (index >= 0) {
                ByteBuffer output = codec.getOutputBuffer(index);
                if (output != null && info.size > 0) {
                    output.position(info.offset);
                    output.limit(info.offset + info.size);
                    append(output.order(ByteOrder.nativeOrder()), rate, channels, floats, resampler);
                }
                codec.releaseOutputBuffer(index, false);
                if (resampler.size() > Resampler.TARGET_RATE * MAX_SECONDS) throw new IOException("Video too long");
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return resampler.samples();
                idle = 0;
            } else if (++idle > MAX_IDLE_POLLS) {
                throw new IOException("Audio decoder stalled");
            }
        }
    }

    private static void append(ByteBuffer output, int rate, int channels, boolean floats, Resampler resampler) {
        if (floats) {
            FloatBuffer samples = output.asFloatBuffer();
            while (samples.remaining() >= channels) {
                float mixed = 0;
                for (int i = 0; i < channels; i++) mixed += samples.get();
                resampler.add(mixed / channels, rate);
            }
        } else {
            ShortBuffer samples = output.asShortBuffer();
            while (samples.remaining() >= channels) {
                int mixed = 0;
                for (int i = 0; i < channels; i++) mixed += samples.get();
                resampler.add(mixed / (32768f * channels), rate);
            }
        }
    }
}

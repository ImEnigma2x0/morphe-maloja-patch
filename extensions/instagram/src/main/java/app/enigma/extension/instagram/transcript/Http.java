package app.enigma.extension.instagram.transcript;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

final class Http {
    private static final int MAX_TEXT_BYTES = 4 * 1024 * 1024;

    private Http() {
    }

    static String text(String url, WhisperNative.Listener listener) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        copy(url, output, null, 0, MAX_TEXT_BYTES, listener);
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }

    static void file(String url, File target, long size, String sha256, WhisperNative.Listener listener)
            throws IOException {
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) throw new IOException("Cannot create " + parent);
        File partial = new File(target.getPath() + ".part");
        try {
            MessageDigest digest = sha256 == null ? null : MessageDigest.getInstance("SHA-256");
            try (OutputStream output = new FileOutputStream(partial)) {
                copy(url, output, digest, size, Long.MAX_VALUE, listener);
            }
            if (digest != null && !sha256.equals(hex(digest.digest()))) throw new IOException("Checksum mismatch");
            if (!partial.renameTo(target)) throw new IOException("Cannot save " + target);
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        } finally {
            partial.delete();
        }
    }

    private static void copy(String url, OutputStream output, MessageDigest digest, long size, long limit,
                             WhisperNative.Listener listener) throws IOException {
        if (!url.startsWith("https://")) throw new IOException("Unexpected address");
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(15_000);
        connection.setReadTimeout(30_000);
        try {
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + status);
            long total = size > 0 ? size : connection.getContentLengthLong();
            long read = 0;
            int lastPercent = -1;
            byte[] buffer = new byte[64 * 1024];
            try (InputStream input = connection.getInputStream()) {
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (listener.isCancelled()) throw new CancelledException();
                    read += count;
                    if (read > limit) throw new IOException("Response too large");
                    output.write(buffer, 0, count);
                    if (digest != null) digest.update(buffer, 0, count);
                    int percent = total > 0 ? (int) Math.min(100, read * 100 / total) : 0;
                    if (percent != lastPercent) {
                        lastPercent = percent;
                        listener.onProgress(percent);
                    }
                }
            }
        } finally {
            connection.disconnect();
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder text = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            text.append(Character.forDigit((value >> 4) & 0xF, 16)).append(Character.forDigit(value & 0xF, 16));
        }
        return text.toString();
    }

    static final class CancelledException extends IOException {
    }
}

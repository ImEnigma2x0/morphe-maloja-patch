package app.enigma.extension.instagram.transcript;

import android.content.Context;

import java.io.File;

enum WhisperModel {
    BASE("ggml-base-q5_1.bin", 59707625L, "422f1ae452ade6f30a004d7e5c6a43195e4433bc370bf23fac9cc591f01a8898"),
    TINY("ggml-tiny-q5_1.bin", 32152673L, "818710568da3ca15689e31a743197b520007872ff9576237bda97bd1b469c3d7");

    private static final String BASE_URL = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/";
    private static final String PREFERENCES = "enigma_transcript";
    private static final String KEY_MODEL = "model";

    final String fileName;
    final long size;
    final String sha256;

    WhisperModel(String fileName, long size, String sha256) {
        this.fileName = fileName;
        this.size = size;
        this.sha256 = sha256;
    }

    static WhisperModel selected(Context context) {
        String name = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(KEY_MODEL, null);
        for (WhisperModel model : values()) {
            if (model.name().equals(name)) return model;
        }
        return null;
    }

    void select(Context context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().putString(KEY_MODEL, name()).apply();
    }

    String url() {
        return BASE_URL + fileName;
    }

    File file(Context context) {
        return new File(new File(context.getNoBackupFilesDir(), "enigma_whisper"), fileName);
    }

    boolean isDownloaded(Context context) {
        return file(context).length() == size;
    }

    int megabytes() {
        return Math.round(size / 1_000_000f);
    }
}

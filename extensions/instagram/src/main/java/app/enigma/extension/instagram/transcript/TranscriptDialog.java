package app.enigma.extension.instagram.transcript;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class TranscriptDialog {
    private static final String TAG = "EnigmaTranscript";
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Activity activity;
    private final VideoSource source;
    private AlertDialog dialog;
    private TextView status;
    private TextView text;
    private ProgressBar progress;
    private Button changeModel;
    private String transcript = "";
    private volatile boolean closed;

    private TranscriptDialog(Activity activity, VideoSource source) {
        this.activity = activity;
        this.source = source;
    }

    static void show(Activity activity, Object media) {
        new TranscriptDialog(activity, VideoSource.of(media)).open();
    }

    private void open() {
        dialog = new AlertDialog.Builder(activity, theme())
                .setTitle(Texts.TITLE.get())
                .setView(content())
                .setPositiveButton(Texts.COPY.get(), null)
                .setNeutralButton(Texts.WHISPER.get(), null)
                .setNegativeButton(Texts.CLOSE.get(), null)
                .create();
        dialog.setOnDismissListener(d -> closed = true);
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        button(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> copy());
        button(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(view -> startWhisper());
        if (source.subtitlesUrl == null) {
            idle(Texts.NO_CAPTIONS.get(), "");
        } else {
            loadCaptions();
        }
    }

    private int theme() {
        int night = activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES
                ? android.R.style.Theme_DeviceDefault_Dialog_Alert
                : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
    }

    private View content() {
        int padding = dp(24);
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(padding, dp(12), padding, 0);
        status = new TextView(activity);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        status.setAlpha(0.75f);
        progress = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        text = new TextView(activity);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        text.setTextIsSelectable(true);
        text.setPadding(0, dp(12), 0, dp(12));
        changeModel = new Button(activity, null, android.R.attr.borderlessButtonStyle);
        changeModel.setText(Texts.CHANGE_MODEL.get());
        changeModel.setOnClickListener(view -> chooseModel());
        layout.addView(status);
        layout.addView(progress);
        layout.addView(text);
        layout.addView(changeModel);
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(layout);
        return scroll;
    }

    private void loadCaptions() {
        busy(Texts.LOADING.get(), -1);
        WORKER.execute(() -> {
            String result = "";
            try {
                result = Subtitles.toPlainText(Http.text(source.subtitlesUrl, listener(null)));
            } catch (IOException | RuntimeException e) {
                Log.w(TAG, "Captions failed", e);
            }
            String captions = result;
            post(() -> {
                if (captions.isEmpty()) idle(Texts.CAPTIONS_FAILED.get(), "");
                else idle(Texts.SOURCE_INSTAGRAM.get(), captions);
            });
        });
    }

    private void startWhisper() {
        WhisperModel model = WhisperModel.selected(activity);
        if (model == null) chooseModel();
        else transcribe(model);
    }

    private void chooseModel() {
        WhisperModel[] models = WhisperModel.values();
        String[] labels = new String[models.length];
        for (int i = 0; i < models.length; i++) {
            Texts label = models[i] == WhisperModel.BASE ? Texts.MODEL_BASE : Texts.MODEL_TINY;
            labels[i] = label.get(models[i].megabytes());
            if (models[i].isDownloaded(activity)) labels[i] += " · " + Texts.DOWNLOADED.get();
        }
        new AlertDialog.Builder(activity, theme())
                .setTitle(Texts.CHOOSE_MODEL.get())
                .setItems(labels, (choice, index) -> {
                    models[index].select(activity);
                    transcribe(models[index]);
                })
                .setNegativeButton(Texts.CLOSE.get(), null)
                .show();
    }

    private void transcribe(WhisperModel model) {
        Context context = activity.getApplicationContext();
        String previous = transcript;
        busy(Texts.DOWNLOADING_AUDIO.get(0), 0);
        WORKER.execute(() -> {
            try {
                if (!model.isDownloaded(context)) {
                    Http.file(model.url(), model.file(context), model.size, model.sha256, listener(Texts.DOWNLOADING_MODEL));
                }
                float[] samples = readAudio(context);
                String result = "";
                if (samples.length > 0) {
                    report(Texts.TRANSCRIBING, 0);
                    String raw = WhisperNative.run(model.file(context), samples, listener(Texts.TRANSCRIBING));
                    if (raw == null) return;
                    result = Subtitles.cleanWhisper(raw);
                }
                String done = result;
                post(() -> idle(done.isEmpty() ? Texts.NO_SPEECH.get() : Texts.SOURCE_WHISPER.get(),
                        done.isEmpty() ? previous : done));
            } catch (Http.CancelledException ignored) {
            } catch (IOException | RuntimeException | LinkageError | OutOfMemoryError e) {
                Log.e(TAG, "Transcription failed", e);
                String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                post(() -> idle(Texts.FAILED.get(reason), previous));
            }
        });
    }

    private float[] readAudio(Context context) throws IOException {
        List<String> urls = source.audioUrls;
        IOException failure = new IOException("No audio address");
        for (String url : urls) {
            File file = new File(context.getCacheDir(), "enigma_transcript_" + System.nanoTime() + ".mp4");
            try {
                Http.file(url, file, 0, null, listener(Texts.DOWNLOADING_AUDIO));
                post(() -> busy(Texts.DECODING.get(), -1));
                return AudioDecoder.decode(file, listener(null));
            } catch (Http.CancelledException e) {
                throw e;
            } catch (IOException e) {
                Log.w(TAG, "Audio source failed", e);
                failure = e;
            } finally {
                file.delete();
            }
        }
        throw failure;
    }

    private WhisperNative.Listener listener(Texts label) {
        return new WhisperNative.Listener() {
            @Override
            public void onProgress(int percent) {
                if (label != null) report(label, percent);
            }

            @Override
            public boolean isCancelled() {
                return closed;
            }
        };
    }

    private void report(Texts label, int percent) {
        post(() -> busy(label.get(percent), percent));
    }

    private void post(Runnable action) {
        main.post(() -> {
            if (!closed && dialog.isShowing()) action.run();
        });
    }

    private void busy(String message, int percent) {
        status.setText(message);
        progress.setVisibility(View.VISIBLE);
        progress.setIndeterminate(percent < 0);
        if (percent >= 0) progress.setProgress(percent);
        text.setVisibility(transcript.isEmpty() ? View.GONE : View.VISIBLE);
        changeModel.setVisibility(View.GONE);
        button(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);
        button(AlertDialog.BUTTON_POSITIVE).setEnabled(!transcript.isEmpty());
    }

    private void idle(String message, String result) {
        transcript = result;
        status.setText(message);
        progress.setVisibility(View.GONE);
        text.setText(result);
        text.setVisibility(result.isEmpty() ? View.GONE : View.VISIBLE);
        changeModel.setVisibility(WhisperModel.selected(activity) == null ? View.GONE : View.VISIBLE);
        button(AlertDialog.BUTTON_NEUTRAL).setEnabled(!source.audioUrls.isEmpty());
        button(AlertDialog.BUTTON_POSITIVE).setEnabled(!result.isEmpty());
    }

    private void copy() {
        ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
        clipboard.setPrimaryClip(ClipData.newPlainText(Texts.TITLE.get(), transcript));
        Toast.makeText(activity, Texts.COPIED.get(), Toast.LENGTH_SHORT).show();
    }

    private Button button(int which) {
        return dialog.getButton(which);
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}

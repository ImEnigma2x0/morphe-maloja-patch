#include <jni.h>

#include <atomic>
#include <string>
#include <vector>

#include "whisper.h"

namespace {

struct Session {
    JNIEnv *env;
    jobject listener;
    jmethodID onProgress;
    jmethodID isCancelled;
    std::atomic<bool> cancelled{false};
};

void onProgress(whisper_context *, whisper_state *, int progress, void *data) {
    auto *session = static_cast<Session *>(data);
    if (session->cancelled) return;
    session->env->CallVoidMethod(session->listener, session->onProgress, progress);
    if (session->env->CallBooleanMethod(session->listener, session->isCancelled)) {
        session->cancelled = true;
    }
}

bool onEncoderBegin(whisper_context *, whisper_state *, void *data) {
    auto *session = static_cast<Session *>(data);
    if (session->env->CallBooleanMethod(session->listener, session->isCancelled)) {
        session->cancelled = true;
    }
    return !session->cancelled;
}

bool shouldAbort(void *data) {
    return static_cast<Session *>(data)->cancelled;
}

jbyteArray toBytes(JNIEnv *env, const std::string &text) {
    auto length = static_cast<jsize>(text.size());
    jbyteArray bytes = env->NewByteArray(length);
    if (bytes != nullptr) {
        env->SetByteArrayRegion(bytes, 0, length, reinterpret_cast<const jbyte *>(text.data()));
    }
    return bytes;
}

}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_app_enigma_extension_instagram_transcript_WhisperNative_transcribe(
        JNIEnv *env, jclass, jstring modelPath, jfloatArray samples, jint threads, jobject listener) {
    const char *path = env->GetStringUTFChars(modelPath, nullptr);
    if (path == nullptr) return nullptr;
    whisper_context_params contextParams = whisper_context_default_params();
    contextParams.use_gpu = false;
    whisper_context *context = whisper_init_from_file_with_params(path, contextParams);
    env->ReleaseStringUTFChars(modelPath, path);
    if (context == nullptr) return nullptr;

    jclass listenerClass = env->GetObjectClass(listener);
    Session session{env, listener,
                    env->GetMethodID(listenerClass, "onProgress", "(I)V"),
                    env->GetMethodID(listenerClass, "isCancelled", "()Z")};
    if (session.onProgress == nullptr || session.isCancelled == nullptr) {
        whisper_free(context);
        return nullptr;
    }

    std::vector<float> audio(static_cast<size_t>(env->GetArrayLength(samples)));
    env->GetFloatArrayRegion(samples, 0, static_cast<jsize>(audio.size()), audio.data());

    whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    params.n_threads = threads;
    params.language = "auto";
    params.translate = false;
    params.no_context = true;
    params.suppress_nst = true;
    params.print_progress = false;
    params.print_realtime = false;
    params.print_timestamps = false;
    params.print_special = false;
    params.progress_callback = onProgress;
    params.progress_callback_user_data = &session;
    params.encoder_begin_callback = onEncoderBegin;
    params.encoder_begin_callback_user_data = &session;
    params.abort_callback = shouldAbort;
    params.abort_callback_user_data = &session;

    int status = whisper_full(context, params, audio.data(), static_cast<int>(audio.size()));
    std::string text;
    if (status == 0 && !session.cancelled) {
        int segments = whisper_full_n_segments(context);
        for (int i = 0; i < segments; i++) {
            text += whisper_full_get_segment_text(context, i);
            text += '\n';
        }
    }
    whisper_free(context);
    if (status != 0 || session.cancelled || env->ExceptionCheck()) return nullptr;
    return toBytes(env, text);
}

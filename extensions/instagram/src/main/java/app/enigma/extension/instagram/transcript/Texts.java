package app.enigma.extension.instagram.transcript;

import java.util.Locale;

enum Texts {
    TITLE("Transcript", "Transcrição"),
    COPY("Copy", "Copiar"),
    CLOSE("Close", "Fechar"),
    WHISPER("Transcribe with Whisper", "Transcrever com Whisper"),
    CHANGE_MODEL("Change model", "Trocar modelo"),
    COPIED("Transcript copied", "Transcrição copiada"),
    LOADING("Loading captions…", "Carregando legenda…"),
    SOURCE_INSTAGRAM("Instagram captions", "Legenda do Instagram"),
    SOURCE_WHISPER("Transcribed on this device", "Transcrito no celular"),
    NO_CAPTIONS("This video has no Instagram captions. You can transcribe it on this device.",
            "Este vídeo não tem legenda do Instagram. Você pode transcrever no celular."),
    CAPTIONS_FAILED("Could not load the Instagram captions. You can transcribe the video on this device.",
            "Não deu para carregar a legenda do Instagram. Você pode transcrever no celular."),
    CHOOSE_MODEL("Whisper model", "Modelo do Whisper"),
    MODEL_BASE("Base · %d MB · more accurate", "Base · %d MB · mais preciso"),
    MODEL_TINY("Tiny · %d MB · faster", "Tiny · %d MB · mais rápido"),
    DOWNLOADED("downloaded", "já baixado"),
    DOWNLOADING_MODEL("Downloading model… %d%%", "Baixando modelo… %d%%"),
    DOWNLOADING_AUDIO("Downloading audio… %d%%", "Baixando áudio… %d%%"),
    DECODING("Reading audio…", "Lendo o áudio…"),
    TRANSCRIBING("Transcribing… %d%%", "Transcrevendo… %d%%"),
    NO_SPEECH("No speech was found in this video.", "Nenhuma fala encontrada neste vídeo."),
    FAILED("Could not transcribe the video: %s", "Não deu para transcrever o vídeo: %s"),
    NOT_VIDEO("This post is not a video", "Esta publicação não é um vídeo");

    private final String english;
    private final String portuguese;

    Texts(String english, String portuguese) {
        this.english = english;
        this.portuguese = portuguese;
    }

    String get(Object... args) {
        String text = "pt".equals(Locale.getDefault().getLanguage()) ? portuguese : english;
        return args.length == 0 ? text : String.format(Locale.getDefault(), text, args);
    }
}

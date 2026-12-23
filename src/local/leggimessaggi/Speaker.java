package local.leggimessaggi;

import android.content.Context;
import android.media.*;
import android.net.Uri;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;
import java.io.File;
import java.util.List;
import java.util.Locale;

/** Sintetizza il testo su file e lo riproduce come audio multimediale. */
final class Speaker {
    interface Listener {
        void onStart();
        void onEnd();
        /** Fine della lettura; true se ne è già partita un'altra, così la musica non riprende nel mezzo. */
        default boolean onFinished() { return false; }
        default void onVoiceChecked() {}
    }

    /** MISSING: nessun lettore vocale funzionante; NO_LANGUAGE: c'è ma non parla la lingua scelta. */
    enum Voice { OK, MISSING, NO_LANGUAGE }
    static final String TAG = "LeggiMessaggi";

    private final Context context;
    private final Listener listener;
    private final AudioManager audio;
    private final AudioAttributes attrs = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
    private final AudioFocusRequest focus;
    private TextToSpeech tts;
    private String engine;
    private MediaPlayer player;
    private boolean ready;
    private boolean missing;
    /** Testi da sintetizzare e audio (Uri) da riprodurre, in ordine. */
    private List<Object> parts;
    private int at;
    private boolean english;
    private int generation;
    private int request;

    Speaker(Context c, Listener l) {
        Trace.init(c);
        context = c;
        listener = l;
        audio = c.getSystemService(AudioManager.class);
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener(change -> { Trace.add("focus cambiato: " + change); if (change < 0) stop(); }).build();
        create();
    }

    private void create() {
        ready = false;
        engine = Prefs.engine(context);
        missing = false;
        int g = ++generation;
        /* Rimandato: senza lettori Android risponde già dentro il costruttore, prima che tts esista. */
        TextToSpeech.OnInitListener done = status -> context.getMainExecutor().execute(() -> {
            if (g == generation) init(status);
        });
        tts = engine.isEmpty() ? new TextToSpeech(context, done) : new TextToSpeech(context, done, engine);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) {}
            @Override public void onDone(String id) { context.getMainExecutor().execute(() -> play(id)); }
            @Override public void onError(String id) {
                Trace.add("errore di sintesi");
                context.getMainExecutor().execute(Speaker.this::stop);
            }
        });
    }

    private void init(int status) {
        if (status != TextToSpeech.SUCCESS) {
            Trace.add("TTS non disponibile: " + status);
            /* Il predefinito non va, ma un lettore è installato: si usa quello senza chiedere. */
            if (engine.isEmpty() && !tts.getEngines().isEmpty()) {
                Prefs.get(context).edit().putString("lettore", tts.getEngines().get(0).name).apply();
                tts.shutdown();
                create();
                return;
            }
            missing = true;
            parts = null;
            listener.onVoiceChecked();
            listener.onEnd();
            return;
        }
        Trace.add("TTS pronto");
        ready = true;
        listener.onVoiceChecked();
        if (parts != null) step();
    }

    Voice voice() {
        if (missing) return Voice.MISSING;
        if (!ready) return Voice.OK;
        Locale wanted = Prefs.language(context).equals("en") ? Locale.UK : Locale.ITALY;
        return tts.isLanguageAvailable(wanted) < TextToSpeech.LANG_AVAILABLE ? Voice.NO_LANGUAGE : Voice.OK;
    }

    private File file() { return new File(context.getCacheDir(), "lettura.wav"); }

    void say(String text, boolean inEnglish) { say(List.of(text), inEnglish); }

    void say(List<Object> all, boolean inEnglish) {
        parts = all;
        at = 0;
        english = inEnglish;
        request++;
        step();
    }

    private void step() {
        release();
        if (parts.get(at) instanceof Uri) { start((Uri) parts.get(at)); return; }
        if (!engine.equals(Prefs.engine(context))) {
            /* Lettore cambiato nelle opzioni: si riparte, il testo resta in attesa. */
            tts.shutdown();
            create();
            return;
        }
        if (missing) { stop(); return; }
        if (!ready) return;
        tts.setLanguage(english ? Locale.UK : Locale.ITALY);
        tts.setSpeechRate(Prefs.speed(context) / 10f);
        tts.stop();
        tts.synthesizeToFile((String) parts.get(at), null, file(), String.valueOf(++request));
    }

    private void play(String id) {
        if (parts != null && id.equals(String.valueOf(request))) start(null);
    }

    /** Riproduce il testo appena sintetizzato, oppure l'audio indicato. */
    private void start(Uri audioFile) {
        try {
            Trace.add("audio focus: " + audio.requestAudioFocus(focus));
            player = new MediaPlayer();
            player.setAudioAttributes(attrs);
            if (audioFile == null) player.setDataSource(file().getPath());
            else player.setDataSource(context, audioFile);
            player.setOnCompletionListener(p -> advance());
            player.prepare();
            player.start();
            Trace.add((audioFile == null ? "lettura avviata, ms: " : "vocale avviato, ms: ") + player.getDuration());
            listener.onStart();
        } catch (Exception e) {
            Trace.add("riproduzione fallita: " + e.getClass().getSimpleName());
            stop();
        }
    }

    private void advance() {
        if (++at < parts.size()) { step(); return; }
        Trace.add("lettura finita");
        if (!listener.onFinished()) stop();
    }

    private void release() {
        if (player != null) { player.release(); player = null; }
    }

    void stop() {
        parts = null;
        tts.stop();
        release();
        audio.abandonAudioFocusRequest(focus);
        file().delete();
        listener.onEnd();
    }

    void shutdown() { generation++; stop(); tts.shutdown(); }
}

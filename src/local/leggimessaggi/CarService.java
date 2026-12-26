package local.leggimessaggi;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.media.MediaDescription;
import android.media.MediaMetadata;
import android.media.browse.MediaBrowser.MediaItem;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Bundle;
import android.service.media.MediaBrowserService;
import android.util.Log;
import java.text.SimpleDateFormat;
import java.util.*;

public class CarService extends MediaBrowserService {
    /** L'unica app che può vedere le conversazioni e comandare la lettura. */
    private static final String ANDROID_AUTO = "com.google.android.projection.gearhead";

    private MediaSession session;
    private Speaker speaker;
    private String current;
    /** Messaggi in lettura, da segnare come ascoltati alla fine. */
    private List<String> reading = new ArrayList<>();
    /** Lettura di tutte le conversazioni nuove, con quelle già passate in questo giro. */
    private boolean all;
    private final Set<String> visited = new HashSet<>();
    /** Ultimo testo letto, per riascoltarlo anche se nel frattempo risulta ascoltato. */
    private String lastTitle;
    private Bitmap lastPhoto;
    private List<Object> lastParts;
    private boolean lastEnglish;

    @Override public void onCreate() {
        super.onCreate();
        Trace.init(this);
        Trace.add("servizio creato");
        session = new MediaSession(this, Speaker.TAG);
        session.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() {
                /* Al collegamento Android Auto può riprendere da solo l'ultima app: senza una scelta non si legge. */
                Trace.add(current == null ? "comando play ignorato, nessuna scelta" : "comando play");
                if (current == null) { state(PlaybackState.STATE_PAUSED); return; }
                all = false;
                read(current);
            }
            @Override public void onPlayFromMediaId(String id, Bundle extras) {
                Trace.add("scelta voce");
                if (id.equals("tutti")) readAll();
                else if (!id.equals("voce")) { all = false; read(id); }
            }
            @Override public void onSkipToNext() { Trace.add("comando avanti"); next(); }
            @Override public void onSkipToPrevious() {
                Trace.add("comando indietro");
                if (lastParts == null) read(current); else play(lastTitle, lastPhoto, lastParts, lastEnglish);
            }
            @Override public void onPause() { Trace.add("comando pausa"); speaker.stop(); }
            @Override public void onStop() { Trace.add("comando stop"); speaker.stop(); }
        });
        setSessionToken(session.getSessionToken());
        speaker = new Speaker(this, new Speaker.Listener() {
            @Override public void onStart() { state(PlaybackState.STATE_PLAYING); }
            @Override public void onVoiceChecked() { notifyChildrenChanged("root"); }
            @Override public boolean onFinished() {
                Prefs.markHeard(CarService.this, reading);
                notifyChildrenChanged("root");
                String id = all ? nextUnheard(visited) : null;
                if (id == null) return false;
                read(id);
                return true;
            }
            @Override public void onEnd() {
                all = false;
                state(PlaybackState.STATE_PAUSED);
                stopForeground(STOP_FOREGROUND_REMOVE);
                stopSelf();
            }
        });
        state(PlaybackState.STATE_PAUSED);
        Messages.onChange(() -> getMainExecutor().execute(() -> notifyChildrenChanged("root")));
    }

    private Map<String, List<Messages.Msg>> chats() {
        Map<String, List<Messages.Msg>> all = Messages.conversations();
        if (Prefs.noGroups(this)) all.values().removeIf(c -> !c.get(0).group.isEmpty());
        return all;
    }

    private String clean(String text) { return Prefs.clean(this) ? Text.clean(text) : text; }

    private int unheard(List<Messages.Msg> chat) {
        return (int) chat.stream().filter(m -> !Prefs.heard(this, m.id)).count();
    }

    private String nextUnheard(Set<String> skip) {
        Map<String, List<Messages.Msg>> chats = chats();
        Set<String> unheard = new HashSet<>();
        chats.forEach((id, chat) -> { if (unheard(chat) > 0) unheard.add(id); });
        return Next.after(new ArrayList<>(chats.keySet()), unheard, current, skip);
    }

    /** Legge una dopo l'altra le conversazioni con messaggi nuovi, dalla prima in elenco. */
    private void readAll() {
        current = null;
        visited.clear();
        all = true;
        next();
    }

    /** Passa alla prossima conversazione con messaggi nuovi. */
    private void next() {
        String id = nextUnheard(all ? visited : Collections.emptySet());
        if (id != null) { read(id); return; }
        all = false;
        boolean english = Prefs.english(this, "");
        play(getString(R.string.no_messages), null, List.of(Prefs.spoken(this, english).getString(R.string.say_no_new)), english);
    }

    /** Legge la conversazione scelta; senza scelta, la più recente. */
    private void read(String id) {
        Map<String, List<Messages.Msg>> chats = chats();
        List<Messages.Msg> chat = id == null ? null : chats.get(id);
        if (chat == null && !chats.isEmpty()) chat = chats.values().iterator().next();
        String title = getString(R.string.no_messages);
        Bitmap photo = null;
        boolean english = Prefs.english(this, "");
        List<Object> parts = new ArrayList<>();
        current = null;
        reading = new ArrayList<>();
        if (chat != null) {
            Messages.Msg last = chat.get(chat.size() - 1);
            current = last.conversation();
            visited.add(current);
            title = last.group.isEmpty() ? last.from : last.group;
            photo = Photos.of(this, last);
            List<Messages.Msg> chosen = Choice.of(chat, m -> Prefs.heard(this, m.id));
            StringBuilder words = new StringBuilder();
            Map<String, Uri> notes = new HashMap<>();
            for (Messages.Msg m : chosen) {
                Uri note = Notes.find(this, m);
                if (note != null) notes.put(m.id, note);
                else words.append(clean(m.text)).append(' ');
            }
            english = Prefs.english(this, words.toString().trim());
            Context spoken = Prefs.spoken(this, english);
            StringBuilder b = new StringBuilder();
            boolean details = Prefs.details(this);
            if (details) b.append(spoken.getString(last.group.isEmpty() ? R.string.say_from : R.string.say_group,
                    last.app, clean(title))).append(' ');
            else if (all) b.append(clean(title)).append(". ");
            for (Messages.Msg m : chosen) {
                reading.add(m.id);
                if (details && !m.group.isEmpty()) b.append(clean(m.from)).append(": ");
                if (!notes.containsKey(m.id)) { b.append(clean(m.text)).append(". "); continue; }
                /* Il vocale si inserisce al suo posto, tra i testi prima e dopo. */
                addText(parts, b);
                parts.add(notes.get(m.id));
            }
            addText(parts, b);
        }
        if (parts.isEmpty()) parts.add(Prefs.spoken(this, english).getString(R.string.say_none));
        lastTitle = title;
        lastPhoto = photo;
        lastParts = parts;
        lastEnglish = english;
        play(title, photo, parts, english);
    }

    private static void addText(List<Object> parts, StringBuilder b) {
        if (!b.toString().isBlank()) parts.add(b.length() > 3000 ? b.substring(0, 3000) : b.toString());
        b.setLength(0);
    }

    private void play(String title, Bitmap photo, List<Object> parts, boolean english) {
        session.setActive(true);
        session.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, photo)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, getString(R.string.app_name)).build());
        state(PlaybackState.STATE_BUFFERING);
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("lettura", getString(R.string.reading), NotificationManager.IMPORTANCE_LOW));
            Notification n = new Notification.Builder(this, "lettura")
                    .setSmallIcon(R.drawable.icon).setContentTitle(title)
                    .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken())).build();
            startForegroundService(new Intent(this, CarService.class));
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } catch (Exception e) {
            Trace.add("servizio in primo piano negato: " + e);
        }
        speaker.say(parts, english);
    }

    private void state(int s) {
        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                        | PlaybackState.ACTION_STOP | PlaybackState.ACTION_PLAY_FROM_MEDIA_ID
                        | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                .setState(s, 0, 1f).build());
    }

    @Override public BrowserRoot onGetRoot(String pkg, int uid, Bundle hints) {
        /* Android ha già verificato che pkg appartenga davvero a chi si collega. */
        boolean allowed = pkg.equals(ANDROID_AUTO);
        Trace.add((allowed ? "collegato: " : "rifiutato: ") + pkg);
        if (!allowed) return null;
        return new BrowserRoot("root", null);
    }

    @Override public void onLoadChildren(String parent, Result<List<MediaItem>> result) {
        List<MediaItem> items = new ArrayList<>();
        Speaker.Voice voice = speaker.voice();
        if (voice != Speaker.Voice.OK) {
            items.add(item("voce", "⚠ " + getString(voice == Speaker.Voice.MISSING ? R.string.warn_missing
                    : R.string.warn_language), getString(R.string.car_fix)));
        }
        int fresh = chats().values().stream().mapToInt(this::unheard).sum();
        if (fresh > 0) items.add(item("tutti", getString(R.string.read_all),
                getResources().getQuantityString(R.plurals.unheard, fresh, fresh)));
        SimpleDateFormat time = new SimpleDateFormat("HH:mm", Locale.ITALY);
        for (Map.Entry<String, List<Messages.Msg>> c : chats().entrySet()) {
            List<Messages.Msg> chat = c.getValue();
            Messages.Msg last = chat.get(chat.size() - 1);
            int unheard = unheard(chat);
            String name = last.group.isEmpty() ? last.from : last.group;
            String state = unheard == 0 ? getString(R.string.heard)
                    : getResources().getQuantityString(R.plurals.unheard, unheard, unheard);
            String subtitle = last.app + " · " + time.format(new Date(last.time)) + " · " + state;
            if (Prefs.preview(this)) subtitle = state + " · " + clean(last.text);
            items.add(item(c.getKey(), (unheard > 0 ? "● " : "✓ ") + name, subtitle, Apps.icon(this, last.pkg)));
        }
        if (items.isEmpty()) items.add(item("vuoto", getString(R.string.no_messages),
                Apps.chosen(this).isEmpty() ? getString(R.string.no_apps_chosen) : ""));
        Trace.add("elenco richiesto, voci: " + items.size());
        result.sendResult(items);
    }

    private static MediaItem item(String id, String title, String subtitle) {
        return item(id, title, subtitle, null);
    }

    private static MediaItem item(String id, String title, String subtitle, Bitmap icon) {
        return new MediaItem(new MediaDescription.Builder()
                .setMediaId(id).setTitle(title).setSubtitle(subtitle).setIconBitmap(icon).build(), MediaItem.FLAG_PLAYABLE);
    }

    @Override public void onDestroy() {
        Trace.add("servizio chiuso");
        Messages.onChange(null);
        speaker.shutdown();
        session.release();
        super.onDestroy();
    }
}

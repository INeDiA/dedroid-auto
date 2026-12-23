package local.leggimessaggi;

import android.app.Activity;
import android.app.LocaleManager;
import android.os.LocaleList;
import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.content.pm.ResolveInfo;
import android.speech.tts.TextToSpeech;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private Speaker speaker;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.main);
        findViewById(R.id.test).setOnClickListener(v -> testVoice());
        findViewById(R.id.access).setOnClickListener(
                v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        option(R.id.details, "dettagli", Prefs.details(this));
        option(R.id.clean, "pulisci", Prefs.clean(this));
        option(R.id.noGroups, "senzaGruppi", Prefs.noGroups(this));
        option(R.id.preview, "anteprima", Prefs.preview(this));

        TextView speedLabel = findViewById(R.id.speedLabel);
        SeekBar speed = findViewById(R.id.speed);
        speed.setProgress(Prefs.speed(this));
        speedLabel.setText(speedText(speed.getProgress()));
        speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                speedLabel.setText(speedText(value));
                Prefs.get(MainActivity.this).edit().putInt("velocita", value).apply();
                summaries();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });

        RadioGroup language = findViewById(R.id.language);
        String chosen = Prefs.language(this);
        language.check(chosen.equals("en") ? R.id.en : chosen.equals("auto") ? R.id.auto : R.id.it);
        language.setOnCheckedChangeListener((g, id) -> {
            Prefs.get(this).edit()
                    .putString("lingua", id == R.id.en ? "en" : id == R.id.auto ? "auto" : "it").apply();
            summaries();
            showWarning(speaker.voice());
            Messages.changed();
        });

        RadioGroup count = findViewById(R.id.count);
        int n = Prefs.count(this);
        count.check(n == 1 ? R.id.count1 : n == 3 ? R.id.count3 : n == Prefs.UNHEARD ? R.id.countNew : R.id.count5);
        count.setOnCheckedChangeListener((g, id) -> {
            Prefs.get(this).edit().putInt("quanti",
                    id == R.id.count1 ? 1 : id == R.id.count3 ? 3 : id == R.id.countNew ? Prefs.UNHEARD : 5).apply();
            summaries();
        });

        section(R.id.voiceHeader, R.id.voiceBody, R.id.voiceArrow);
        section(R.id.readingHeader, R.id.readingBody, R.id.readingArrow);
        section(R.id.appsHeader, R.id.appsBody, R.id.appsArrow);
        section(R.id.notesHeader, R.id.notesBody, R.id.notesArrow);
        findViewById(R.id.notesButton).setOnClickListener(v -> {
            if (Notes.tree(this) != null) { Notes.forget(this); notes(); return; }
            try {
                startActivityForResult(Notes.picker(), 1);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, R.string.no_app, Toast.LENGTH_LONG).show();
            }
        });
        section(R.id.localeHeader, R.id.localeBody, R.id.localeArrow);
        ((TextView) findViewById(R.id.count3)).setText(getString(R.string.last_n, 3));
        ((TextView) findViewById(R.id.count5)).setText(getString(R.string.last_n, 5));

        LocaleManager locales = getSystemService(LocaleManager.class);
        RadioGroup locale = findViewById(R.id.localeBody);
        locale.check(localeButton());
        locale.setOnCheckedChangeListener((g, id) -> {
            if (id == localeButton()) return;
            locales.setApplicationLocales(id == R.id.localePhone ? LocaleList.getEmptyLocaleList()
                    : LocaleList.forLanguageTags(id == R.id.localeIt ? "it" : "en"));
            Messages.changed();
        });

        findViewById(R.id.clear).setOnClickListener(v -> {
            Prefs.clear(this);
            Toast.makeText(this, R.string.cleared, Toast.LENGTH_SHORT).show();
        });
    }

    /** Apre e chiude una sezione; chiusa mostra il riassunto delle scelte. */
    private void section(int header, int body, int arrow) {
        findViewById(header).setOnClickListener(v -> {
            View content = findViewById(body);
            boolean open = content.getVisibility() != View.VISIBLE;
            content.setVisibility(open ? View.VISIBLE : View.GONE);
            ((TextView) findViewById(arrow)).setText(open ? "▴" : "▾");
            summaries();
        });
    }

    private void summaries() {
        String language = Prefs.language(this);
        int count = Prefs.count(this);
        ((TextView) findViewById(R.id.voiceSummary)).setText(speedText(Prefs.speed(this)) + " · "
                + getString(language.equals("en") ? R.string.sum_english
                : language.equals("auto") ? R.string.sum_automatic : R.string.sum_italian));
        ((TextView) findViewById(R.id.readingSummary)).setText(
                (count == 1 ? getString(R.string.only_last) : count == Prefs.UNHEARD ? getString(R.string.only_unheard)
                : getString(R.string.last_n, count))
                + " · " + getString(Prefs.details(this) ? R.string.with_author : R.string.text_only));
        List<String> on = new ArrayList<>();
        for (String pkg : Apps.seen(this)) if (Apps.enabled(this, pkg)) on.add(Apps.name(this, pkg));
        Collections.sort(on, String.CASE_INSENSITIVE_ORDER);
        int locale = localeButton();
        ((TextView) findViewById(R.id.localeSummary)).setText(((TextView) findViewById(locale)).getText());
        ((TextView) findViewById(R.id.appsSummary)).setText(on.isEmpty() ? getString(R.string.none) : String.join(", ", on));
    }

    /** Il pulsante che corrisponde alla lingua scelta per l'app. */
    private int localeButton() {
        LocaleList list = getSystemService(LocaleManager.class).getApplicationLocales();
        return list.isEmpty() ? R.id.localePhone
                : list.get(0).getLanguage().equals("it") ? R.id.localeIt : R.id.localeEn;
    }

    private void testVoice() {
        boolean english = Prefs.english(this, "");
        speaker.say(Prefs.spoken(this, english).getString(R.string.say_test), english);
    }

    private String speedText(int tenths) {
        return getString(R.string.speed, tenths / 10f);
    }

    private void option(int view, String key, boolean on) {
        Switch s = findViewById(view);
        s.setChecked(on);
        s.setOnCheckedChangeListener((v, value) -> {
            Prefs.get(this).edit().putBoolean(key, value).apply();
            Messages.changed();
            summaries();
        });
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        if (!Notes.accept(this, data.getData())) Toast.makeText(this, R.string.notes_wrong, Toast.LENGTH_LONG).show();
        notes();
    }

    private void notes() {
        boolean on = Notes.tree(this) != null;
        ((TextView) findViewById(R.id.notesSummary)).setText(on ? R.string.notes_on : R.string.notes_off);
        ((Button) findViewById(R.id.notesButton)).setText(on ? R.string.notes_disable : R.string.notes_choose);
    }

    /** Ricontrolla stato e app ogni volta che si torna sulla schermata. */
    @Override protected void onResume() {
        super.onResume();
        /* Ricreato ogni volta: così si accorge di un lettore vocale appena installato. */
        engines();
        newSpeaker();
        notes();
        boolean access = getSystemService(NotificationManager.class)
                .isNotificationListenerAccessGranted(new ComponentName(this, Listener.class));
        TextView status = findViewById(R.id.status);
        status.setText(access ? R.string.access_on : R.string.access_off);
        status.setTextColor(getColor(access ? R.color.ok : R.color.warn));
        Button button = findViewById(R.id.access);
        button.setText(R.string.access_enable);
        button.setVisibility(access ? View.GONE : View.VISIBLE);

        LinearLayout list = findViewById(R.id.apps);
        list.removeAllViews();
        List<String> apps = new ArrayList<>(Apps.seen(this));
        apps.sort(Comparator.comparing(p -> Apps.name(this, p), String.CASE_INSENSITIVE_ORDER));
        float dp = getResources().getDisplayMetrics().density;
        for (String pkg : apps) {
            Switch s = new Switch(this);
            s.setText(Apps.name(this, pkg));
            s.setTextSize(16);
            s.setTextColor(getColor(R.color.text));
            s.setMinHeight((int) (56 * dp));
            try {
                Drawable icon = getPackageManager().getApplicationIcon(pkg);
                icon.setBounds(0, 0, (int) (32 * dp), (int) (32 * dp));
                s.setCompoundDrawables(icon, null, null, null);
                s.setCompoundDrawablePadding((int) (16 * dp));
            } catch (PackageManager.NameNotFoundException e) {
                Trace.add("icona non trovata");
            }
            s.setChecked(Apps.enabled(this, pkg));
            s.setOnCheckedChangeListener((v, on) -> {
                Apps.choose(this, pkg, on);
                summaries();
            });
            list.addView(s);
        }
        summaries();
    }

    private void newSpeaker() {
        if (speaker != null) speaker.shutdown();
        speaker = new Speaker(this, new Speaker.Listener() {
            @Override public void onStart() {}
            @Override public void onEnd() {}
            @Override public void onVoiceChecked() { if (speaker != null) showWarning(speaker.voice()); }
        });
    }

    /** I lettori vocali installati, più quello predefinito del telefono. */
    private Map<String, String> installed() {
        Map<String, String> out = new LinkedHashMap<>();
        out.put("", getString(R.string.engine_default));
        Intent service = new Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE);
        for (ResolveInfo r : getPackageManager().queryIntentServices(service, 0)) {
            out.put(r.serviceInfo.packageName, r.loadLabel(getPackageManager()).toString());
        }
        return out;
    }

    private void engines() {
        RadioGroup group = findViewById(R.id.engine);
        group.setOnCheckedChangeListener(null);
        group.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        int selected = 0;
        for (Map.Entry<String, String> e : installed().entrySet()) {
            RadioButton b = new RadioButton(this);
            b.setId(View.generateViewId());
            b.setText(e.getValue());
            b.setTag(e.getKey());
            b.setTextSize(16);
            b.setTextColor(getColor(R.color.text));
            b.setMinHeight((int) (52 * dp));
            group.addView(b);
            if (selected == 0 || e.getKey().equals(Prefs.engine(this))) selected = b.getId();
        }
        group.check(selected);
        suggestions();
        group.setOnCheckedChangeListener((g, id) -> {
            Prefs.get(this).edit().putString("lettore", (String) g.findViewById(id).getTag()).apply();
            newSpeaker();
        });
    }

    /** Lettori liberi consigliati, mostrati solo se non ci sono già. */
    private void suggestions() {
        LinearLayout list = findViewById(R.id.suggestions);
        list.removeAllViews();
        suggest(list, "com.reecedunn.espeak", R.string.get_espeak, R.string.get_espeak_info);
    }

    private void suggest(LinearLayout list, String pkg, int label, int description) {
        if (installed().containsKey(pkg)) return;
        TextView text = new TextView(this);
        text.setText(description);
        text.setTextColor(getColor(R.color.muted));
        Button b = (Button) getLayoutInflater().inflate(R.layout.button, list, false);
        b.setText(label);
        b.setOnClickListener(v -> open(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://f-droid.org/packages/" + pkg + "/"))));
        list.addView(b);
        list.addView(text);
    }

    private void showWarning(Speaker.Voice voice) {
        findViewById(R.id.voiceWarning).setVisibility(voice == Speaker.Voice.OK ? View.GONE : View.VISIBLE);
        if (voice == Speaker.Voice.OK) return;
        boolean missing = voice == Speaker.Voice.MISSING;
        ((TextView) findViewById(R.id.warningTitle)).setText(
                missing ? R.string.warn_missing : R.string.warn_language);
        ((TextView) findViewById(R.id.warningText)).setText(missing
                ? R.string.warn_missing_info : R.string.warn_language_info);
        Button button = findViewById(R.id.warningButton);
        button.setText(missing ? R.string.get_espeak : R.string.voice_settings);
        button.setOnClickListener(v -> open(missing
                ? new Intent(Intent.ACTION_VIEW, Uri.parse("https://f-droid.org/packages/com.reecedunn.espeak/"))
                : new Intent("com.android.settings.TTS_SETTINGS")));
    }

    private void open(Intent intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onDestroy() { speaker.shutdown(); super.onDestroy(); }
}

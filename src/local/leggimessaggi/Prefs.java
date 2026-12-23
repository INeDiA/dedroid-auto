package local.leggimessaggi;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import java.util.*;

/** Opzioni di lettura, e cosa è già stato ascoltato (solo codici, mai testi). */
final class Prefs {
    static final int UNHEARD = 0;

    static SharedPreferences get(Context c) { return c.getSharedPreferences("app", Context.MODE_PRIVATE); }

    static boolean details(Context c) { return get(c).getBoolean("dettagli", false); }
    static boolean clean(Context c) { return get(c).getBoolean("pulisci", true); }
    static boolean noGroups(Context c) { return get(c).getBoolean("senzaGruppi", false); }
    static boolean preview(Context c) { return get(c).getBoolean("anteprima", false); }
    /** Velocità in decimi: 10 è quella normale. */
    static int speed(Context c) { return get(c).getInt("velocita", 10); }
    /** Quanti messaggi leggere; UNHEARD per i soli non ascoltati. */
    static int count(Context c) { return get(c).getInt("quanti", 5); }
    static String language(Context c) { return get(c).getString("lingua", "it"); }
    static long clearedAt(Context c) { return get(c).getLong("svuotato", 0); }

    /** Pacchetto del lettore vocale scelto; vuoto per quello predefinito del telefono. */
    static String engine(Context c) { return get(c).getString("lettore", ""); }

    /** Se leggere questo testo in inglese; senza testo vale la lingua dell'app. */
    static boolean english(Context c, String text) {
        String language = language(c);
        if (!language.equals("auto")) return language.equals("en");
        return text.isEmpty() ? !c.getResources().getConfiguration().getLocales().get(0).getLanguage().equals("it")
                : Text.english(text);
    }

    /** Le frasi dette a voce seguono la lingua della voce, non quella dell'app. */
    static Context spoken(Context c, boolean english) {
        Configuration config = new Configuration(c.getResources().getConfiguration());
        config.setLocale(english ? Locale.UK : Locale.ITALY);
        return c.createConfigurationContext(config);
    }

    static synchronized boolean heard(Context c, String id) { return heardList(c).contains(id); }

    static synchronized void markHeard(Context c, List<String> ids) {
        List<String> all = heardList(c);
        for (String id : ids) if (!all.contains(id)) all.add(id);
        while (all.size() > 200) all.remove(0);
        get(c).edit().putString("ascoltati", String.join(",", all)).apply();
    }

    private static List<String> heardList(Context c) {
        return new ArrayList<>(Arrays.asList(get(c).getString("ascoltati", "").split(",")));
    }

    static void clear(Context c) {
        get(c).edit().putLong("svuotato", System.currentTimeMillis()).apply();
        Messages.clear();
    }
}

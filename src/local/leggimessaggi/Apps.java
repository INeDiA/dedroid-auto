package local.leggimessaggi;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import java.util.*;

/** App scelte per la lettura. */
final class Apps {
    static final String SMS = "foundation.e.message";

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("app", Context.MODE_PRIVATE);
    }

    /** App che hanno inviato almeno una conversazione. */
    static Set<String> seen(Context c) { return new HashSet<>(prefs(c).getStringSet("viste", new HashSet<>())); }

    /** Una app nuova resta spenta finché non viene scelta. */
    static boolean enabled(Context c, String pkg) { return chosen(c).contains(pkg); }

    static Set<String> chosen(Context c) { return new HashSet<>(prefs(c).getStringSet("scelte", new HashSet<>())); }

    static void remember(Context c, String pkg) {
        Set<String> set = seen(c);
        if (set.add(pkg)) prefs(c).edit().putStringSet("viste", set).apply();
    }

    static void choose(Context c, String pkg, boolean on) {
        Set<String> set = chosen(c);
        if (on) set.add(pkg); else { set.remove(pkg); Messages.remove(pkg); }
        prefs(c).edit().putStringSet("scelte", set).remove("escluse").apply();
        if (on) Listener.reload();
    }

    private static final int ICON = 96;
    private static final Map<String, Bitmap> icons = new HashMap<>();

    /** Icona dell'app come immagine, piccola perché viene inviata all'auto; null se manca. */
    static synchronized Bitmap icon(Context c, String pkg) {
        Bitmap icon = icons.get(pkg);
        if (icon != null) return icon;
        try {
            Drawable d = c.getPackageManager().getApplicationIcon(pkg);
            icon = Bitmap.createBitmap(ICON, ICON, Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, ICON, ICON);
            d.draw(new Canvas(icon));
            icons.put(pkg, icon);
            return icon;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    static String name(Context c, String pkg) {
        if (pkg.equals(SMS)) return "SMS";
        try {
            PackageManager pm = c.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }
}

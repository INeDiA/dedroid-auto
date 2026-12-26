package local.leggimessaggi;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import java.util.*;

/** Apps chosen for reading. */
final class Apps {
    static final String SMS = "foundation.e.message";

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("app", Context.MODE_PRIVATE);
    }

    /** Apps that have sent at least one conversation. */
    static Set<String> seen(Context c) { return new HashSet<>(prefs(c).getStringSet("viste", new HashSet<>())); }

    /** A new app stays off until it is chosen. */
    static boolean enabled(Context c, String pkg) { return chosen(c).contains(pkg); }

    static Set<String> chosen(Context c) { return new HashSet<>(prefs(c).getStringSet("scelte", new HashSet<>())); }

    /** Apps in another profile, such as a work profile: from here they always look uninstalled. */
    private static Set<String> elsewhere(Context c) {
        return new HashSet<>(prefs(c).getStringSet("altroProfilo", new HashSet<>()));
    }

    static void remember(Context c, String pkg, boolean otherProfile) {
        Set<String> set = seen(c), others = elsewhere(c);
        if (set.add(pkg)) prefs(c).edit().putStringSet("viste", set).apply();
        if (otherProfile && others.add(pkg)) prefs(c).edit().putStringSet("altroProfilo", others).apply();
    }

    /** Drops the apps that have been uninstalled, with their messages. */
    static void forgetUninstalled(Context c) {
        Set<String> seen = seen(c), chosen = chosen(c), gone = seen(c);
        gone.removeAll(elsewhere(c));
        gone.removeIf(pkg -> installed(c, pkg));
        if (gone.isEmpty()) return;
        seen.removeAll(gone);
        chosen.removeAll(gone);
        prefs(c).edit().putStringSet("viste", seen).putStringSet("scelte", chosen).apply();
        gone.forEach(Messages::remove);
        Photos.prune();
        Trace.add("uninstalled apps removed: " + gone.size());
    }

    private static boolean installed(Context c, String pkg) {
        try {
            c.getPackageManager().getApplicationInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    static void choose(Context c, String pkg, boolean on) {
        Set<String> set = chosen(c);
        if (on) set.add(pkg); else { set.remove(pkg); Messages.remove(pkg); Photos.prune(); }
        prefs(c).edit().putStringSet("scelte", set).remove("escluse").apply();
        if (on) Listener.reload();
    }

    private static final int ICON = 96;
    private static final Map<String, Bitmap> icons = new HashMap<>();

    /** The app icon as an image, small because it is sent to the car; null if missing. */
    static synchronized Bitmap icon(Context c, String pkg) {
        Bitmap icon = icons.get(pkg);
        if (icon != null) return icon;
        try {
            icon = Photos.draw(c.getPackageManager().getApplicationIcon(pkg), ICON);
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

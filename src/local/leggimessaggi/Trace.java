package local.leggimessaggi;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.*;

/** Registro degli eventi per capire cosa succede in auto. Mai testi né mittenti. */
final class Trace {
    private static File file;

    static synchronized void init(Context c) {
        if (file != null) return;
        File dir = c.getExternalFilesDir(null);
        if (dir == null) return;
        file = new File(dir, "eventi.txt");
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            add("CRASH " + Log.getStackTraceString(e));
            if (previous != null) previous.uncaughtException(t, e);
        });
        add("processo avviato, versione 0.20");
    }

    static synchronized void add(String event) {
        Log.i(Speaker.TAG, event);
        if (file == null) return;
        try (FileWriter w = new FileWriter(file, file.length() < 200_000)) {
            w.write(new SimpleDateFormat("dd/MM HH:mm:ss.SSS ", Locale.ITALY).format(new Date()) + event + "\n");
        } catch (Exception e) {
            Log.w(Speaker.TAG, "registro non scrivibile", e);
        }
    }
}

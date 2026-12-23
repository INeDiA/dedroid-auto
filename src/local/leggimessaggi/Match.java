package local.leggimessaggi;

import java.util.*;
import java.util.regex.*;

/** Abbina un vocale alla notifica per orario e durata (Java puro, provabile fuori dal telefono). */
final class Match {
    static final int NOT_VOICE = -2, UNKNOWN = -1;
    private static final Pattern LENGTH = Pattern.compile("\\((?:(\\d+):)?(\\d{1,2}):(\\d{2})\\)");

    /** Durata in secondi scritta nella notifica, UNKNOWN se manca, NOT_VOICE se non è un vocale. */
    static int seconds(String text) {
        if (!text.contains("\uD83C\uDFA4")) return NOT_VOICE;
        Matcher m = LENGTH.matcher(text);
        if (!m.find()) return UNKNOWN;
        int hours = m.group(1) == null ? 0 : Integer.parseInt(m.group(1));
        return hours * 3600 + Integer.parseInt(m.group(2)) * 60 + Integer.parseInt(m.group(3));
    }

    /** Se un file salvato in questo momento può essere quello del messaggio. */
    static boolean near(long message, long file, int seconds) {
        return file >= message - 5_000 && file <= message + (seconds == UNKNOWN ? 60_000 : 600_000);
    }

    /** Indice dell'unico file con la durata giusta; -1 se nessuno o se c'è un dubbio. */
    static int only(int wanted, List<Integer> durationsMs) {
        int found = -1;
        for (int i = 0; i < durationsMs.size(); i++) {
            if (wanted != UNKNOWN && Math.abs(durationsMs.get(i) - wanted * 1000) > 1200) continue;
            if (found >= 0) return -1;
            found = i;
        }
        return found;
    }
}

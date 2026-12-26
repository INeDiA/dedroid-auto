package local.leggimessaggi;

import java.util.*;
import java.util.regex.*;

/** Matches a voice message to its notification by time and length (plain Java, testable off the phone). */
final class Match {
    static final int NOT_VOICE = -2, UNKNOWN = -1;
    private static final Pattern LENGTH = Pattern.compile("\\((?:(\\d+):)?(\\d{1,2}):(\\d{2})\\)");

    /** Length in seconds written in the notification, UNKNOWN if missing, NOT_VOICE if it is not a voice message. */
    static int seconds(String text) {
        if (!text.contains("\uD83C\uDFA4")) return NOT_VOICE;
        Matcher m = LENGTH.matcher(text);
        if (!m.find()) return UNKNOWN;
        int hours = m.group(1) == null ? 0 : Integer.parseInt(m.group(1));
        return hours * 3600 + Integer.parseInt(m.group(2)) * 60 + Integer.parseInt(m.group(3));
    }

    /** Whether a file saved at this time can be the one of the message. */
    static boolean near(long message, long file, int seconds) {
        return file >= message - 5_000 && file <= message + (seconds == UNKNOWN ? 60_000 : 600_000);
    }

    /** Index of the only file with the right length; -1 if there is none or any doubt. */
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

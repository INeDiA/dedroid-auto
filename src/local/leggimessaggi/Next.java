package local.leggimessaggi;

import java.util.*;

/** Chooses the next conversation (plain Java, testable off the phone). */
final class Next {
    /** The first one to hear after the current one, wrapping to the top; null if there are none. */
    static String after(List<String> order, Set<String> unheard, String current, Set<String> skip) {
        int start = order.indexOf(current) + 1;
        for (int i = 0; i < order.size(); i++) {
            String id = order.get((start + i) % order.size());
            if (unheard.contains(id) && !id.equals(current) && !skip.contains(id)) return id;
        }
        return null;
    }
}

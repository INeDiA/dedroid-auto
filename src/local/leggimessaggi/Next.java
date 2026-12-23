package local.leggimessaggi;

import java.util.*;

/** Sceglie la conversazione successiva (Java puro, provabile fuori dal telefono). */
final class Next {
    /** La prima da ascoltare dopo quella corrente, ricominciando dall'alto; null se non ce ne sono. */
    static String after(List<String> order, Set<String> unheard, String current, Set<String> skip) {
        int start = order.indexOf(current) + 1;
        for (int i = 0; i < order.size(); i++) {
            String id = order.get((start + i) % order.size());
            if (unheard.contains(id) && !id.equals(current) && !skip.contains(id)) return id;
        }
        return null;
    }
}

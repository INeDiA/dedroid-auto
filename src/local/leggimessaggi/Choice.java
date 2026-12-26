package local.leggimessaggi;

import java.util.*;
import java.util.function.Predicate;

/** Sceglie quali messaggi leggere di una conversazione (Java puro, provabile fuori dal telefono). */
final class Choice {
    /** Mai più di dieci, per non parlare troppo a lungo. */
    static final int MAX_NEW = 10;
    static final int REPEAT = 3;

    /** I messaggi non ascoltati; se sono già stati ascoltati tutti, gli ultimi tre. */
    static <T> List<T> of(List<T> chat, Predicate<T> heard) {
        List<T> fresh = new ArrayList<>(chat);
        fresh.removeIf(heard);
        return fresh.isEmpty() ? last(chat, REPEAT) : last(fresh, MAX_NEW);
    }

    private static <T> List<T> last(List<T> list, int n) {
        return list.subList(Math.max(0, list.size() - n), list.size());
    }
}

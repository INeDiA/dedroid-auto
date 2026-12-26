package local.leggimessaggi;

import java.util.*;
import java.util.function.Predicate;

/** Chooses which messages of a conversation to read (plain Java, testable off the phone). */
final class Choice {
    /** Never more than ten, to avoid talking for too long. */
    static final int MAX_NEW = 10;
    static final int REPEAT = 3;

    /** The messages not heard yet; if all have been heard, the last three. */
    static <T> List<T> of(List<T> chat, Predicate<T> heard) {
        List<T> fresh = new ArrayList<>(chat);
        fresh.removeIf(heard);
        return fresh.isEmpty() ? last(chat, REPEAT) : last(fresh, MAX_NEW);
    }

    private static <T> List<T> last(List<T> list, int n) {
        return list.subList(Math.max(0, list.size() - n), list.size());
    }
}

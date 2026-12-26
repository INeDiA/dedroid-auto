package local.leggimessaggi;

import java.util.*;
import java.util.stream.*;

/** Prove con il solo Java: vedi test.sh. */
final class ChoiceTest {
    public static void main(String[] args) {
        check("solo i nuovi", List.of(4, 5), Choice.of(numbers(5), n -> n <= 3));
        check("un nuovo tra gli ascoltati", List.of(2), Choice.of(numbers(5), n -> n != 2));
        check("tutti ascoltati: ultimi tre", List.of(3, 4, 5), Choice.of(numbers(5), n -> true));
        check("ascoltati, meno di tre", List.of(1, 2), Choice.of(numbers(2), n -> true));
        check("al massimo dieci nuovi", numbers(12).subList(2, 12), Choice.of(numbers(12), n -> false));
        System.out.println("Prove superate");
    }

    private static List<Integer> numbers(int n) {
        return IntStream.rangeClosed(1, n).boxed().collect(Collectors.toList());
    }

    private static void check(String name, Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError(name + ": atteso " + expected + ", ottenuto " + actual);
    }
}

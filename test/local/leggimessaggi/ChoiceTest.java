package local.leggimessaggi;

import java.util.*;
import java.util.stream.*;

/** Tests that need only Java: see test.sh. */
final class ChoiceTest {
    public static void main(String[] args) {
        check("only the new ones", List.of(4, 5), Choice.of(numbers(5), n -> n <= 3));
        check("one new among the heard ones", List.of(2), Choice.of(numbers(5), n -> n != 2));
        check("all heard: last three", List.of(3, 4, 5), Choice.of(numbers(5), n -> true));
        check("heard, fewer than three", List.of(1, 2), Choice.of(numbers(2), n -> true));
        check("ten new at most", numbers(12).subList(2, 12), Choice.of(numbers(12), n -> false));
        System.out.println("Tests passed");
    }

    private static List<Integer> numbers(int n) {
        return IntStream.rangeClosed(1, n).boxed().collect(Collectors.toList());
    }

    private static void check(String name, Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError(name + ": expected " + expected + ", got " + actual);
    }
}

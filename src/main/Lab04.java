package main;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class Lab04 {

    /** среднее значение списка целых чисел */
    public static OptionalDouble average(List<Integer> ints) {
        return ints.stream().mapToInt(Integer::intValue).average();
    }

    /** все строки -> верхний регистр + префикс "_new_" */
    public static List<String> upperWithPrefix(List<String> src) {
        return src.stream()
            .map(s -> "_new_" + s.toUpperCase(Locale.ROOT))
            .collect(Collectors.toList());
    }

    /** квадраты элементов, встречающихся ровно один раз */
    public static List<Integer> squaresOfUniques(List<Integer> ints) {
        return ints.stream()
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
            .entrySet().stream()
            .filter(e -> e.getValue() == 1)
            .map(e -> e.getKey() * e.getKey())
            .collect(Collectors.toList());
    }

    /** последний элемент коллекции или исключение, если пуста */
    public static <T> T lastOrThrow(Collection<T> coll) {
        return coll.stream()
            .reduce((_, b) -> b)
            .orElseThrow(NoSuchElementException::new);
    }

    /** сумма чётных чисел массива (или 0, если их нет) */
    public static int sumEven(int[] arr) {
        return Arrays.stream(arr).filter(n -> n % 2 == 0).sum();
    }

    /** строки -> Map: первый символ — ключ, остаток — значение (последний выигрывает при коллизии ключей) */
    public static Map<Character, String> toMapByFirstChar(List<String> src) {
        return src.stream()
            .map(s -> {
                if (s == null || s.isEmpty())
                    throw new IllegalArgumentException("Строка пуста");
                return Map.entry(s.charAt(0), s.substring(1));
            })
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                Map.Entry::getValue,
                (_, newVal) -> newVal,      // при одинаковом ключе берём последний
                LinkedHashMap::new          // сохраняем порядок
            ));
    }

    public static void main(String[] args) {
        System.out.println(average(List.of(1, 2, 3)).orElse(Double.NaN));              // 2.0
        System.out.println(upperWithPrefix(List.of("ab", "cd")));                      // [_new_AB, _new_CD]
        System.out.println(squaresOfUniques(List.of(1, 2, 2, 3, 4, 4)));               // [1, 9]
        System.out.println(lastOrThrow(List.of(10, 20, 30)));                          // 30
        System.out.println(sumEven(new int[]{1, 2, 3, 4, 5}));                         // 6
        System.out.println(toMapByFirstChar(List.of("abc", "x", "aZZ")));              // {a=ZZ, x=}
    }
}

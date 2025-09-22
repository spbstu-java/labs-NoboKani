package main;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Пользовательские исключения */
class InvalidFileFormatException extends Exception {
    public InvalidFileFormatException(String message) { super(message); }
}
class FileReadException extends Exception {
    public FileReadException(String message, Throwable cause) { super(message, cause); }
}

/** Префиксное дерево для фраз (по словам) */
final class PhraseTrie {
    static final class Node {
        Map<String, Node> next = new HashMap<>();
        String translation; // если узел завершает фразу
    }
    private final Node root = new Node();

    public void add(String phrase, String translation) {
        String[] words = splitWords(phrase);
        Node cur = root;
        for (String w : words) cur = cur.next.computeIfAbsent(w.toLowerCase(Locale.ROOT), k -> new Node());
        cur.translation = translation;
    }

    /** Ищет максимальную по длине (в словах) фразу, начинающуюся в позиции tokenStart */
    public MatchResult longestMatch(List<Token> tokens, int tokenStart) {
        Node cur = root;
        int bestEnd = -1;
        String bestTrans = null;

        int wIdx = nextWordIdx(tokens, tokenStart);
        if (wIdx < 0) return null;

        // первое слово уже нашли
        for (Node n = cur.next.get(tokens.get(wIdx).norm()); n != null; ) {
            cur = n;
            if (cur.translation != null) { bestEnd = wIdx; bestTrans = cur.translation; }

            // найти следующее слово, но между текущим и следующим допускаем только пробел(ы)
            int i = wIdx + 1;
            boolean onlySpaces = true;
            while (i < tokens.size() && !tokens.get(i).isWord) {
                if (!tokens.get(i).isSpace()) { onlySpaces = false; break; }
                i++;
            }
            if (!onlySpaces || i >= tokens.size()) break;

            wIdx = i;
            n = cur.next.get(tokens.get(wIdx).norm());
        }
        return (bestEnd >= 0) ? new MatchResult(bestEnd, bestTrans) : null;
    }

    private static int nextWordIdx(List<Token> tokens, int from) {
        for (int i = from; i < tokens.size(); i++) if (tokens.get(i).isWord) return i;
        return -1;
    }
    private static String[] splitWords(String s) {
        return Arrays.stream(s.trim().split("\\s+")).filter(x -> !x.isEmpty()).toArray(String[]::new);
    }

    static final class MatchResult {
        final int endWordTokenIndex;
        final String translation;
        MatchResult(int endWordTokenIndex, String translation) {
            this.endWordTokenIndex = endWordTokenIndex;
            this.translation = translation;
        }
    }
}

/** Токен текста: слово / разделитель / пунктуация (разделитель) */
final class Token {
    final String text;
    final boolean isWord;
    Token(String text, boolean isWord) { this.text = text; this.isWord = isWord; }
    String norm() { return text.toLowerCase(Locale.ROOT); }
    boolean isSpace() { return !isWord && Character.isWhitespace(text.codePointAt(0)); }
}

/** Словарь + загрузка из файла "левая | правая" */
final class Dictionary {
    private final PhraseTrie trie = new PhraseTrie();

    public static Dictionary load(Path path) throws InvalidFileFormatException, FileReadException {
        Dictionary d = new Dictionary();
        try (BufferedReader br = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            int ln = 0;
            while ((line = br.readLine()) != null) {
                ln++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue; // поддержим дополнительно комментарии
                int bar = trimmed.indexOf('|');
                if (bar < 0 || trimmed.indexOf('|', bar + 1) >= 0)
                    throw new InvalidFileFormatException("Строка " + ln + ": ожидается ровно один разделитель '|'");

                String left = trimmed.substring(0, bar).trim();
                String right = trimmed.substring(bar + 1).trim();
                if (left.isEmpty() || right.isEmpty())
                    throw new InvalidFileFormatException("Строка " + ln + ": пустая левая или правая часть");

                d.trie.add(left, right);
            }
        } catch (NoSuchFileException | AccessDeniedException e) {
            throw new FileReadException("Ошибка доступа к файлу: " + path, e);
        } catch (IOException e) {
            throw new FileReadException("Ошибка чтения файла: " + path, e);
        }
        return d;
    }

    public String translateLine(String input) {
        List<Token> tokens = tokenize(input);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < tokens.size(); ) {
            Token tok = tokens.get(i);
            if (!tok.isWord) { // пробелы/знаки — выводим как есть
                out.append(tok.text);
                i++;
                continue;
            }
            // пробуем найти самое длинное совпадение с текущего слова
            PhraseTrie.MatchResult mr = trie.longestMatch(tokens, i);
            if (mr != null) {
                out.append(mr.translation);
                i = mr.endWordTokenIndex + 1; // перескакиваем за последнее слово совпадения
            } else {
                out.append(tok.text); // слова нет в словаре — вывести без перевода
                i++;
            }
        }
        return out.toString();
    }

    /** Разбивает на: [слово] | [не-слово, включая пробелы/пунктуацию] */
    private static List<Token> tokenize(String s) {
        Pattern p = Pattern.compile("([\\p{L}\\p{Nd}]+)|([^\\p{L}\\p{Nd}])"); // слово ИЛИ одиночный не-символ слова
        Matcher m = p.matcher(s);
        List<Token> res = new ArrayList<>();
        int pos = 0;
        while (m.find()) {
            if (m.start() > pos) {
                String gap = s.substring(pos, m.start());
                for (char c : gap.toCharArray()) res.add(new Token(String.valueOf(c), false));
            }
            String word = m.group(1);
            String non = m.group(2);
            if (word != null) res.add(new Token(word, true));
            else res.add(new Token(non, false));
            pos = m.end();
        }
        if (pos < s.length()) {
            String tail = s.substring(pos);
            for (char c : tail.toCharArray()) res.add(new Token(String.valueOf(c), false));
        }
        return res;
    }
}

public class Lab03 {
    public static void main(String[] args) {
        try {
            Path dictPath = (args.length > 0)
                    ? Paths.get(args[0])
                    : askPathFromConsole();

            Dictionary dict = Dictionary.load(dictPath);
            System.out.println("Словарь загружен из: " + dictPath.toAbsolutePath());
            System.out.println("Введите текст для перевода (пустая строка — выход):");

            try (BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
                while (true) {
                    String line = in.readLine();
                    if (line == null || line.isEmpty()) break;
                    String translated = dict.translateLine(line);
                    System.out.println(translated);
                }
            }
            System.out.println("Готово.");
        } catch (InvalidFileFormatException e) {
            System.err.println("Ошибка формата словаря: " + e.getMessage());
        } catch (FileReadException e) {
            System.err.println("Ошибка чтения файла: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Неожиданная ошибка: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static Path askPathFromConsole() throws IOException {
        System.out.print("Путь к словарю: ");
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        return Paths.get(br.readLine().trim());
    }
}

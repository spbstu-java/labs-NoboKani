package main;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class Lab03Test {

    @TempDir Path temp;

    private Path writeDict(List<String> lines) throws IOException {
        Path p = temp.resolve("dict.txt");
        Files.write(p, lines, StandardCharsets.UTF_8);
        return p;
    }

    @Test
    void loadsDictionary_ok() throws Exception {
        Path dict = writeDict(List.of(
            "# comment",
            "look | смотреть",
            "look forward | ожидать",
            "dog | собака"
        ));
        Dictionary d = Dictionary.load(dict);
        assertNotNull(d);
    }

    @Test
    void invalidFormat_missingBar() throws Exception {
        Path dict = writeDict(List.of("bad line without bar"));
        InvalidFileFormatException ex = assertThrows(InvalidFileFormatException.class,
            () -> Dictionary.load(dict));
        assertTrue(ex.getMessage().contains("ожидается ровно один разделитель"));
    }

    @Test
    void fileReadErrors() {
        Path notExists = temp.resolve("nope.txt");
        assertThrows(FileReadException.class, () -> Dictionary.load(notExists));
    }

    @Test
    void translation_caseInsensitive_andLongestPhrase() throws Exception {
        Path dict = writeDict(List.of(
            "look | смотреть",
            "look forward | ожидать",
            "window | окно"
        ));
        Dictionary d = Dictionary.load(dict);

        String src = "Dog LOOK to the window, dog look forward";
        String got = d.translateLine(src);
        // правило: регистр игнорится, берём самую длинную левую часть
        assertEquals("Dog смотреть to the окно, dog ожидать", got);
    }

    @Test
    void noMatch_keepsOriginalWord() throws Exception {
        Path dict = writeDict(List.of(
            "cat | кот"
        ));
        Dictionary d = Dictionary.load(dict);
        assertEquals("dog run", d.translateLine("dog run"));
    }

    @Test
    void doNotMatchAcrossPunctuation_afterFix() throws Exception {
        Path dict = writeDict(List.of(
            "look forward | ожидать"
        ));
        Dictionary d = Dictionary.load(dict);

        // между словами стоит запятая — не должно матчиться как фраза
        assertEquals("look, forward", d.translateLine("look, forward"));

        // со space — должно матчиться
        assertEquals("ожидать", d.translateLine("look forward"));
    }

    @Test
    void preservesSpacesAndPunctuation() throws Exception {
        Path dict = writeDict(List.of("hello | привет"));
        Dictionary d = Dictionary.load(dict);
        assertEquals("привет,  world!", d.translateLine("hello,  world!"));
    }
}

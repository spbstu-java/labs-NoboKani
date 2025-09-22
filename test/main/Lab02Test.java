package main;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@Retention(RetentionPolicy.RUNTIME)
@interface Repeat { int value(); }

// ===== Вспомогательный сервис для детерминированных проверок =====
class CountingService {
    int pubCount = 0;
    int protCount = 0;
    int privCount = 0;
    int varArgCount = 0;

    // даже если public аннотирован — инвокер должен игнорить
    @Repeat(5)
    public void pubMethod(String s, int n) {
        pubCount += 1;
    }

    @Repeat(3)
    protected int protMethod(double x) {
        protCount += 1;
        return (int) Math.round(x);
    }

    @Repeat(2)
    private void privMethod(Boolean b) {
        privCount += 1;
    }

    @Repeat(4)
    protected void varargMethod(char c, int... ns) {
        varArgCount += 1;
    }
}

public class Lab02Test {

    private final PrintStream stdOut = System.out;
    private ByteArrayOutputStream out;

    @BeforeEach
    void setUpStreams() {
        out = new ByteArrayOutputStream();
        System.setOut(new PrintStream(out));
    }

    @AfterEach
    void restoreStreams() {
        System.setOut(stdOut);
    }

    @Test
    void invokesOnlyProtectedAndPrivate_withExactRepeatCounts() {
        CountingService svc = new CountingService();
        ReflectiveInvoker.invokeAnnotatedNonPublic(svc);

        // вызов public-метода, но его инвокер вызывать не должен
        assertEquals(0, svc.pubCount, "Public method must NOT be invoked");

        // вызов protected/private/varargs — должны ровно по аннотации
        assertEquals(3, svc.protCount, "Protected must be invoked 3 times");
        assertEquals(2, svc.privCount, "Private must be invoked 2 times");
        assertEquals(4, svc.varArgCount, "Varargs protected must be invoked 4 times");
    }

    @Test
    void varargsArePassedSafely_evenWithDefaultArgs() {
        CountingService svc = new CountingService();
        assertDoesNotThrow(() -> ReflectiveInvoker.invokeAnnotatedNonPublic(svc),
            "Varargs invocation should not throw");
        assertEquals(4, svc.varArgCount);
    }

    @Test
    void originalExampleService_printsExpectedNumberOfCalls() {
        ExampleService svc = new ExampleService();

        ReflectiveInvoker.invokeAnnotatedNonPublic(svc);
        String log = out.toString();

        // Проверяем по маркерам из вывода ExampleService
        assertEquals(3, countLinesStartingWith(log, "protected compute("),
            "compute must be called 3 times");
        assertEquals(2, countLinesStartingWith(log, "protected shout: "),
            "shout must be called 2 times");
        assertEquals(2, countLinesStartingWith(log, "private secret: "),
            "secret must be called 2 times");
        assertEquals(4, countLinesStartingWith(log, "private cfg: "),
            "cfg must be called 4 times");

        // А вот public не должны появляться
        assertEquals(0, countLinesStartingWith(log, "public announce: "),
            "public announce must NOT be called");
        assertEquals(0, countLinesStartingWith(log, "public add -> "),
            "public add must NOT be called");
        assertEquals(0, countLinesStartingWith(log, "public join -> "),
            "public join must NOT be called");
    }

    private static int countLinesStartingWith(String text, String prefix) {
        Pattern p = Pattern.compile("(?m)^" + Pattern.quote(prefix));
        Matcher m = p.matcher(text);
        int count = 0;
        while (m.find()) count++;
        return count;
    }
}

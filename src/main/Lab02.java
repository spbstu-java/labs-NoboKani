package main;

import java.lang.annotation.*;
import java.lang.reflect.*;
import java.util.Arrays;
import java.util.Comparator;

// 1) Аннотация с целочисленным параметром
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface Repeat {
    int value(); // сколько раз вызвать
}

// 2) Класс с public/protected/private методами
enum Mode { EASY, HARD }

class ExampleService {
    // public (не будут вызваны инвокером) ---
    public void announce(String msg) {
        System.out.println("public announce: " + msg);
    }
    public int add(int a, int b) {
        int r = a + b;
        System.out.println("public add -> " + r);
        return r;
    }
    public String join(String a, String b, String c) {
        String r = String.join("-", a, b, c);
        System.out.println("public join -> " + r);
        return r;
    }

    // protected (будут вызваны, т.к. аннотированы) ---
    @Repeat(3)
    protected int compute(double x, int... ns) {
        int sum = Arrays.stream(ns).sum();
        int r = (int)Math.round(x) + sum;
        System.out.println("protected compute(x, ns...) -> " + r);
        return r;
    }

    @Repeat(2)
    protected void shout(char c, int n) {
        System.out.println("protected shout: " + String.valueOf(c).repeat(Math.max(0, n)));
    }

    // private (будут вызваны, т.к. аннотированы) ---
    @Repeat(2)
    private void secret(int a, String s) {
        System.out.println("private secret: a=" + a + ", s=" + s);
    }

    @Repeat(4)
    private String cfg(Boolean flag, Mode mode) {
        String r = "private cfg: flag=" + flag + ", mode=" + mode;
        System.out.println(r);
        return r;
    }
}

// 3) Инвокер: вызывает все аннотированные non-public методы
final class ReflectiveInvoker {
    public static void invokeAnnotatedNonPublic(Object target) {
        Class<?> c = target.getClass();
        Method[] methods = c.getDeclaredMethods();
        Arrays.sort(methods, Comparator.comparing(Method::getName));
        for (Method m : methods) {
            Repeat rep = m.getAnnotation(Repeat.class);
            if (rep == null) continue;

            int mod = m.getModifiers();
            boolean isProtectedOrPrivate = Modifier.isProtected(mod) || Modifier.isPrivate(mod);
            if (!isProtectedOrPrivate) continue; // вызываем только protected/private

            Object[] args = buildArgs(m.getParameterTypes(), m.isVarArgs());
            m.setAccessible(true);
            for (int i = 1; i <= rep.value(); i++) {
                try {
                    Object result = m.invoke(target, args);
                    System.out.printf("> invoked %s #%d, result=%s%n", m.getName(), i, result);
                } catch (InvocationTargetException e) {
                    System.out.printf("x exception in %s: %s%n", m.getName(), e.getTargetException());
                } catch (Exception e) {
                    System.out.printf("x reflection error in %s: %s%n", m.getName(), e);
                }
            }
        }
    }

    // Генерация универсальных «дефолтных» аргументов под любой список параметров
    private static Object[] buildArgs(Class<?>[] types, boolean varArgs) {
        Object[] args = new Object[types.length];
        for (int i = 0; i < types.length; i++) {
            Class<?> t = types[i];
            if (varArgs && i == types.length - 1 && t.isArray()) {
                // для varargs передаём пустой массив нужного типа
                args[i] = Array.newInstance(t.getComponentType(), 0);
            } else {
                args[i] = defaultValue(t);
            }
        }
        return args;
    }

    private static Object defaultValue(Class<?> t) {
        if (t.isPrimitive()) {
            if (t == boolean.class) return false;
            if (t == byte.class)    return (byte) 0;
            if (t == short.class)   return (short) 0;
            if (t == int.class)     return 0;
            if (t == long.class)    return 0L;
            if (t == float.class)   return 0f;
            if (t == double.class)  return 0d;
            if (t == char.class)    return '\0';
        }
        if (t.isArray()) {
            return Array.newInstance(t.getComponentType(), 0);
        }
        if (t.isEnum()) {
            Object[] cs = t.getEnumConstants();
            return (cs != null && cs.length > 0) ? cs[0] : null;
        }
        // Для любых ссылочных типов — null
        return null;
    }
}

public class Lab02 {
    public static void main(String[] args) {
        ExampleService svc = new ExampleService();

        System.out.println("== ВЫЗОВ ТОЛЬКО protected/private С АННОТАЦИЕЙ ==");
        ReflectiveInvoker.invokeAnnotatedNonPublic(svc);

        System.out.println("\n== ПУБЛИЧНЫЕ (для сравнения, их инвокер не трогает) ==");
        svc.announce("hello");
        svc.add(2, 3);
        svc.join("a", "b", "c");
    }
}

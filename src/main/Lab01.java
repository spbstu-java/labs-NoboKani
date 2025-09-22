package main;

import java.util.Scanner;

public class Lab01 {

    static final class Point {
        final double x, y;

        Point(double x, double y) {
            this.x = x; this.y = y;
        }

        double distanceTo(Point other) {
            return Math.hypot(other.x - x, other.y - y);
        }

        @Override public String toString() {
            return "(" + x + ", " + y + ")";
        }
    }

    interface MovementStrategy {
        String name();
        double speedMps();

        default double estimateTimeSeconds(Point from, Point to) {
            double distance = from.distanceTo(to);
            return distance / speedMps();
        }

        default void move(Point from, Point to) {
            double distance = from.distanceTo(to);
            double timeSec = estimateTimeSeconds(from, to);
            System.out.printf("%s: %s -> %s | дистанция %.2f | время ~%.1f с%n",
                    name(), from, to, distance, timeSec);
        }
    }

    static final class WalkStrategy implements MovementStrategy {
        public String name() { return "Иду пешком"; }
        public double speedMps() { return 1.4; }
    }

    static final class HorseStrategy implements MovementStrategy {
        public String name() { return "Еду на лошади"; }
        public double speedMps() { return 8.0; }
    }

    static final class FlyStrategy implements MovementStrategy {
        public String name() { return "Лечу"; }
        public double speedMps() { return 25.0; }
    }

    static final class Hero {
        private MovementStrategy strategy;
        private Point position;

        public Hero(Point start, MovementStrategy strategy) {
            this.position = start;
            this.strategy = strategy;
        }

        public void setStrategy(MovementStrategy strategy) {
            this.strategy = strategy;
            System.out.println("Теперь стратегия: " + strategy.name());
        }

        public void moveTo(Point to) {
            strategy.move(position, to);
            position = to;
        }

        public Point getPosition() { return position; }
        public String getStrategyName() { return strategy.name(); }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Hero hero = new Hero(new Point(0, 0), new WalkStrategy());

        System.out.println("== Демонстрация паттерна Strategy ==");
        System.out.println("Команды: 1 — пешком, 2 — лошадь, 3 — лететь, q — выход.");
        System.out.println("После выбора стратегии введите координаты цели: x y (например: 10 5).");

        while (true) {
            System.out.printf("%nТочка героя: %s | Текущая стратегия: %s%n",
                    hero.getPosition(), hero.getStrategyName());

            System.out.print("Стратегия [1/2/3 или Enter — без изменений, q — выход]: ");
            String s = sc.nextLine().trim();

            if (s.equalsIgnoreCase("q"))
                break;
            if (s.equals("1"))
                hero.setStrategy(new WalkStrategy());
            else if (s.equals("2"))
                hero.setStrategy(new HorseStrategy());
            else if (s.equals("3"))
                hero.setStrategy(new FlyStrategy());
            else if (!s.isEmpty())
                System.out.println("Неизвестная команда — оставляю стратегию без изменений.");

            System.out.print("Куда идти? Введите x y (Enter — выход): ");
            String line = sc.nextLine().trim();
            if (line.isEmpty())
                break;

            String[] parts = line.split("\\s+");
            if (parts.length != 2) {
                System.out.println("Нужно два числа: x y. Попробуйте ещё раз.");
                continue;
            }

            try {
                double x = Double.parseDouble(parts[0]);
                double y = Double.parseDouble(parts[1]);
                hero.moveTo(new Point(x, y));
            } catch (NumberFormatException e) {
                System.out.println("Неверный формат координат. Попробуйте ещё раз.");
            }
        }

        System.out.println("Заканчиваем");
    }
}

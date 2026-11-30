import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ShiftPlanFixed {

    static final double MAX_HOURS_PER_SHIFT = 10.0;
    static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public static void main(String[] args) {
        List<Brigade> brigades = new ArrayList<>(List.of(
                new Brigade("Иванов", 11.0, true),
                new Brigade("Петров", 0.0, true),
                new Brigade("Сидоров", 4.5, false),
                new Brigade("Козлов", 8.0, true)
        ));

        String plan = buildShiftPlan(brigades, 2, LocalDate.of(2026, 11, 30), Path.of("наряд.txt"));
        check("состав наряда при need=2", "Петров; Козлов; ".equals(plan));
        check("Иванов отфильтрован (часы > 10)", !plan.contains("Иванов"));
        check("Сидоров отфильтрован (не admitted)", !plan.contains("Сидоров"));
        check("need > оставшихся → IllegalArgumentException",
                throwsIAE(() -> buildShiftPlan(new ArrayList<>(brigades), 99,
                        LocalDate.now(), Path.of("x.txt"))));
        check("need < 0 → IllegalArgumentException",
                throwsIAE(() -> buildShiftPlan(new ArrayList<>(brigades), -1,
                        LocalDate.now(), Path.of("x.txt"))));
        check("Brigade с отрицательными часами → IllegalArgumentException",
                throwsIAE(() -> new Brigade("Тест", -1.0, true)));

        System.out.println("Все проверки пройдены.");
    }

    static List<Brigade> filterBrigades(List<Brigade> src) {
        List<Brigade> out = new ArrayList<>();
        for (Brigade b : src) {
            if (b.hoursPerShift() <= MAX_HOURS_PER_SHIFT && b.admitted()) {
                out.add(b);
            }
        }
        return out;
    }

    static String buildShiftPlan(List<Brigade> src, int need, LocalDate date, Path file) {
        if (need < 0) {
            throw new IllegalArgumentException("need < 0: " + need);
        }
        List<Brigade> eligible = filterBrigades(src);
        if (need > eligible.size()) {
            throw new IllegalArgumentException(
                    "нужно " + need + ", доступно " + eligible.size());
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < need; i++) {
            sb.append(eligible.get(i).lastName()).append("; ");
        }
        String result = sb.toString();

        try (Writer w = Files.newBufferedWriter(file)) {
            w.write(result);
        } catch (IOException e) {
            throw new IllegalStateException("не удалось записать наряд в " + file, e);
        }

        System.out.println("[" + DATE_FMT.format(date) + "] наряд сформирован: " + result.trim());
        return result;
    }

    static void check(String name, boolean ok) {
        System.out.println((ok ? "[OK] " : "[FAIL] ") + name);
        if (!ok) {
            throw new AssertionError(name);
        }
    }

    static boolean throwsIAE(Runnable r) {
        try {
            r.run();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }
}

record Brigade(String lastName, double hoursPerShift, boolean admitted) {
    Brigade {
        if (lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("lastName пуст");
        }
        if (hoursPerShift < 0) {
            throw new IllegalArgumentException("hoursPerShift < 0: " + hoursPerShift);
        }
    }
}

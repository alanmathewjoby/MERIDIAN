
import java.util.*;

public final class Main {
    public static void main(String[] args) {
        var problem = Model.sample();
        var result = Scheduler.generate(problem);

        if (result.isEmpty()) {
            System.err.println("No feasible timetable found.");
            System.exit(1);
        }

        var schedule = result.orElseThrow();
        var errors = Validator.validate(problem, schedule);

        if (!errors.isEmpty()) {
            System.err.println("INVALID: " + errors);
            System.exit(1);
        }

        // Display timetable class-wise
        for (var cls : problem.classes()) {
            System.out.printf("%n%-8s | %-8s | %-8s | %-8s%n",
                    cls.id(), "P1", "P2", "P3");
            System.out.println("-------------------------------------------");

            for (String day : problem.days()) {
                System.out.printf("%-8s",
                        day.substring(0, 3).toUpperCase());

                for (int p = 1; p <= problem.periodsPerDay(); p++) {
                    int period = p;

                    var session = schedule.stream()
                            .filter(s -> s.classId().equals(cls.id())
                                    && s.day().equals(day)
                                    && s.period() == period)
                            .findFirst()
                            .orElseThrow();

                    System.out.printf(" | %-8s", session.subjectId());
                }
                System.out.println();
            }
        }

        System.out.println("\nPASS: " + schedule.size()
                + " sessions; no hard-constraint violations.");
    }
}

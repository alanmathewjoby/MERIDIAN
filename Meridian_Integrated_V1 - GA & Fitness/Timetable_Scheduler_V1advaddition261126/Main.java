import java.util.*;

public final class Main {
    public static void main(String[] args) {
        boolean useGa = args.length > 0 && args[0].equalsIgnoreCase("ga");

        var problem = Model.sample();
        var weights = Fitness.Weights.defaults();

        Optional<List<Model.Session>> result = useGa
                ? new GeneticScheduler(problem, weights, GeneticScheduler.Config.defaults()).run()
                : Scheduler.generate(problem);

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

        System.out.println("Solver: " + (useGa ? "genetic" : "backtracking"));

        for (var cls : problem.classes()) {
            System.out.printf("%n%-8s | %-8s | %-8s | %-8s%n", cls.id(), "P1", "P2", "P3");
            System.out.println("-------------------------------------------");

            for (String day : problem.days()) {
                System.out.printf("%-8s", day.substring(0, 3).toUpperCase());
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

        var fit = Fitness.evaluate(problem, schedule, weights);
        var cov = fit.coverage();
        System.out.println("\n--- Fitness breakdown ---");
        System.out.printf("Total cost           : %.1f  (fitness %.5f)%n", fit.cost(), fit.fitness());
        System.out.println("Hard errors          : " + fit.hardErrors());
        System.out.println("Period inconsistency : " + fit.inconsistency());
        System.out.println("PhD late sessions    : " + fit.phdLate());
        System.out.println("Uncovered sessions   : " + cov.uncovered());
        System.out.println("Seniority cost       : " + cov.seniorityCost());
        System.out.println("Over weekly cap      : " + cov.overCap());
        System.out.println("Cover imbalance      : " + cov.imbalance());
        System.out.println("Cover load           : " + new TreeMap<>(cov.coverLoad()));

        System.out.println("\nPASS: " + schedule.size() + " sessions; no hard-constraint violations.");
    }
}

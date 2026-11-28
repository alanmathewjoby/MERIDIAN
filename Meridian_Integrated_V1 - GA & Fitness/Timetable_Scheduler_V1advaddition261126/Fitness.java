import java.util.*;

public final class Fitness {
    private Fitness() {}

    public record Weights(double hard, double periodInconsistency, double phdLate,
                          double uncovered, double seniority, double overCap, double imbalance) {
        public static Weights defaults() { return new Weights(1000, 5, 3, 10, 1, 4, 2); }
    }

    public record Result(double cost, int hardErrors, int inconsistency, int phdLate,
                         CoverageAnalyzer.Report coverage) {
        public double fitness() { return 1.0 / (1.0 + cost); }
    }

    public static Result evaluate(Model.Problem p, List<Model.Session> schedule, Weights w) {
        int hard = Validator.validate(p, schedule).size();

        Map<String, Set<Integer>> periodsUsed = new HashMap<>();
        for (var s : schedule)
            periodsUsed.computeIfAbsent(s.classId() + "|" + s.subjectId(), k -> new HashSet<>()).add(s.period());
        int inconsistency = periodsUsed.values().stream().mapToInt(set -> set.size() - 1).sum();

        Set<String> phd = new HashSet<>();
        for (var t : p.teachers()) if (t.hasPhd()) phd.add(t.id());
        int phdLate = (int) schedule.stream()
                .filter(s -> phd.contains(s.teacherId()) && s.period() == p.periodsPerDay())
                .count();

        var cov = CoverageAnalyzer.analyze(p, schedule);

        double cost = hard * w.hard()
                    + inconsistency * w.periodInconsistency()
                    + phdLate * w.phdLate()
                    + cov.uncovered() * w.uncovered()
                    + cov.seniorityCost() * w.seniority()
                    + cov.overCap() * w.overCap()
                    + cov.imbalance() * w.imbalance();
        return new Result(cost, hard, inconsistency, phdLate, cov);
    }
}

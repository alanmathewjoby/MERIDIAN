import java.util.*;

public final class CoverageAnalyzer {
    private CoverageAnalyzer() {}

    public record Report(int uncovered, int seniorityCost, int overCap, int imbalance,
                         Map<String, Integer> coverLoad) {}

    public static Report analyze(Model.Problem p, List<Model.Session> schedule) {
        var profiles = p.profiles();
        Set<String> busy = new HashSet<>();
        Set<String> teachers = new TreeSet<>();
        for (var s : schedule) {
            busy.add(s.teacherId() + "|" + s.day() + "|" + s.period());
            teachers.add(s.teacherId());
        }

        Map<String, Integer> load = new HashMap<>();
        Map<String, Integer> ledger = new HashMap<>();   // "coverer>absent" -> times
        int uncovered = 0, seniorityCost = 0;

        for (String absent : teachers) for (String day : p.days())
            for (var s : schedule) {
                if (!s.teacherId().equals(absent) || !s.day().equals(day)) continue;
                String slot = day + "|" + s.period();
                var pick = profiles.values().stream()
                    .filter(c -> !c.id().equals(absent))
                    .filter(c -> c.subjects().contains(s.subjectId()))
                    .filter(c -> !busy.contains(c.id() + "|" + slot))
                    .filter(c -> !c.unavailable().contains(slot))
                    .min(Comparator.<Model.TeacherProfile>comparingInt(
                            c -> c.seniority() * 10 + load.getOrDefault(c.id(), 0))
                        .thenComparing(Model.TeacherProfile::id));
                if (pick.isEmpty()) { uncovered++; continue; }
                var chosen = pick.get();
                load.merge(chosen.id(), 1, Integer::sum);
                ledger.merge(chosen.id() + ">" + absent, 1, Integer::sum);
                seniorityCost += chosen.seniority();
            }

        int overCap = 0;
        for (var e : load.entrySet())
            overCap += Math.max(0, e.getValue() - profiles.get(e.getKey()).maxCoverPerWeek());

        int imbalance = 0;                               // unpaid cover debt per teacher pair
        for (var e : ledger.entrySet()) {
            String[] k = e.getKey().split(">");
            int back = ledger.getOrDefault(k[1] + ">" + k[0], 0);
            if (k[0].compareTo(k[1]) < 0) imbalance += Math.abs(e.getValue() - back);
            else if (back == 0) imbalance += e.getValue();
        }
        return new Report(uncovered, seniorityCost, overCap, imbalance, load);
    }
}

import java.util.*;

public final class GeneticScheduler {
    public record Config(int population, int generations, double mutationRate,
                         int tournament, int elites, long seed) {
        public static Config defaults() { return new Config(60, 300, 0.3, 3, 2, 42); }
    }

    // genes[class][day][period] = subjectId
    private record Individual(String[][][] genes, Fitness.Result score) {}

    private final Model.Problem p;
    private final Fitness.Weights weights;
    private final Config cfg;
    private final Random rnd;
    private final Map<String, String> teacherOf = new HashMap<>();
    private final String labRoom;
    private final int C, D;

    public GeneticScheduler(Model.Problem p, Fitness.Weights weights, Config cfg) {
        this.p = p; this.weights = weights; this.cfg = cfg;
        this.rnd = new Random(cfg.seed());
        this.C = p.classes().size();
        this.D = p.days().size();
        for (var r : p.requirements()) teacherOf.put(r.classId() + "|" + r.subjectId(), r.teacherId());
        this.labRoom = p.rooms().stream().filter(Model.Room::isLab).findFirst().orElseThrow().id();
    }

    public Optional<List<Model.Session>> run() {
        if (!Validator.validateProblem(p).isEmpty()) return Optional.empty();

        List<Individual> pop = new ArrayList<>();
        for (int i = 0; i < cfg.population(); i++) pop.add(evaluate(randomGenes()));

        for (int gen = 0; gen < cfg.generations(); gen++) {
            pop.sort(Comparator.comparingDouble(i -> i.score().cost()));
            if (gen % 25 == 0) System.out.printf("gen %3d  %s%n", gen, pop.get(0).score());
            if (pop.get(0).score().cost() == 0) break;

            List<Individual> next = new ArrayList<>(pop.subList(0, cfg.elites())); // elitism
            while (next.size() < cfg.population()) {
                var child = crossover(select(pop).genes(), select(pop).genes());
                if (rnd.nextDouble() < cfg.mutationRate()) mutate(child);
                next.add(evaluate(child));
            }
            pop = next;
        }

        pop.sort(Comparator.comparingDouble(i -> i.score().cost()));
        var best = pop.get(0);
        System.out.println("best: " + best.score());
        return best.score().hardErrors() == 0 ? Optional.of(decode(best.genes())) : Optional.empty();
    }

    // ---------- representation ----------
    private String[] dayPattern(boolean labDay) {
        var subjects = new ArrayList<>(labDay ? List.of("S1", "S2") : List.of("S1", "S2", "S3"));
        Collections.shuffle(subjects, rnd);
        if (labDay) subjects.add("LAB");           // lab is always the last period
        return subjects.toArray(new String[0]);
    }

    private String[][][] randomGenes() {
        var g = new String[C][D][];
        var labDays = new ArrayList<Integer>();
        for (int d = 0; d < D; d++) labDays.add(d);
        Collections.shuffle(labDays, rnd);         // distinct lab days (needs C <= D)
        for (int c = 0; c < C; c++)
            for (int d = 0; d < D; d++) g[c][d] = dayPattern(d == labDays.get(c));
        return g;
    }

    private List<Model.Session> decode(String[][][] g) {
        var out = new ArrayList<Model.Session>();
        for (int c = 0; c < C; c++) {
            var cls = p.classes().get(c);
            for (int d = 0; d < D; d++)
                for (int per = 0; per < g[c][d].length; per++) {
                    String subj = g[c][d][per];
                    String room = subj.equals("LAB") ? labRoom : cls.homeRoomId();
                    out.add(new Model.Session(cls.id(), p.days().get(d), per + 1, subj,
                            teacherOf.get(cls.id() + "|" + subj), room));
                }
        }
        return out;
    }

    private Individual evaluate(String[][][] g) {
        return new Individual(g, Fitness.evaluate(p, decode(g), weights));
    }

    // ---------- GA operators ----------
    private Individual select(List<Individual> pop) {          // tournament selection
        Individual best = null;
        for (int i = 0; i < cfg.tournament(); i++) {
            var cand = pop.get(rnd.nextInt(pop.size()));
            if (best == null || cand.score().cost() < best.score().cost()) best = cand;
        }
        return best;
    }

    private String[][][] crossover(String[][][] a, String[][][] b) {   // per-class: take whole class from a or b
        var child = new String[C][D][];
        for (int c = 0; c < C; c++) {
            var src = rnd.nextBoolean() ? a : b;
            for (int d = 0; d < D; d++) child[c][d] = src[c][d].clone();
        }
        return child;
    }

    private void mutate(String[][][] g) {
        int c = rnd.nextInt(C);
        if (rnd.nextInt(4) == 0) moveLab(g, c); else swapWithinDay(g, c);
    }

    private void swapWithinDay(String[][][] g, int c) {   // never moves LAB out of the last period
        String[] day = g[c][rnd.nextInt(D)];
        int n = day[day.length - 1].equals("LAB") ? day.length - 1 : day.length;
        int i = rnd.nextInt(n), j = rnd.nextInt(n);
        String t = day[i]; day[i] = day[j]; day[j] = t;
    }

    private void moveLab(String[][][] g, int c) {
        int from = -1;
        for (int d = 0; d < D; d++) if (g[c][d][g[c][d].length - 1].equals("LAB")) from = d;
        int to = rnd.nextInt(D);
        if (to == from) return;
        g[c][from] = dayPattern(false);
        g[c][to] = dayPattern(true);
    }
}

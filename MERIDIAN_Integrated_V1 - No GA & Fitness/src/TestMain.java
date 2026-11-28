import java.util.*;

public final class TestMain {
    private static int passed=0;
    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError("FAIL: " + name);
        System.out.println("PASS: " + name); passed++;
    }
    private static Model.Problem fixedProblem(Model.Problem p, List<Model.FixedSession> fixed) {
        return new Model.Problem(p.classes(), p.teachers(), p.rooms(), p.requirements(), fixed, p.days(), p.periodsPerDay());
    }
    public static void main(String[] args) {
        var p=Model.sample();
        var solution=Scheduler.generate(p);
        check(solution.isPresent(), "Generates a feasible 3x3 timetable");
        var sessions=solution.orElseThrow();
        check(sessions.size()==27, "Exactly 27 placements");
        check(Validator.validate(p,sessions).isEmpty(), "Full independent validation passes");
        var corrupted=new ArrayList<>(sessions);
        var first=corrupted.get(0);
        var other=corrupted.stream().filter(s -> !s.classId().equals(first.classId()) && s.day().equals(first.day()) && s.period()==first.period()).findFirst().orElseThrow();
        // Introduce a teacher collision without changing the occupied class/room/period.
        corrupted.set(corrupted.indexOf(other), new Model.Session(other.classId(),other.day(),other.period(),other.subjectId(),first.teacherId(),other.roomId()));
        check(!Validator.validate(p,corrupted).isEmpty(), "Wrong teacher/collision is rejected");
        var missing=new ArrayList<>(sessions); missing.remove(0);
        check(!Validator.validate(p,missing).isEmpty(), "Missing session is rejected");
        var badRequirement=new ArrayList<>(p.requirements());
        var r=badRequirement.get(0);
        badRequirement.set(0,new Model.Requirement(r.classId(),r.subjectId(),r.teacherId(),-1));
        var bad=new Model.Problem(p.classes(),p.teachers(),p.rooms(),badRequirement,p.fixedSessions(),p.days(),p.periodsPerDay());
        check(Scheduler.generate(bad).isEmpty(), "Invalid input is rejected");
        // Conflict with daily rule: LAB cannot be placed in Period 1.
        var impossible=fixedProblem(p,List.of(new Model.FixedSession("CS-A","Monday",1,"LAB")));
        check(Scheduler.generate(impossible).isEmpty(), "Impossible fixed lab is rejected");
        var validFixed=fixedProblem(p,List.of(new Model.FixedSession("CS-A","Monday",1,"S1")));
        var fixedOutput=Scheduler.generate(validFixed);
        check(fixedOutput.isPresent() && Validator.validate(validFixed,fixedOutput.orElseThrow()).isEmpty(), "Feasible fixed class is respected");
        System.out.println("\nALL "+passed+" TESTS PASSED");
    }
}

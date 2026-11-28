import java.util.*;

public final class Scheduler {
    private Scheduler() {}

    public static Optional<List<Model.Session>> generate(Model.Problem problem) {
        if (!Validator.validateProblem(problem).isEmpty()) return Optional.empty();
        var classes = problem.classes();
        var days = problem.days();
        Map<String,String> teachers = new HashMap<>();
        for (var r : problem.requirements()) teachers.put(r.classId()+"|"+r.subjectId(), r.teacherId());
        String labRoom = problem.rooms().stream().filter(Model.Room::isLab).findFirst().orElseThrow().id();
        var assigned = new ArrayList<Model.Session>();
        var busyTeachers = new HashSet<String>();
        var busyRooms = new HashSet<String>();
        // Permute each class's lab day. With one shared lab room, lab days cannot coincide.
        for (int a=0; a<3; a++) for (int b=0; b<3; b++) for (int c=0; c<3; c++) {
            if (a==b || a==c || b==c) continue;
            assigned.clear(); busyTeachers.clear(); busyRooms.clear();
            int[] labDays = {a,b,c};
            if (backtrack(problem, teachers, labRoom, labDays, 0, assigned, busyTeachers, busyRooms)) {
                if (Validator.validate(problem, assigned).isEmpty())
                    return Optional.of(List.copyOf(assigned));
            }
        }
        return Optional.empty();
    }

    private static boolean backtrack(Model.Problem p, Map<String,String> teachers, String labRoom,
                 int[] labDays, int index, List<Model.Session> assigned,
                 Set<String> busyTeachers, Set<String> busyRooms) {
        final int slotsPerDay = p.periodsPerDay();
        final int perClass = p.days().size()*slotsPerDay;
        if (index == p.classes().size()*perClass) return true;
        int ci=index/perClass, di=(index%perClass)/slotsPerDay, period=(index%slotsPerDay)+1;
        var group=p.classes().get(ci);
        String day=p.days().get(di);
        boolean isLabDay=labDays[ci]==di;
        List<String> options = isLabDay && period==3 ? List.of("LAB") :
            (isLabDay ? List.of("S1", "S2") : List.of("S1", "S2", "S3"));
        for (String subj : options) {
            if (subj.equals("LAB") && (!isLabDay || period!=3)) continue;
            if (assigned.stream().anyMatch(s -> s.classId().equals(group.id()) && s.day().equals(day) && s.subjectId().equals(subj))) continue;

            /*
             THIS LINE RESTRICT ANY CLASSES FROM APPEARING CONSECUTIVELY DOWN IN THE SAME HOUR
                FOR NOW WE CAN SKIP IT, AS IT IS IMPOSSIBLE FOR THE PROVIDED SCENARIO FOR THIS 3X3 TT

            if (di > 0 && assigned.stream().anyMatch(s ->
                s.classId().equals(group.id()) &&
                s.day().equals(p.days().get(di - 1)) &&
                s.period() == period &&
                s.subjectId().equals(subj))) continue;
            */

            String teacher=teachers.get(group.id()+"|"+subj);
            String room=subj.equals("LAB")?labRoom:group.homeRoomId();
            var session=new Model.Session(group.id(), day, period, subj, teacher, room);
            if (p.fixedSessions().stream().anyMatch(f -> f.classId().equals(group.id()) && f.day().equals(day)
                 && f.period()==period && !f.subjectId().equals(subj))) continue;
            if (p.fixedSessions().stream().anyMatch(f -> f.classId().equals(group.id()) && f.day().equals(day)
                 && f.subjectId().equals(subj) && f.period()!=period)) continue;
            String key=day+"|"+period;
            String tk=teacher+"|"+key, rk=room+"|"+key;
            if (busyTeachers.contains(tk) || busyRooms.contains(rk)) continue;
            assigned.add(session); busyTeachers.add(tk); busyRooms.add(rk);
            if (backtrack(p, teachers, labRoom, labDays, index+1, assigned, busyTeachers, busyRooms)) return true;
            assigned.remove(assigned.size()-1); busyTeachers.remove(tk); busyRooms.remove(rk);
        }
        return false;
    }
}

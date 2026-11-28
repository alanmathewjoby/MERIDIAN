import java.util.*;
import static java.util.stream.Collectors.toMap;

public final class Validator {
    private Validator() {}

    public static List<String> validateProblem(Model.Problem p) {
        List<String> errors = new ArrayList<>();
        if (p.classes().size() != 3 || p.days().size() != 3 || p.periodsPerDay() != 3)
            errors.add("This V1 solver currently supports exactly 3 classes, 3 days, 3 periods/day");
        if (new HashSet<>(p.days()).size() != p.days().size()) errors.add("Duplicate days");
        uniqueIds(p.classes().stream().map(Model.ClassGroup::id).toList(), "class", errors);
        uniqueIds(p.rooms().stream().map(Model.Room::id).toList(), "room", errors);
        uniqueIds(p.teachers().stream().map(Model.Teacher::id).toList(), "teacher", errors);
        Set<String> classIds = new HashSet<>(p.classes().stream().map(Model.ClassGroup::id).toList());
        Set<String> teacherIds = new HashSet<>(p.teachers().stream().map(Model.Teacher::id).toList());
        Map<String,Model.Room> rooms = p.rooms().stream().collect(toMap(Model.Room::id, r -> r, (a,b)->a));
        if (p.rooms().stream().filter(Model.Room::isLab).count() != 1)
            errors.add("This V1 solver requires exactly one lab room");
        for (var c : p.classes()) {
            var room = rooms.get(c.homeRoomId());
            if (c.size() <= 0 || room == null || room.isLab() || room.capacity() < c.size())
                errors.add("Invalid class size or home-room capacity: " + c.id());
        }
        Set<String> keys = new HashSet<>();
        for (var r : p.requirements()) {
            if (!classIds.contains(r.classId()) || !teacherIds.contains(r.teacherId()) || r.sessionsPerWeek() < 0)
                errors.add("Invalid requirement: " + r);
            if (!keys.add(r.classId()+"|"+r.subjectId())) errors.add("Duplicate requirement: " + r);
            if (!Set.of("S1","S2","S3","LAB").contains(r.subjectId())) errors.add("Unknown subject: " + r.subjectId());
            if (r.sessionsPerWeek() != switch (r.subjectId()) { case "S1", "S2" -> 3; case "S3" -> 2; case "LAB" -> 1; default -> -1; })
                errors.add("Incorrect V1 weekly count: " + r);
            if (!p.profiles().isEmpty()) {
                var prof = p.profiles().get(r.teacherId());
                if (prof == null || !prof.subjects().contains(r.subjectId()))
                    errors.add("Teacher not qualified for subject: " + r);
            }
        }
        for (var prof : p.profiles().values())
            if (prof.seniority() < 0 || prof.maxCoverPerWeek() < 0)
                errors.add("Invalid profile: " + prof.id());
        for (String cls : classIds) for (String subj : List.of("S1","S2","S3","LAB"))
            if (!keys.contains(cls+"|"+subj)) errors.add("Missing requirement: " + cls + " " + subj);
        if (p.requirements().size() != classIds.size()*4) errors.add("Unexpected requirement count");
        Set<String> fixedKeys = new HashSet<>();
        for (var f : p.fixedSessions()) {
            if (!classIds.contains(f.classId()) || !p.days().contains(f.day()) || f.period() < 1 || f.period() > p.periodsPerDay())
                errors.add("Invalid fixed slot: " + f);
            if (!Set.of("S1","S2","S3","LAB").contains(f.subjectId())) errors.add("Invalid fixed subject: " + f);
            if (!fixedKeys.add(f.classId()+"|"+f.day()+"|"+f.period())) errors.add("Duplicate fixed slot: " + f);
        }
        return errors;
    }

    private static void uniqueIds(List<String> ids, String kind, List<String> errors) {
        if (ids.stream().anyMatch(id -> id == null || id.isBlank()) || new HashSet<>(ids).size() != ids.size())
            errors.add("Empty or duplicate " + kind + " IDs");
    }

    public static List<String> validate(Model.Problem p, List<Model.Session> schedule) {
        List<String> errors = new ArrayList<>(validateProblem(p));
        if (!errors.isEmpty()) return errors;
        Map<String,Model.Requirement> req = new HashMap<>();
        for (var r : p.requirements()) req.put(r.classId()+"|"+r.subjectId(), r);
        Map<String,Model.ClassGroup> classes = new HashMap<>();
        for (var c : p.classes()) classes.put(c.id(), c);
        Map<String,Model.Room> rooms = new HashMap<>();
        for (var r : p.rooms()) rooms.put(r.id(), r);
        Set<String> teacherBookings = new HashSet<>(), roomBookings = new HashSet<>(), classBookings = new HashSet<>();
        Map<String,Integer> counts = new HashMap<>(), dailyCounts = new HashMap<>();
        for (var s : schedule) {
            if (!classes.containsKey(s.classId()) || !p.days().contains(s.day()) || s.period() < 1 || s.period() > p.periodsPerDay()) {
                errors.add("Invalid class/day/period in " + s); continue;
            }
            var r = req.get(s.classId()+"|"+s.subjectId());
            if (r == null || !r.teacherId().equals(s.teacherId())) errors.add("Wrong teacher or unexpected subject: " + s);
            var room = rooms.get(s.roomId());
            if (room == null || room.capacity() < classes.get(s.classId()).size()) errors.add("Missing/undersized room: " + s);
            else if (s.subjectId().equals("LAB") != room.isLab()) errors.add("Wrong room type: " + s);
            else if (!room.isLab() && !s.roomId().equals(classes.get(s.classId()).homeRoomId())) errors.add("Not assigned to home room: " + s);
            String when = s.day()+"|"+s.period();
            if (!classBookings.add(s.classId()+"|"+when)) errors.add("Class collision: " + s);
            if (!teacherBookings.add(s.teacherId()+"|"+when)) errors.add("Teacher collision: " + s);
            if (!roomBookings.add(s.roomId()+"|"+when)) errors.add("Room collision: " + s);
            counts.merge(s.classId()+"|"+s.subjectId(), 1, Integer::sum);
            dailyCounts.merge(s.classId()+"|"+s.day()+"|"+s.subjectId(), 1, Integer::sum);
        }
        if (schedule.size() != p.classes().size() * p.days().size() * p.periodsPerDay())
            errors.add("Expected exactly 27 sessions, got " + schedule.size());
        for (var r : p.requirements()) if (counts.getOrDefault(r.classId()+"|"+r.subjectId(),0) != r.sessionsPerWeek())
            errors.add("Wrong weekly count: " + r.classId() + " " + r.subjectId());
        for (var c : p.classes()) {
            int labs = 0;
            for (String day : p.days()) {
                String prefix = c.id()+"|"+day+"|";
                if (dailyCounts.getOrDefault(prefix+"S1",0) != 1 || dailyCounts.getOrDefault(prefix+"S2",0) != 1)
                    errors.add("S1/S2 must occur once daily: " + c.id() + " " + day);
                int s3 = dailyCounts.getOrDefault(prefix+"S3",0), lab = dailyCounts.getOrDefault(prefix+"LAB",0);
                if (!((s3 == 1 && lab == 0) || (s3 == 0 && lab == 1)))
                    errors.add("Each day must have either one S3 or one LAB: " + c.id() + " " + day);
                if (lab == 1) {
                    labs++;
                    if (schedule.stream().noneMatch(s -> s.classId().equals(c.id()) && s.day().equals(day)
                         && s.period()==3 && s.subjectId().equals("LAB")))
                        errors.add("Lab must be in P3: " + c.id() + " " + day);
                }
            }
            if (labs != 1) errors.add("Lab must occur on exactly one day for " + c.id());
        }
        for (var f : p.fixedSessions()) if (schedule.stream().noneMatch(s -> s.classId().equals(f.classId()) && s.day().equals(f.day())
                  && s.period()==f.period() && s.subjectId().equals(f.subjectId())))
            errors.add("Missing fixed session: " + f);
        return errors;
    }
}

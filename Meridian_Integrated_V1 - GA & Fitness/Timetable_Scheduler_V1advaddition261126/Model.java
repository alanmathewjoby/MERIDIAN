import java.util.*;

// Small, explicit data model. No external dependencies.
public final class Model {
    private Model() {}
    public record Teacher(String id, String name, boolean hasPhd) {}
    public record ClassGroup(String id, int size, String homeRoomId) {}
    public record Room(String id, int capacity, boolean isLab) {}
    public record Requirement(String classId, String subjectId, String teacherId, int sessionsPerWeek) {}
    public record FixedSession(String classId, String day, int period, String subjectId) {}
    public record Session(String classId, String day, int period, String subjectId,
                          String teacherId, String roomId) {}

    public record TeacherProfile(String id, int seniority, boolean external,
                                 Set<String> subjects, Set<String> unavailable, // e.g. "Monday|2"
                                 int maxCoverPerWeek) {}

    public record Problem(List<ClassGroup> classes, List<Teacher> teachers,
                          List<Room> rooms, List<Requirement> requirements,
                          List<FixedSession> fixedSessions, List<String> days,
                          int periodsPerDay, Map<String, TeacherProfile> profiles) {
        // Backwards-compatible: no profile info
        public Problem(List<ClassGroup> classes, List<Teacher> teachers, List<Room> rooms,
                       List<Requirement> requirements, List<FixedSession> fixedSessions,
                       List<String> days, int periodsPerDay) {
            this(classes, teachers, rooms, requirements, fixedSessions, days, periodsPerDay, Map.of());
        }
    }

    public static Problem sample() {
        return new Problem(
            List.of(new ClassGroup("CS-A", 30, "RA"), new ClassGroup("CS-B", 30, "RB"),
                    new ClassGroup("CS-C", 30, "RC")),
            List.of(new Teacher("T1", "Teacher S1", false), new Teacher("T2", "Teacher S2", true),
                    new Teacher("T3", "Teacher S3", false), new Teacher("TL", "Lab Instructor", false),
                    new Teacher("T4", "Teacher S1/S3", false), new Teacher("T5", "Teacher S2", false)),
            List.of(new Room("RA", 40, false), new Room("RB", 40, false),
                    new Room("RC", 40, false), new Room("LAB1", 40, true)),
            List.of(
                new Requirement("CS-A", "S1", "T1", 3), new Requirement("CS-A", "S2", "T2", 3),
                new Requirement("CS-A", "S3", "T3", 2), new Requirement("CS-A", "LAB", "TL", 1),
                new Requirement("CS-B", "S1", "T4", 3), new Requirement("CS-B", "S2", "T5", 3),
                new Requirement("CS-B", "S3", "T3", 2), new Requirement("CS-B", "LAB", "TL", 1),
                new Requirement("CS-C", "S1", "T1", 3), new Requirement("CS-C", "S2", "T2", 3),
                new Requirement("CS-C", "S3", "T3", 2), new Requirement("CS-C", "LAB", "TL", 1)),
            List.of(), List.of("Monday", "Tuesday", "Wednesday"), 3,
            Map.of(
                "T1",   new TeacherProfile("T1", 3, false, Set.of("S1"), Set.of(), 4),
                "T2",   new TeacherProfile("T2", 4, false, Set.of("S2"), Set.of(), 3),
                "T3",   new TeacherProfile("T3", 2, false, Set.of("S3"), Set.of(), 4),
                "TL",   new TeacherProfile("TL", 1, false, Set.of("LAB"), Set.of(), 2),
                "T4",   new TeacherProfile("T4", 1, false, Set.of("S1", "S3"), Set.of(), 5),
                "T5",   new TeacherProfile("T5", 1, false, Set.of("S2"), Set.of(), 5),
                "EXT1", new TeacherProfile("EXT1", 2, true, Set.of("S1", "S2", "S3"),
                            Set.of("Monday|1", "Monday|2", "Tuesday|3"), 3)));
    }
}

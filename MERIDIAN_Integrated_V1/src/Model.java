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

    public record Problem(List<ClassGroup> classes, List<Teacher> teachers,
                          List<Room> rooms, List<Requirement> requirements,
                          List<FixedSession> fixedSessions, List<String> days,
                          int periodsPerDay) {}

    public static Problem sample() {
        return new Problem(
            List.of(new ClassGroup("CS-A", 30, "RA"), new ClassGroup("CS-B", 30, "RB"),
                    new ClassGroup("CS-C", 30, "RC")),
            List.of(new Teacher("T1", "Teacher S1", false), new Teacher("T2", "Teacher S2", true),
                    new Teacher("T3", "Teacher S3", false), new Teacher("TL", "Lab Instructor", false)),
            List.of(new Room("RA", 40, false), new Room("RB", 40, false),
                    new Room("RC", 40, false), new Room("LAB1", 40, true)),
            List.of(
                new Requirement("CS-A", "S1", "T1", 3), new Requirement("CS-A", "S2", "T2", 3),
                new Requirement("CS-A", "S3", "T3", 2), new Requirement("CS-A", "LAB", "TL", 1),
                new Requirement("CS-B", "S1", "T1", 3), new Requirement("CS-B", "S2", "T2", 3),
                new Requirement("CS-B", "S3", "T3", 2), new Requirement("CS-B", "LAB", "TL", 1),
                new Requirement("CS-C", "S1", "T1", 3), new Requirement("CS-C", "S2", "T2", 3),
                new Requirement("CS-C", "S3", "T3", 2), new Requirement("CS-C", "LAB", "TL", 1)
            ),
            List.of(), List.of("Monday", "Tuesday", "Wednesday"), 3);
    }
}

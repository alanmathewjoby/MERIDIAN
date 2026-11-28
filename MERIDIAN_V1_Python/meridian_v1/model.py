from dataclasses import dataclass, field


@dataclass(frozen=True)
class Teacher:
    id: str
    name: str
    has_phd: bool


@dataclass(frozen=True)
class ClassGroup:
    id: str
    size: int
    home_room_id: str


@dataclass(frozen=True)
class Room:
    id: str
    capacity: int
    is_lab: bool


@dataclass(frozen=True)
class Requirement:
    class_id: str
    subject_id: str
    teacher_id: str
    sessions_per_week: int


@dataclass(frozen=True)
class FixedSession:
    class_id: str
    day: str
    period: int
    subject_id: str


@dataclass(frozen=True)
class Session:
    class_id: str
    day: str
    period: int
    subject_id: str
    teacher_id: str
    room_id: str


@dataclass(frozen=True)
class TeacherProfile:
    id: str
    seniority: int
    external: bool
    subjects: set[str]
    unavailable: set[tuple[str, int]]  # e.g., {("Monday", 2)}
    max_cover_per_week: int


@dataclass(frozen=True)
class Problem:
    classes: list[ClassGroup]
    teachers: list[Teacher]
    rooms: list[Room]
    requirements: list[Requirement]
    fixed_sessions: list[FixedSession]
    days: list[str]
    periods_per_day: int
    profiles: dict[str, TeacherProfile] = field(default_factory=dict)

    @staticmethod
    def sample() -> "Problem":
        return Problem(
            classes=[
                ClassGroup("CS-A", 30, "RA"),
                ClassGroup("CS-B", 30, "RB"),
                ClassGroup("CS-C", 30, "RC"),
            ],
            teachers=[
                Teacher("T1", "Teacher S1", False),
                Teacher("T2", "Teacher S2", True),
                Teacher("T3", "Teacher S3", False),
                Teacher("TL", "Lab Instructor", False),
                Teacher("T4", "Teacher S1/S3", False),
                Teacher("T5", "Teacher S2", False),
            ],
            rooms=[
                Room("RA", 40, False),
                Room("RB", 40, False),
                Room("RC", 40, False),
                Room("LAB1", 40, True),
            ],
            requirements=[
                Requirement("CS-A", "S1", "T1", 3), Requirement("CS-A", "S2", "T2", 3),
                Requirement("CS-A", "S3", "T3", 2), Requirement("CS-A", "LAB", "TL", 1),
                Requirement("CS-B", "S1", "T4", 3), Requirement("CS-B", "S2", "T5", 3),
                Requirement("CS-B", "S3", "T3", 2), Requirement("CS-B", "LAB", "TL", 1),
                Requirement("CS-C", "S1", "T1", 3), Requirement("CS-C", "S2", "T2", 3),
                Requirement("CS-C", "S3", "T3", 2), Requirement("CS-C", "LAB", "TL", 1),
            ],
            fixed_sessions=[],
            days=["Monday", "Tuesday", "Wednesday"],
            periods_per_day=3,
            profiles={
                "T1": TeacherProfile("T1", 3, False, {"S1"}, set(), 4),
                "T2": TeacherProfile("T2", 4, False, {"S2"}, set(), 3),
                "T3": TeacherProfile("T3", 2, False, {"S3"}, set(), 4),
                "TL": TeacherProfile("TL", 1, False, {"LAB"}, set(), 2),
                "T4": TeacherProfile("T4", 1, False, {"S1", "S3"}, set(), 5),
                "T5": TeacherProfile("T5", 1, False, {"S2"}, set(), 5),
                "EXT1": TeacherProfile(
                    "EXT1", 2, True, {"S1", "S2", "S3"},
                    {("Monday", 1), ("Monday", 2), ("Tuesday", 3)}, 3
                ),
            },
        )

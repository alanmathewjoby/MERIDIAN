from collections import Counter
from model import Problem, Session

VALID_SUBJECTS = {"S1", "S2", "S3", "LAB"}
EXPECTED_WEEKLY = {"S1": 3, "S2": 3, "S3": 2, "LAB": 1}


def _check_unique_ids(ids: list[str], kind: str, errors: list[str]) -> None:
    if any(not i or not i.strip() for i in ids) or len(set(ids)) != len(ids):
        errors.append(f"Empty or duplicate {kind} IDs")


def validate_problem(p: Problem) -> list[str]:
    errors: list[str] = []

    if len(p.classes) != 3 or len(p.days) != 3 or p.periods_per_day != 3:
        errors.append("This V1 solver currently supports exactly 3 classes, 3 days, 3 periods/day")
    if len(set(p.days)) != len(p.days):
        errors.append("Duplicate days")

    _check_unique_ids([c.id for c in p.classes], "class", errors)
    _check_unique_ids([r.id for r in p.rooms], "room", errors)
    _check_unique_ids([t.id for t in p.teachers], "teacher", errors)

    class_ids = {c.id for c in p.classes}
    teacher_ids = {t.id for t in p.teachers}
    rooms = {r.id: r for r in p.rooms}

    if sum(1 for r in p.rooms if r.is_lab) != 1:
        errors.append("This V1 solver requires exactly one lab room")

    for c in p.classes:
        room = rooms.get(c.home_room_id)
        if c.size <= 0 or not room or room.is_lab or room.capacity < c.size:
            errors.append(f"Invalid class size or home-room capacity: {c.id}")

    req_keys = set()
    for r in p.requirements:
        if r.class_id not in class_ids or r.teacher_id not in teacher_ids or r.sessions_per_week < 0:
            errors.append(f"Invalid requirement: {r}")
        if (r.class_id, r.subject_id) in req_keys:
            errors.append(f"Duplicate requirement: {r}")
        req_keys.add((r.class_id, r.subject_id))

        if r.subject_id not in VALID_SUBJECTS:
            errors.append(f"Unknown subject: {r.subject_id}")
        elif r.sessions_per_week != EXPECTED_WEEKLY[r.subject_id]:
            errors.append(f"Incorrect V1 weekly count: {r}")

        if p.profiles:
            prof = p.profiles.get(r.teacher_id)
            if not prof or r.subject_id not in prof.subjects:
                errors.append(f"Teacher not qualified for subject: {r}")

    for prof in p.profiles.values():
        if prof.seniority < 0 or prof.max_cover_per_week < 0:
            errors.append(f"Invalid profile: {prof.id}")

    for cls_id in class_ids:
        for subj in VALID_SUBJECTS:
            if (cls_id, subj) not in req_keys:
                errors.append(f"Missing requirement: {cls_id} {subj}")

    if len(p.requirements) != len(class_ids) * 4:
        errors.append("Unexpected requirement count")

    fixed_keys = set()
    for f in p.fixed_sessions:
        if f.class_id not in class_ids or f.day not in p.days or not (1 <= f.period <= p.periods_per_day):
            errors.append(f"Invalid fixed slot: {f}")
        if f.subject_id not in VALID_SUBJECTS:
            errors.append(f"Invalid fixed subject: {f}")
        key = (f.class_id, f.day, f.period)
        if key in fixed_keys:
            errors.append(f"Duplicate fixed slot: {f}")
        fixed_keys.add(key)

    return errors


def validate(p: Problem, schedule: list[Session]) -> list[str]:
    errors = validate_problem(p)
    if errors:
        return errors

    reqs = {(r.class_id, r.subject_id): r for r in p.requirements}
    classes = {c.id: c for c in p.classes}
    rooms = {r.id: r for r in p.rooms}

    teacher_bookings, room_bookings, class_bookings = set(), set(), set()
    weekly_counts: Counter[tuple[str, str]] = Counter()
    daily_counts: Counter[tuple[str, str, str]] = Counter()
    session_lookup = {(s.class_id, s.day, s.period): s for s in schedule}

    for s in schedule:
        if s.class_id not in classes or s.day not in p.days or not (1 <= s.period <= p.periods_per_day):
            errors.append(f"Invalid class/day/period in {s}")
            continue

        req = reqs.get((s.class_id, s.subject_id))
        if not req or req.teacher_id != s.teacher_id:
            errors.append(f"Wrong teacher or unexpected subject: {s}")

        room = rooms.get(s.room_id)
        cls = classes[s.class_id]
        if not room or room.capacity < cls.size:
            errors.append(f"Missing/undersized room: {s}")
        elif (s.subject_id == "LAB") != room.is_lab:
            errors.append(f"Wrong room type: {s}")
        elif not room.is_lab and s.room_id != cls.home_room_id:
            errors.append(f"Not assigned to home room: {s}")

        if (s.class_id, s.day, s.period) in class_bookings:
            errors.append(f"Class collision: {s}")
        class_bookings.add((s.class_id, s.day, s.period))

        if (s.teacher_id, s.day, s.period) in teacher_bookings:
            errors.append(f"Teacher collision: {s}")
        teacher_bookings.add((s.teacher_id, s.day, s.period))

        if (s.room_id, s.day, s.period) in room_bookings:
            errors.append(f"Room collision: {s}")
        room_bookings.add((s.room_id, s.day, s.period))

        weekly_counts[(s.class_id, s.subject_id)] += 1
        daily_counts[(s.class_id, s.day, s.subject_id)] += 1

    expected_total = len(p.classes) * len(p.days) * p.periods_per_day
    if len(schedule) != expected_total:
        errors.append(f"Expected exactly {expected_total} sessions, got {len(schedule)}")

    for r in p.requirements:
        if weekly_counts[(r.class_id, r.subject_id)] != r.sessions_per_week:
            errors.append(f"Wrong weekly count: {r.class_id} {r.subject_id}")

    for c in p.classes:
        labs = 0
        for day in p.days:
            if daily_counts[(c.id, day, "S1")] != 1 or daily_counts[(c.id, day, "S2")] != 1:
                errors.append(f"S1/S2 must occur once daily: {c.id} {day}")

            s3 = daily_counts[(c.id, day, "S3")]
            lab = daily_counts[(c.id, day, "LAB")]
            if not ((s3 == 1 and lab == 0) or (s3 == 0 and lab == 1)):
                errors.append(f"Each day must have either one S3 or one LAB: {c.id} {day}")

            if lab == 1:
                labs += 1
                p3_session = session_lookup.get((c.id, day, 3))
                if not p3_session or p3_session.subject_id != "LAB":
                    errors.append(f"Lab must be in P3: {c.id} {day}")

        if labs != 1:
            errors.append(f"Lab must occur on exactly one day for {c.id}")

    for f in p.fixed_sessions:
        s = session_lookup.get((f.class_id, f.day, f.period))
        if not s or s.subject_id != f.subject_id:
            errors.append(f"Missing fixed session: {f}")

    return errors

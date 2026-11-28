from itertools import permutations
from typing import Optional
import validator
from model import Problem, Session


def generate(problem: Problem) -> Optional[list[Session]]:
    if validator.validate_problem(problem):
        return None

    teachers = {(r.class_id, r.subject_id): r.teacher_id for r in problem.requirements}
    lab_room = next(r.id for r in problem.rooms if r.is_lab)
    fixed_map = {(f.class_id, f.day, f.period): f.subject_id for f in problem.fixed_sessions}
    fixed_day_subj = {(f.class_id, f.day, f.subject_id): f.period for f in problem.fixed_sessions}

    # Permute each class's lab day (with 1 shared lab room, lab days cannot coincide)
    for lab_days in permutations(range(3)):
        assigned: list[Session] = []
        busy_teachers: set[tuple[str, str, int]] = set()
        busy_rooms: set[tuple[str, str, int]] = set()
        daily_subjs: set[tuple[str, str, str]] = set()

        def backtrack(index: int) -> bool:
            slots_per_day = problem.periods_per_day
            per_class = len(problem.days) * slots_per_day
            if index == len(problem.classes) * per_class:
                return True

            ci = index // per_class
            di = (index % per_class) // slots_per_day
            period = (index % slots_per_day) + 1

            group = problem.classes[ci]
            day = problem.days[di]
            is_lab_day = lab_days[ci] == di

            options = ["LAB"] if (is_lab_day and period == 3) else (["S1", "S2"] if is_lab_day else ["S1", "S2", "S3"])

            for subj in options:
                if (group.id, day, subj) in daily_subjs:
                    continue

                # Check fixed session constraints
                if (group.id, day, period) in fixed_map and fixed_map[(group.id, day, period)] != subj:
                    continue
                if (group.id, day, subj) in fixed_day_subj and fixed_day_subj[(group.id, day, subj)] != period:
                    continue

                teacher = teachers[(group.id, subj)]
                room = lab_room if subj == "LAB" else group.home_room_id

                if (teacher, day, period) in busy_teachers or (room, day, period) in busy_rooms:
                    continue

                session = Session(group.id, day, period, subj, teacher, room)
                assigned.append(session)
                busy_teachers.add((teacher, day, period))
                busy_rooms.add((room, day, period))
                daily_subjs.add((group.id, day, subj))

                if backtrack(index + 1):
                    return True

                assigned.pop()
                busy_teachers.remove((teacher, day, period))
                busy_rooms.remove((room, day, period))
                daily_subjs.remove((group.id, day, subj))

            return False

        if backtrack(0) and not validator.validate(problem, assigned):
            return list(assigned)

    return None

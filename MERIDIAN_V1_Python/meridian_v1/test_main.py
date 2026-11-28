from dataclasses import replace
import fitness
import scheduler
import validator
from model import FixedSession, Problem


def main() -> None:
    passed = 0

    def check(condition: bool, name: str) -> None:
        nonlocal passed
        assert condition, f"FAIL: {name}"
        print(f"PASS: {name}")
        passed += 1

    p = Problem.sample()
    sessions = scheduler.generate(p)
    check(sessions is not None, "Generates a feasible 3x3 timetable")
    assert sessions is not None

    check(len(sessions) == 27, "Exactly 27 placements")
    check(not validator.validate(p, sessions), "Full independent validation passes")

    # Introduce a teacher collision without changing the occupied class/room/period
    corrupted = list(sessions)
    first = corrupted[0]
    other_idx = next(
        i for i, s in enumerate(corrupted)
        if s.class_id != first.class_id and s.day == first.day and s.period == first.period
    )
    other = corrupted[other_idx]
    corrupted[other_idx] = replace(other, teacher_id=first.teacher_id)
    check(bool(validator.validate(p, corrupted)), "Wrong teacher/collision is rejected")

    # Missing session
    check(bool(validator.validate(p, sessions[1:])), "Missing session is rejected")

    # Invalid requirement
    bad_reqs = list(p.requirements)
    bad_reqs[0] = replace(bad_reqs[0], sessions_per_week=-1)
    check(scheduler.generate(replace(p, requirements=bad_reqs)) is None, "Invalid input is rejected")

    # Unqualified teacher (T3 only teaches S3)
    unqual_reqs = list(p.requirements)
    unqual_reqs[0] = replace(unqual_reqs[0], teacher_id="T3")
    check(scheduler.generate(replace(p, requirements=unqual_reqs)) is None, "Unqualified teacher is rejected")

    # Impossible fixed lab in Period 1
    impossible = replace(p, fixed_sessions=[FixedSession("CS-A", "Monday", 1, "LAB")])
    check(scheduler.generate(impossible) is None, "Impossible fixed lab is rejected")

    # Valid fixed session
    valid_fixed = replace(p, fixed_sessions=[FixedSession("CS-A", "Monday", 1, "S1")])
    fixed_out = scheduler.generate(valid_fixed)
    check(
        fixed_out is not None and not validator.validate(valid_fixed, fixed_out),
        "Feasible fixed class is respected",
    )

    # Fitness checks
    fit = fitness.evaluate(p, sessions)
    check(fit.hard_errors == 0, "Fitness: valid timetable has 0 hard errors")
    check(fit.cost >= 0 and 0 < fit.fitness <= 1, "Fitness: cost and score in range")

    print(f"
ALL {passed} TESTS PASSED")


if __name__ == "__main__":
    main()

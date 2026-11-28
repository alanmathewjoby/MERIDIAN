import sys
import fitness
import scheduler
import validator
from genetic_scheduler import GeneticScheduler
from model import Problem


def main() -> None:
    use_ga = len(sys.argv) > 1 and sys.argv[1].lower() == "ga"

    problem = Problem.sample()
    weights = fitness.Weights()

    schedule = (
        GeneticScheduler(problem, weights).run()
        if use_ga
        else scheduler.generate(problem)
    )

    if schedule is None:
        print("No feasible timetable found.", file=sys.stderr)
        sys.exit(1)

    errors = validator.validate(problem, schedule)
    if errors:
        print(f"INVALID: {errors}", file=sys.stderr)
        sys.exit(1)

    print(f"Solver: {'genetic' if use_ga else 'backtracking'}")

    lookup = {(s.class_id, s.day, s.period): s for s in schedule}
    for cls in problem.classes:
        print(f"
{cls.id:<8} | {'P1':<8} | {'P2':<8} | {'P3':<8}")
        print("-" * 43)
        for day in problem.days:
            row = f"{day[:3].upper():<8}"
            for p in range(1, problem.periods_per_day + 1):
                subj = lookup[(cls.id, day, p)].subject_id
                row += f" | {subj:<8}"
            print(row)

    fit = fitness.evaluate(problem, schedule, weights)
    cov = fit.coverage
    print("
--- Fitness breakdown ---")
    print(f"Total cost           : {fit.cost:.1f}  (fitness {fit.fitness:.5f})")
    print(f"Hard errors          : {fit.hard_errors}")
    print(f"Period inconsistency : {fit.inconsistency}")
    print(f"PhD late sessions    : {fit.phd_late}")
    print(f"Uncovered sessions   : {cov.uncovered}")
    print(f"Seniority cost       : {cov.seniority_cost}")
    print(f"Over weekly cap      : {cov.over_cap}")
    print(f"Cover imbalance      : {cov.imbalance}")
    print(f"Cover load           : {dict(sorted(cov.cover_load.items()))}")

    print(f"
PASS: {len(schedule)} sessions; no hard-constraint violations.")


if __name__ == "__main__":
    main()

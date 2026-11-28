from collections import defaultdict
from dataclasses import dataclass
import coverage
import validator
from model import Problem, Session


@dataclass(frozen=True)
class Weights:
    hard: float = 1000.0
    period_inconsistency: float = 5.0
    phd_late: float = 3.0
    uncovered: float = 10.0
    seniority: float = 1.0
    over_cap: float = 4.0
    imbalance: float = 2.0


@dataclass(frozen=True)
class Result:
    cost: float
    hard_errors: int
    inconsistency: int
    phd_late: int
    coverage: coverage.Report

    @property
    def fitness(self) -> float:
        return 1.0 / (1.0 + self.cost)


def evaluate(p: Problem, schedule: list[Session], w: Weights = Weights()) -> Result:
    hard = len(validator.validate(p, schedule))

    periods_used: dict[tuple[str, str], set[int]] = defaultdict(set)
    for s in schedule:
        periods_used[(s.class_id, s.subject_id)].add(s.period)
    inconsistency = sum(len(periods) - 1 for periods in periods_used.values())

    phd_teachers = {t.id for t in p.teachers if t.has_phd}
    phd_late = sum(
        1 for s in schedule
        if s.teacher_id in phd_teachers and s.period == p.periods_per_day
    )

    cov = coverage.analyze(p, schedule)

    cost = (
        hard * w.hard
        + inconsistency * w.period_inconsistency
        + phd_late * w.phd_late
        + cov.uncovered * w.uncovered
        + cov.seniority_cost * w.seniority
        + cov.over_cap * w.over_cap
        + cov.imbalance * w.imbalance
    )
    return Result(cost, hard, inconsistency, phd_late, cov)

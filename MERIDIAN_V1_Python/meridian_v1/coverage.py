from collections import Counter
from dataclasses import dataclass
from model import Problem, Session


@dataclass(frozen=True)
class Report:
    uncovered: int
    seniority_cost: int
    over_cap: int
    imbalance: int
    cover_load: dict[str, int]


def analyze(p: Problem, schedule: list[Session]) -> Report:
    profiles = p.profiles
    busy = {(s.teacher_id, s.day, s.period) for s in schedule}
    teachers = sorted({s.teacher_id for s in schedule})

    load: Counter[str] = Counter()
    ledger: Counter[tuple[str, str]] = Counter()  # (coverer, absent) -> times
    uncovered = 0
    seniority_cost = 0

    for absent in teachers:
        for day in p.days:
            for s in schedule:
                if s.teacher_id != absent or s.day != day:
                    continue

                candidates = [
                    c for c in profiles.values()
                    if c.id != absent
                    and s.subject_id in c.subjects
                    and (c.id, day, s.period) not in busy
                    and (day, s.period) not in c.unavailable
                ]

                if not candidates:
                    uncovered += 1
                    continue

                chosen = min(candidates, key=lambda c: (c.seniority * 10 + load[c.id], c.id))
                load[chosen.id] += 1
                ledger[(chosen.id, absent)] += 1
                seniority_cost += chosen.seniority

    over_cap = sum(
        max(0, count - profiles[tid].max_cover_per_week)
        for tid, count in load.items()
    )

    # Unpaid cover debt per teacher pair
    imbalance = 0
    for (coverer, absent), count in ledger.items():
        back = ledger[(absent, coverer)]
        if coverer < absent:
            imbalance += abs(count - back)
        elif back == 0:
            imbalance += count

    return Report(uncovered, seniority_cost, over_cap, imbalance, dict(load))

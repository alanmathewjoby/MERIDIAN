from dataclasses import dataclass
import random
from typing import Optional
import fitness
import validator
from model import Problem, Session

Genes = list[list[list[str]]]


@dataclass(frozen=True)
class Config:
    population: int = 60
    generations: int = 300
    mutation_rate: float = 0.3
    tournament: int = 3
    elites: int = 2
    seed: int = 42


@dataclass(frozen=True)
class _Individual:
    genes: Genes
    score: fitness.Result


class GeneticScheduler:
    def __init__(self, p: Problem, weights: fitness.Weights = fitness.Weights(), cfg: Config = Config()):
        self.p = p
        self.weights = weights
        self.cfg = cfg
        self.rnd = random.Random(cfg.seed)
        self.C = len(p.classes)
        self.D = len(p.days)
        self.teacher_of = {(r.class_id, r.subject_id): r.teacher_id for r in p.requirements}
        self.lab_room = next(r.id for r in p.rooms if r.is_lab)

    def run(self) -> Optional[list[Session]]:
        if validator.validate_problem(self.p):
            return None

        pop = [self._evaluate(self._random_genes()) for _ in range(self.cfg.population)]

        for gen in range(self.cfg.generations):
            pop.sort(key=lambda ind: ind.score.cost)
            if gen % 25 == 0:
                print(f"gen {gen:3d}  {pop[0].score}")
            if pop[0].score.cost == 0:
                break

            nxt = pop[:self.cfg.elites]
            while len(nxt) < self.cfg.population:
                child = self._crossover(self._select(pop).genes, self._select(pop).genes)
                if self.rnd.random() < self.cfg.mutation_rate:
                    self._mutate(child)
                nxt.append(self._evaluate(child))
            pop = nxt

        pop.sort(key=lambda ind: ind.score.cost)
        best = pop[0]
        print("best:", best.score)
        return self._decode(best.genes) if best.score.hard_errors == 0 else None

    def _day_pattern(self, is_lab_day: bool) -> list[str]:
        subjects = ["S1", "S2"] if is_lab_day else ["S1", "S2", "S3"]
        self.rnd.shuffle(subjects)
        if is_lab_day:
            subjects.append("LAB")
        return subjects

    def _random_genes(self) -> Genes:
        lab_days = self.rnd.sample(range(self.D), self.C)
        return [
            [self._day_pattern(d == lab_days[c]) for d in range(self.D)]
            for c in range(self.C)
        ]

    def _decode(self, g: Genes) -> list[Session]:
        return [
            Session(
                cls.id,
                day,
                per + 1,
                subj,
                self.teacher_of[(cls.id, subj)],
                self.lab_room if subj == "LAB" else cls.home_room_id,
            )
            for c, cls in enumerate(self.p.classes)
            for d, day in enumerate(self.p.days)
            for per, subj in enumerate(g[c][d])
        ]

    def _evaluate(self, g: Genes) -> _Individual:
        return _Individual(g, fitness.evaluate(self.p, self._decode(g), self.weights))

    def _select(self, pop: list[_Individual]) -> _Individual:
        return min(self.rnd.sample(pop, self.cfg.tournament), key=lambda ind: ind.score.cost)

    def _crossover(self, a: Genes, b: Genes) -> Genes:
        return [
            [day[:] for day in (a[c] if self.rnd.random() < 0.5 else b[c])]
            for c in range(self.C)
        ]

    def _mutate(self, g: Genes) -> None:
        c = self.rnd.randrange(self.C)
        if self.rnd.randrange(4) == 0:
            self._move_lab(g, c)
        else:
            self._swap_within_day(g, c)

    def _swap_within_day(self, g: Genes, c: int) -> None:
        day = g[c][self.rnd.randrange(self.D)]
        n = len(day) - 1 if day[-1] == "LAB" else len(day)
        i, j = self.rnd.randrange(n), self.rnd.randrange(n)
        day[i], day[j] = day[j], day[i]

    def _move_lab(self, g: Genes, c: int) -> None:
        frm = next((d for d in range(self.D) if g[c][d][-1] == "LAB"), -1)
        to = self.rnd.randrange(self.D)
        if frm != -1 and to != frm:
            g[c][frm] = self._day_pattern(False)
            g[c][to] = self._day_pattern(True)

# MERIDIAN v1 (Python Port)

Clean Python 3.10+ implementation of the MERIDIAN v1 timetable scheduler (3 classes x 3 days x 3 periods = 27 sessions) with zero external dependencies.

## Files
- `model.py`: Immutable dataclasses for teachers, classes, rooms, requirements, and sample problem data.
- `validator.py`: Validates input problem rules and checks completed schedules for collisions and constraints.
- `coverage.py`: Analyzes substitute teacher coverage, seniority cost, weekly caps, and cover debt imbalance.
- `fitness.py`: Calculates total penalty cost and fitness score combining hard errors and soft constraints.
- `scheduler.py`: Recursive backtracking solver for finding a feasible timetable.
- `genetic_scheduler.py`: Genetic Algorithm solver optimizing soft constraints and coverage costs.
- `main.py`: CLI entry point to run either solver and display class timetables + fitness breakdown.
- `test_main.py`: Automated test suite verifying valid schedules, collision detection, and fitness scoring.

## How to Run
Requires Python 3.10 or newer:

```bash
# Run with Genetic Algorithm
python main.py ga

# Run with Backtracking Solver
python main.py

# Run Automated Tests
python test_main.py
```

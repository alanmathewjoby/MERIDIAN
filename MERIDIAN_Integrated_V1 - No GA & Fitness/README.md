# MERIDIAN — Integrated 3×3 scheduler (Java 21)

This is an **integration prototype**, not the final college-wide scheduler. It combines the modularity of Vygha's C++ design (data model, independent validator, backtracking scheduler, tests) with ideas from Advaith's Java backtracking prototype.

## Requirements
Java JDK 21+. No external packages.

## Run in VS Code
Open this folder in VS Code with Extension Pack for Java, then run `Main.java`.

Or open a terminal in `src/` and run:

```sh
javac Model.java Validator.java Scheduler.java Main.java TestMain.java
java TestMain
java Main
```

## Sprint 01 contract
- Exactly 3 classes: CS-A, CS-B, CS-C.
- Exactly 3 days × 3 periods per class.
- S1 and S2 occur once each day; S3 twice weekly, on separate days.
- One lab per class weekly, during P3 on the S3-free day.
- Teachers T1/T2/T3/TL shared across all classes; no teacher clashes.
- One shared lab room; three dedicated home rooms; no double booking.
- All 27 positions filled; each generated schedule is independently validated.
- Optional fixed sessions for this limited data model.

## Known limitations / next iteration
- This is explicitly tailored to the 3×3 challenge, **not** a general 5×6 or 90-slot solver.
- Only one lab room, one-period labs, one teacher per subject, dedicated theory rooms.
- There is no persistence, auth, APIs, dynamic teacher availability, date-specific changes, or UI.
- It deliberately returns the first feasible schedule; no soft-constraint optimization.
- Add generalized requirements, variable-size calendars, lab durations and solver heuristics **before** scaling to 90 slots.

## Architectural origin
Vygha's uploaded C++ prototype has separate `model.hpp`, `scheduler.cpp`, `validator.cpp`, `sample_case.hpp`, and tests; Advaith's Java prototype supplies recursive fill/backtracking. This code is a new Java baseline based on those concepts, not a verbatim language translation. Review it together before merging.

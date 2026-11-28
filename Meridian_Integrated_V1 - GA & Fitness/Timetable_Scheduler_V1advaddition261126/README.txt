THIS IS THE OFFICIAL VERSION 1 of MERIDIAN.
MERIDIAN v1.

THIS IS A COMPLILATION, COMBINED, AND COMPLETED VERSION OF ADVAITH, ALAN & VYGHA....


MERIDIAN V1
======================
Java scheduling prototype: 3 classes x 3 days x 3 periods = 27 sessions.

Files:
- Model.java: Defines records and sample inputs.
- Scheduler.java: Recursive backtracking to find the first feasible schedule.
- Validator.java: Checks input rules and complete schedules.
- Main.java: Runs the solver and prints class-wise timetables.
- TestMain.java: Automated checks for valid and invalid cases.

Requires a modern Java JDK supporting records (Java 17+ recommended).
Run in this directory:
  javac *.java
  java Main
  java TestMain

Notes:
- V1 expects exactly 3 classes, 3 days, 3 periods per day and 1 lab room.
- V1 does not score timetables or optimize soft constraints.
- The companion text file with 384 schedules is a separate enumeration of valid outcomes; V1's generate() returns the first result only.

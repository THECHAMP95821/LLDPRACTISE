Audit my implementation in `problem-$ARGUMENTS` like a strict SDE-2 / Staff interviewer grading a 60-minute Java machine-coding round.

## Step 1: Compile & Execute
1. Compile all `.java` files under `problem-$ARGUMENTS/src` and run `Main` via bash.
2. Paste the exact compiler/runtime output. If compilation or tests fail, immediately flag why before proceeding.

## Step 2: Read & Audit Against Rubric
Read `problem-$ARGUMENTS/REQUIREMENTS.md` and every `.java` file in `problem-$ARGUMENTS/src`. Evaluate strictly against `CLAUDE.md` and output the following structured interview feedback:

### 1. Scorecard (Total: / 100) & Hiring Verdict
- **Functional Correctness & Edge Cases (30 pts):** Does it satisfy all requirements and handle negative/boundary inputs cleanly?
- **OOP, SOLID & Extensibility (30 pts):** Are responsibilities cleanly separated? Can new rules/strategies be added without modifying core services (Open/Closed)? Is there unnecessary abstraction bloat?
- **Concurrency & Thread Safety (25 pts):** Are shared mutable states protected with fine-grained locks/atomic primitives without deadlocks, race conditions, or coarse global locks?
- **Code Hygiene & Time Feasibility (15 pts):** Clean naming, immutability, `long` for currency, proper exception handling, and realistic to write within a 45–60 minute interview?
- **Final Verdict:** `Strong Hire` / `Hire` / `Lean Hire` / `No Hire` — with a 2-sentence justification.

### 2. Critical Bugs & Concurrency Hazards (Fix Immediately)
- List every bug, race condition, deadlock risk, or requirement violation with **exact `FileName.java:LineNumber`**, why it breaks under load/edge cases, and the conceptual fix (do NOT rewrite my code).

### 3. Design & Scope Critique (What an Interviewer Would Flag)
- **What You Did Well:** 2–3 genuine strengths worth repeating in interviews.
- **Scope for Improvement:** Point out anemic models, God services, leaky encapsulations, or over-engineered boilerplate that would waste time in a live round.
- **Time & Space Complexity:** Audit the big-O complexity of my primary entry/exit/query operations and flag any hidden $O(N)$ bottlenecks.

### 4. Interviewer Follow-Up Questions (Answer Before Moving On)
- Ask me **2–3 tough follow-up questions** tailored specifically to weaknesses or trade-offs in my code (e.g., how my code handles a sudden requirement change or a specific thread interleaving) for me to answer.
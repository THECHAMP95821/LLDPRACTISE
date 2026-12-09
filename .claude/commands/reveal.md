Generate the complete, production-grade reference implementation for `problem-$ARGUMENTS`.

1. Read `problem-$ARGUMENTS/REQUIREMENTS.md` (and inspect my attempt in `problem-$ARGUMENTS/src` if present).
2. Write the complete Java reference solution inside `problem-$ARGUMENTS/claude-solution/src/` using clean layered packages (`enums`, `models`, `exceptions`, `strategies`/`states`, `repositories`, `services`, `Main`).
3. Do NOT modify or overwrite anything inside my `problem-$ARGUMENTS/src/` folder.
4. Enforce all best practices:
    - Strict SOLID principles & appropriate Design Patterns (no over-engineering)
    - Fine-grained thread safety (`ReentrantLock` striping, `Atomic*`, canonical lock ordering) with zero race conditions or deadlocks
    - Exact `long` cents/paise math (never `double`) and injected `java.time.Clock`
    - Custom unchecked domain exceptions and defensive immutability
    - A comprehensive `Main.java` verifying happy paths, negative edge cases, and a multi-threaded `CountDownLatch` stress test
5. Compile and run `problem-$ARGUMENTS/claude-solution/src/Main.java` via bash to prove it compiles cleanly and passes every test, then briefly highlight the key architectural differences compared to my attempt in `src/`.
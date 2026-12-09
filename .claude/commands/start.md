Initialize a new LLD workspace for: $ARGUMENTS

1. Create the directory `problem-$ARGUMENTS` with empty standard Java packages inside `src/`: `enums`, `models`, `exceptions`, `strategies`, `repositories`, `services`.
2. Write a comprehensive `problem-$ARGUMENTS/REQUIREMENTS.md` containing:
    - Problem Statement & Scope
    - Core Entities & Domain Rules
    - Required Pluggable Interfaces (Design Patterns)
    - Concurrency & Thread-Safety Guarantees
    - Edge Cases & Custom Domain Exceptions
    - Mandatory Verification Scenarios for `Main.java` (Happy Path, Deterministic Clock Tests, Negative Cases, and Multi-Threaded `CountDownLatch` Stress Test)
3. Do NOT create any `.java` files. Summarize the generated `REQUIREMENTS.md` so I can start coding in IntelliJ.
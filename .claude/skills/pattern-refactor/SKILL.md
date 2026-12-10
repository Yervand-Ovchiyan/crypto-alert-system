---
name: pattern-refactor
description: Rules for the version 1 build and the version 2 refactor, how to mark design patterns in code, and how to prove behavior did not change. Use for any prompt that builds version 1 or refactors toward version 2.
---

# Version 1, version 2, and the patterns

## Version 1: the first working build

* Fully correct. Every rule in `docs/design-decisions.md` works and every test passes.
* Written like an honest first draft: most logic in one or two service classes, long methods, switch statements on mode, if statements on a status field, some repeated code.
* No pattern classes yet. No interfaces created only to be swapped later.
* Never write broken code, dead code, fake code, or silly code on purpose. A reader should see a normal first pass that works and could be cleaner.

## Version 2: the refactor

Do one refactor prompt at a time. Inside a prompt, move one pattern at a time and run `./mvnw verify` after each.

* Same behavior. Same HTTP API. Same JSON.
* Each pattern gets its own small classes in its own package (see the decisions file for the layout).
* The old big class shrinks to a thin facade that calls the new classes. Delete the old code paths. Do not leave both.
* Short methods (aim for under 20 lines), clear names, no comments that repeat the code.
* No new features while refactoring.

## Marking a pattern in code

Every class that plays a role in a counted pattern starts with a short Javadoc in this exact shape:

```java
/**
 * Pattern: Decorator (concrete decorator).
 * Adds the streak bonus on top of another score rule.
 * Why: bonuses stack in any order without changing the base score code.
 */
public final class StreakBonus implements ScoreRule {
```

The first line is always `Pattern: <name> (<role>).` Keep it to three lines. Follow the `ero-writing-style` skill.

The grader and the video both find patterns by these headers, so every counted pattern needs them on its main classes.

## Proving the refactor is safe

Before you finish any refactor prompt:

1. Acceptance tests did not change since `v1`:
   ```
   git diff --stat v1 -- 'src/test/java/*acceptance*'
   ```
   In Part 2, use `git diff --stat v1 -- acceptance-tests` instead. The output must be empty.
2. `./mvnw verify` passes.
3. New unit tests exist for every new pattern class. Test names describe behavior, for example `streakBonusAppliesOnSecondRareInARow`.
4. Update the matching row in `docs/design-patterns.md` with the real file paths, if that file exists yet.

## Line counts

Count lines of main source code (not tests) per file:

```
git ls-files 'src/main/java/*.java' | xargs wc -l
```

For a multi module repo, use `git ls-files '*/src/main/java/*.java'`. Record the v1 numbers right after the `v1` tag and the v2 numbers right after the `v2` tag, in `docs/refactoring-summary.md`. Report real numbers only. Never estimate.

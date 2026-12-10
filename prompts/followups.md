# Follow up instructions

The numbered files in this folder are the planned prompts, used in order. This file logs every extra instruction given to Claude Code during development: fixes, renames, and answers to its questions. Each entry has the date, the prompt it happened during, the instruction as given, and the result.

## 2026-12-10 during 01-scaffold.md
Instruction: Planner answer before prompt 01. Doc update first, then do prompts/01-scaffold.md. In docs/design-decisions.md section 11, change pattern 3 so the Pattern column reads "Factory (simple factory)", and add to its "Why it fits" cell: "It is a simple factory: one class with one method that picks which rule object to build, not the Factory Method or Abstract Factory pattern from the Gang of Four book." The Javadoc header on that class, when it is written in prompt 08, must read "Pattern: Factory (simple factory)." Log this in prompts/followups.md and include it in the prompt 01 commit.
Result: Section 11 pattern 3 now reads "Factory (simple factory)" with the added sentence and the required Javadoc header text, so prompt 08 picks it up.

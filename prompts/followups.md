# Follow up instructions

The numbered files in this folder are the planned prompts, used in order. This file logs every extra instruction given to Claude Code during development: fixes, renames, and answers to its questions. Each entry has the date, the prompt it happened during, the instruction as given, and the result.

## 2026-12-10 during 01-scaffold.md
Instruction: Planner answer before prompt 01. Doc update first, then do prompts/01-scaffold.md. In docs/design-decisions.md section 11, change pattern 3 so the Pattern column reads "Factory (simple factory)", and add to its "Why it fits" cell: "It is a simple factory: one class with one method that picks which rule object to build, not the Factory Method or Abstract Factory pattern from the Gang of Four book." The Javadoc header on that class, when it is written in prompt 08, must read "Pattern: Factory (simple factory)." Log this in prompts/followups.md and include it in the prompt 01 commit.
Result: Section 11 pattern 3 now reads "Factory (simple factory)" with the added sentence and the required Javadoc header text, so prompt 08 picks it up.

## 2026-12-10 during 04-v1-alert-service.md
Instruction: Planner answer after prompt 03. Doc update first, no code changes, then do prompts/04-v1-alert-service.md. In docs/design-decisions.md section 4, after the sample script rules, add a "Sample script values" table with exactly what the prompt 03 report listed: BTC: high 47000.00 at step 4, low 45900.00 at step 9 (a 2.34% dip). A PERCENT_DROP 1 rule first fires at step 7 (46400.00, 1.28%). ETH: starts 1446.50, first below 1400 at step 10 (1398.40), lowest 1392.10 at step 12, back above 1400 at step 14. SOL: starts 57.80, first above 60 at step 10 (60.15), highest 60.45 at step 11, back below 60 at step 14. Then add: "Acceptance tests and the video use these rules: BTC PERCENT_DROP 1, ETH PRICE_BELOW 1400, SOL PRICE_ABOVE 60. One loop is 20 steps of 3 seconds." Log this in prompts/followups.md and include it in the prompt 04 commit.
Result: Section 4 now has the "Sample script values" table and the line naming the three rules and the loop length.

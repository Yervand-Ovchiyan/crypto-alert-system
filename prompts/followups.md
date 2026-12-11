# Follow up instructions

The numbered files in this folder are the planned prompts, used in order. This file logs every extra instruction given to Claude Code during development: fixes, renames, and answers to its questions. Each entry has the date, the prompt it happened during, the instruction as given, and the result.

## 2026-12-10 during 01-scaffold.md
Instruction: Planner answer before prompt 01. Doc update first, then do prompts/01-scaffold.md. In docs/design-decisions.md section 11, change pattern 3 so the Pattern column reads "Factory (simple factory)", and add to its "Why it fits" cell: "It is a simple factory: one class with one method that picks which rule object to build, not the Factory Method or Abstract Factory pattern from the Gang of Four book." The Javadoc header on that class, when it is written in prompt 08, must read "Pattern: Factory (simple factory)." Log this in prompts/followups.md and include it in the prompt 01 commit.
Result: Section 11 pattern 3 now reads "Factory (simple factory)" with the added sentence and the required Javadoc header text, so prompt 08 picks it up.

## 2026-12-10 during 04-v1-alert-service.md
Instruction: Planner answer after prompt 03. Doc update first, no code changes, then do prompts/04-v1-alert-service.md. In docs/design-decisions.md section 4, after the sample script rules, add a "Sample script values" table with exactly what the prompt 03 report listed: BTC: high 47000.00 at step 4, low 45900.00 at step 9 (a 2.34% dip). A PERCENT_DROP 1 rule first fires at step 7 (46400.00, 1.28%). ETH: starts 1446.50, first below 1400 at step 10 (1398.40), lowest 1392.10 at step 12, back above 1400 at step 14. SOL: starts 57.80, first above 60 at step 10 (60.15), highest 60.45 at step 11, back below 60 at step 14. Then add: "Acceptance tests and the video use these rules: BTC PERCENT_DROP 1, ETH PRICE_BELOW 1400, SOL PRICE_ABOVE 60. One loop is 20 steps of 3 seconds." Log this in prompts/followups.md and include it in the prompt 04 commit.
Result: Section 4 now has the "Sample script values" table and the line naming the three rules and the loop length.

## 2026-12-10 during 05-v1-notification-service.md
Instruction: Planner answer after prompt 04. Do this as its own small step, then commit and push, then do prompts/05-v1-notification-service.md. 1. In docs/design-decisions.md section 8, add these rules under the state table: "Snoozing a rule that is already SNOOZED returns 409. Re-arm and an expired snooze both clear snoozedUntil. Symbols are case insensitive (btc works) and stored in upper case." 2. In AlertController, document the error responses with springdoc annotations so Swagger UI lists them: 400 and 201 on create, 404 on get and delete, 400, 404, and 409 on snooze, 404 and 409 on re-arm. Each error response uses the ProblemDetail schema. No behavior change. 3. Check in Swagger UI that the 409 on re-arm no longer shows as "Undocumented". Run ./mvnw verify. Log this in prompts/followups.md.
Result: Section 8 has the three rules, AlertController documents every success and error code with @ApiResponse (errors as ProblemDetail), Swagger UI shows the re-arm 409 as documented, and ./mvnw verify passes.

## 2026-12-10 during 06-v1-tests.md
Instruction: Planner note for prompt 06, then do prompts/06-v1-tests.md. For the Coinbase tests in the price service: do not add any test library. Use the JDK's built in com.sun.net.httpserver.HttpServer on a random local port, serve the saved fixture files from src/test/resources/coinbase/, and point the price.coinbase-url setting at it. For the timeout test, have the fake server wait longer than a shortened price.coinbase-timeout (for example 200 ms). Never call the real Coinbase. Log this in prompts/followups.md and include it in the prompt 06 commit.
Result: The price service Coinbase tests use a JDK HttpServer on a random port that serves the saved fixtures, with price.coinbase-timeout set to 200 ms and a slow mode for the timeout test. No test library was added for this.

## 2026-12-10 during 07-refactor-price-and-messaging.md
Instruction: Planner note for prompt 07, then do prompts/07-refactor-price-and-messaging.md. Keep these names and signatures exactly as they are at v1, so the version 1 unit and consumer tests pass without edits: PriceUpdateListener and AlertTriggeredListener keep their class names and packages, and stay the @RabbitListener beans. The entry method stays public void onMessage(Message message, Channel channel). In version 2 it can be the final template method in the base consumer in common, inherited by both listeners. PriceService, AlertService, and NotificationService keep their packages and public methods. Also check that git diff --stat v1 -- '*/src/test' is empty at the end, or list in the step report every test file you had to change and why. Log this in prompts/followups.md and include it in the prompt 07 commit.
Result: The listeners and the three services keep their names, packages, and public methods. Each listener keeps its @RabbitListener onMessage(Message, Channel) as a one line call into the final template method consume in EventConsumer, because Spring AMQP 4 could not resolve a queue name expression on an inherited method. git diff --stat v1 -- '*/src/test' is empty.

## 2026-12-10 during 08b-ui-polish.md
Instruction: Planner answer: save everything between the two lines below as prompts/08b-ui-polish.md, then do that prompt. Log this in prompts/followups.md. Commit the prompt file with the rest of this step.
Result: Saved prompts/08b-ui-polish.md and did it: the frontend-design skill is copied, Ero approved the design plan (sentence case labels, a throwaway in memory database for the screenshots), and the live page, two screenshots, and section 9 are updated.

## 2026-12-10 during 09-final-docs.md
Instruction: Planner answer before prompt 09: save everything between the two lines below as prompts/README.md, word for word. Log this in prompts/followups.md. Include it in the prompt 09 commit, and link it from the README "Docs" list. Then do prompts/09-final-docs.md.
Result: Saved prompts/README.md word for word, linked it from the README Docs list, and did prompt 09.

## 2026-12-11 during 08c-ui-impeccable.md
Instruction: Planner answer: save everything between the two lines below as prompts/08c-ui-impeccable.md, then do that prompt. Log this in prompts/followups.md. Commit the prompt file with the rest of this step.
Result: Saved prompts/08c-ui-impeccable.md and did it: the impeccable skill is copied with its license and notice, Ero approved the design plan (harbor header, coin tiles, Bricolage Grotesque and Public Sans), and the live page, two screenshots, and section 9 are updated.

## 2026-12-11 during 08c-ui-impeccable.md
Instruction: Stop the Maven build. The wifi here is too slow for the first Maven download on this Mac. This step only changed static page files, screenshots, and docs, with no Java or test changes, so skip ./mvnw verify and the -Pacceptance run for this step. In the step report, mark those two Done when items as SKIPPED with that reason. Run the git diff checks, delete the demo rules, stop the stack, then commit and push. CI on GitHub will run the unit tests after the push. Log this instruction in prompts/followups.md.
Result: Stopped the Maven build, skipped ./mvnw verify and the acceptance run for this step, ran both git diff checks (both empty), deleted the demo rules, and stopped the stack.

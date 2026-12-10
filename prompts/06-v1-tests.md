# Prompt 06: version 1 tests and the v1 tag

## Goal

Write the unit tests for every module and the acceptance tests against the running system, record the version 1 line counts, and tag `v1`. After this prompt, the `acceptance-tests` module is frozen.

## Read first

* `CLAUDE.md`
* `docs/design-decisions.md` sections 12 and 13
* `docs/use-cases.md`
* Skills `pattern-refactor`, `rabbitmq-conventions`, `spring-boot-4-notes`

## Tasks

1. Unit tests in each service. Get `PriceService`, `AlertService`, and `NotificationService` from a Spring test context (`test` profile, no web server, mocked `RabbitTemplate`), and call only their public methods. Do not build them with `new`. Their constructors change in version 2 and these tests must keep passing without edits. Cover every unit case in section 13 that version 1 code can reach. Coinbase is tested with the saved fixtures and a mock HTTP server, never the real API.
2. Consumer tests: call each listener method directly with a built `Message` and a mocked `Channel`, and check ack or reject.
3. REST tests for the alert controller: every success and error code in section 8.
4. Acceptance tests in the `acceptance-tests` module, every required case in section 13. Use the sample values from prompt 03. Match notifications by `alertId`, because the demo database may already hold older notifications. Each test removes the rules it creates.
5. Update `docs/use-cases.md`: replace "added in prompt 06" with the real test names.
6. Create `docs/refactoring-summary.md` with "Version 1 line counts": a table of every main source file in every module with its line count, using the multi module command from the `pattern-refactor` skill. Add one line saying the numbers were taken at tag `v1`.
7. Commit with the commit protocol. Then `git tag v1` and `git push origin v1`.

## Done when

* `./mvnw verify` passes with no Docker running.
* With the demo stack up, `./mvnw verify -Pacceptance` passes. Stack stopped after.
* Every use case lists at least one test.
* The tag `v1` exists locally and on GitHub.

## Stop

Print the step report and follow the commit protocol in `CLAUDE.md`, then the tag step above.

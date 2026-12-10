# Prompt 08: refactor the alert service, finish version 2, tag v2

## Goal

Move rule checks into Strategy classes, rule creation into a Factory, and the alert lifecycle into State classes. `AlertService` becomes a thin Facade. Make the Observer roles clear in code. Then record line counts and tag `v2`.

## Read first

* `CLAUDE.md`
* `docs/design-decisions.md` sections 3, 8, 11, 12
* Skill `pattern-refactor`

## Tasks

1. Strategy: an `AlertRule` interface with one method that checks a price event, and three classes: price above, price below, percent drop. Percent drop does the exact decimal math from section 8.
2. Factory: `AlertRuleFactory` turns a type and threshold into the right rule, and rejects bad input with a clear exception that the controller maps to 400. It is used when a rule is created and when a saved alert is checked.
3. State: an `AlertState` interface and three classes. Each decides whether it checks prices and which of trigger, snooze, re-arm, and snooze expiry it allows. The alert delegates to its current state. Not allowed actions still return 409. Delete the if statements on the state field.
4. Facade: `AlertService` keeps its package and public methods. Its methods become short calls to the factory, the rules, the states, the repository, and the publisher. Add the Facade header.
5. Observer: make the roles clear. The shared event publisher is the subject side (it publishes and does not know who listens). The consumers are the observers. Add the Observer header Javadoc to the publisher and to both consumers, and name the pattern in a short comment where each service declares its subscription.
6. Delete any leftover version 1 code paths in all modules. Check `PriceService` and `NotificationService` are thin and clean too.
7. Pattern header Javadoc on every class in these patterns.
8. Unit tests: each rule with exact boundaries, the factory for each type and for bad input, each state with every allowed and not allowed action, and the facade wiring.
9. Add "Version 2 line counts" to `docs/refactoring-summary.md`, same table shape, with one line saying the numbers were taken at tag `v2`.
10. Commit with the commit protocol. Then `git tag v2` and `git push origin v2`.

## Done when

* `git diff --stat v1 -- acceptance-tests` prints nothing.
* `./mvnw verify` passes.
* With the demo stack up, `./mvnw verify -Pacceptance` passes. Stack stopped after.
* Every class in a counted pattern has its header.
* The tag `v2` exists locally and on GitHub.
* "Notes for Ero" lists each of the seven patterns plus Facade with its main class file path.

## Stop

Print the step report and follow the commit protocol in `CLAUDE.md`, then the tag step above.

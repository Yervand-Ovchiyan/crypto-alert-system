# Prompt 02: context, requirements, and use cases

## Goal

Write the project context, the requirements, and the use cases before any business logic. The acceptance tests in prompt 06 are built from these use cases.

## Read first

* `CLAUDE.md`
* `docs/design-decisions.md` sections 1, 3 to 10, 13
* Skills `ero-writing-style` and `plantuml-diagrams`

## Tasks

1. Write `docs/context-and-requirements.md`:
   * Context: what the system does, that it is read only (no trading, no wallets, no money), that it is Part 2 (the distributed app) of a class final, and the three required integrations and where each lives.
   * Functional requirements, numbered FR1 and up. One testable sentence each.
   * Non functional requirements, numbered NFR1 and up: one command to start, each service owns its own data, services only talk through the broker, keeps working when the price API fails (cached prices), runs without the internet in demo mode, sample data is always labeled, prices use exact decimal math, unit and acceptance tests.
2. Write `docs/use-cases.md`. Use IDs UC1 and up. Cover at least: create an alert rule, list and view rules, delete a rule, snooze or re-arm a rule, receive price updates (system actor: scheduler), trigger an alert (system), view live notifications, run in demo mode, handle a broken message (system). For each: actor, preconditions, main flow, alternate flows, postconditions, requirement IDs covered, and "Acceptance tests: added in prompt 06".
3. Draw `docs/uml/use-cases.puml`, render it, and embed it at the top of `docs/use-cases.md`.

## Done when

* Both docs exist and every FR is covered by at least one use case.
* The diagram renders and is readable.
* The dash check from `ero-writing-style` finds nothing in the files you wrote.

## Stop

Print the step report and follow the commit protocol in `CLAUDE.md`.

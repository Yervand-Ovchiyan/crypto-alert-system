# Prompt 09: final docs and UML

## Goal

Write the remaining submission docs and diagrams from the code that is really in the repo at `v2`. Part 2 is graded on boundaries, communication flow, data responsibilities, and the reason for the architecture, so those get the most care.

## Read first

* `CLAUDE.md`
* `docs/design-decisions.md` sections 3, 6, 10, 11, 12, 14
* `docs/refactoring-summary.md`
* Skills `ero-writing-style` and `plantuml-diagrams`

## Tasks

1. UML in `docs/uml/`, rendered to PNG:
   * `deployment.puml`: the four containers, ports, volumes, exchanges, and queues
   * `sequence-message-flow.puml`: one poll from the scheduler, through Coinbase, the price event, the alert check, the alert event, the notification, to the page
   * `class-alert-v1.puml` and `class-alert-v2.puml` (read the version 1 code from tag `v1` in a temporary worktree, then remove it)
   * `class-price-v2.puml`: Adapter and Proxy
   * `class-common-messaging.puml`: the base consumer, the publisher, the two consumers
   * `state-alert.puml`: the three alert states and the actions between them
2. `docs/architecture.md` with these sections: service boundaries (the table from section 3), communication flow (numbered steps matching the sequence diagram, with exchange, routing key, and queue at each hop), data responsibilities (what each database holds and why no service reads another's), failure handling (cached prices, dead letter queues, duplicate events), why this architecture and why RabbitMQ, and what was rejected and why (from section 14). Embed the diagrams.
3. `docs/design-patterns.md`: a table with pattern, role, main file paths (real links), and why it fits. Then how the patterns were chosen. Then Facade as the backup. Then "Also present, not counted" with Repository, Singleton, Publish Subscribe Channel, Dead Letter Channel, and Idempotent Receiver, naming the *Enterprise Integration Patterns* book.
4. `docs/refactoring-summary.md`: keep the two line count tables. Add "Before, after, benefit" for each change (price source, caching, consumers, rule checks, rule creation, alert lifecycle, alert service facade, observer roles). Add the total comparison, and that the acceptance tests did not change between `v1` and `v2`.
5. Finish `README.md`: what it is (read only, no trading), requirements (Docker Desktop), live and demo commands, the URL list, how to run unit and acceptance tests, a short "How to see the message flow" guide for the RabbitMQ page, the CI badge, and a "Docs" list linking every doc, `requests.http`, and `prompts/`.

## Done when

* Every diagram renders and its names match the code.
* Every file path in `docs/design-patterns.md` exists.
* All links work.
* The dash check from `ero-writing-style` finds nothing in any `.md` file.

## Stop

Print the step report and follow the commit protocol in `CLAUDE.md`.

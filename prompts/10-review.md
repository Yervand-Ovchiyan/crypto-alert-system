# Prompt 10: final review

## Goal

Check the repo the way the grader will see it: read the code, run it from a fresh clone, and read the docs. Fix what is wrong.

## Read first

* `CLAUDE.md`
* All of `docs/`
* Skills `ero-writing-style`, `pattern-refactor`, `rabbitmq-conventions`

## Tasks

1. Fresh clone: run `docker compose down -v` in this folder first. Clone the GitHub repo into a temporary folder outside this one and follow the README exactly. Run the unit tests, the live stack, the demo stack, and the acceptance tests. Use the live page, Swagger UI, and the RabbitMQ page as the README describes. Note every step that fails or is unclear. Stop the stack and delete the temporary folder after.
2. Code read across all modules: long methods, unclear names, unused code, unused imports, missing pattern headers, comments that repeat code, leftover version 1 paths, any `double` used for money, any string literal exchange or queue names outside `MessagingNames`. Fix them without changing behavior.
3. Boundary check: no service module depends on another service module (only on `common`), and no service touches another service's database.
4. Docs read: check every doc against the code. Fix wrong names, paths, ports, or numbers. Run the dash check and the banned word scan on every `.md` file and every comment.
5. Check the app and docs never describe it as trading, investing, or financial advice, and that sample prices are always labeled.
6. Check that the latest GitHub Actions run passed. If the `gh` command is not available, ask Ero to look at the Actions tab and tell you.
7. If line counts changed because of fixes, update the version 2 table and say so in the summary.

## Done when

* The README works from a fresh clone with no extra steps.
* `./mvnw verify` passes, and `./mvnw verify -Pacceptance` passes against the demo stack.
* The acceptance tests are still unchanged since `v1`.
* The checks in tasks 2 to 5 find nothing.
* The step report lists every fix made.

## Stop

Print the step report and follow the commit protocol in `CLAUDE.md`. If fixes changed code after `v2`, say so in the report. Do not move the `v2` tag. Ero decides whether to add a `v2.1` tag.

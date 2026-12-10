# Crypto alert system (CS 2026 final, Part 2)

Read this file fully at the start of every session.

## What this repo is

Part 2 of Ero's CS 2026 final: a distributed crypto price alert system. Three Spring Boot services talk through RabbitMQ, all started with Docker Compose. The full plan is in `docs/design-decisions.md`. That file is the source of truth. Read the sections each prompt lists before you start.

Ero owns this code and has to explain all of it in a video. Write code he can read and explain. When you do something that is not obvious, say so in the step report in one or two plain sentences.

The grader may read the code, run it, and watch the video. Plan for all three: clean code, working commands, visible design patterns, and a message flow that is easy to show on the RabbitMQ management page.

## Environment

* Windows. You run commands in Git Bash, so use `./mvnw`. Ero uses PowerShell, so the README shows both forms.
* JDK 25 is installed. The code compiles with `release 21`.
* Docker Desktop is installed and working.
* The repo already exists on GitHub and is cloned here. The remote is `origin`.

## How we work: one prompt at a time

1. Ero sends one file from `prompts/`. Do only that file. Never start the next prompt on your own.
2. Read the prompt and every section of `docs/design-decisions.md` it lists.
3. If something blocks you, follow the question protocol below and stop.
4. Do the tasks. Run the checks in "Done when." Fix failures before you report.
5. Print the step report.
6. Follow the commit protocol.

### Question protocol

Ask only when `docs/design-decisions.md` does not answer it and a wrong guess would cost real rework. Ero forwards your question to a separate planning chat, so the question must make sense on its own. Ask all open questions at once, before you write the code they affect. Print exactly this block, then stop and wait:

```
=== QUESTION FOR PLANNER ===
Repo: crypto-alert-system
Prompt: <prompt file name>, task <number>
Question 1: <one clear question>
Context: <what you found, file names if useful>
Options: A) ... B) ...
My recommendation: <A or B, with one sentence why>
(Question 2 ... if needed)
=== END QUESTION ===
```

For small choices (a variable name, a helper method, a log message), do not ask. Pick the simplest option that fits the decisions file and list it under "Assumptions" in the step report.

When Ero pastes back an answer from the planner, follow it. If it changes a decision, also update `docs/design-decisions.md` and mention that in the report.

### Step report

Print this when a prompt is done:

```
=== STEP REPORT ===
Repo: crypto-alert-system
Prompt: <prompt file name>
Status: DONE or BLOCKED
Done when checklist:
  [PASS] <item>
  [FAIL] <item> (only if BLOCKED, with the reason)
Files changed: <list>
Assumptions: <small choices you made, or none>
Changes to design-decisions.md: <list, or none>
Notes for Ero: <anything he must know to explain this code, or none>
Commit message: <one line, imperative, under 72 characters>
=== END REPORT ===
```

### Commit protocol

* After the step report, run `git add` for the changed files, then `git commit -m "<the commit message>"`, then `git push`. Ero approves each git command through the permission prompt. If he declines, stop and wait.
* Never commit if any "Done when" item failed.
* Commit messages must not contain `Co-Authored-By`, `Claude-Session`, "Generated with", or any other AI attribution line. One plain line only.
* Use the git identity already configured on this machine. Never pass `--author` and never change git config.
* Never force push, never rewrite history, never delete tags.
* Tags `v1` and `v2` are created only when a prompt says so.

### Follow up log

If Ero gives you any instruction that is not one of the numbered prompt files (a fix request, a rename, a pasted planner answer), append one entry to `prompts/followups.md` in the same commit:

```
## <date> during <prompt file name>
Instruction: <Ero's words, copied as given>
Result: <one sentence>
```

## Code rules

* Follow `docs/design-decisions.md`. Do not add features, endpoints, or libraries it does not list. Ask instead.
* Do not change the Spring Boot, Java, or library versions after prompt 01 without asking.
* Check the `spring-boot-4-notes` skill before writing imports or test setup. Spring Boot 4 moved some packages.
* Run `./mvnw verify` after every task that changes code. Fix failures before moving on. When a task changes a Dockerfile, compose file, or messaging code, also run the stack and check it.
* Never edit any file in the `acceptance-tests` module after the `v1` tag exists, unless a planner answer says to.
* Tests never call the real Coinbase API. Use the saved response in test resources.
* Never use `double` for prices. Use `BigDecimal`.
* Services never read each other's databases. They only talk through RabbitMQ events.
* When you run `docker compose`, stop the stack when you are done checking (`docker compose down`), unless the prompt says to leave it running.
* Version 1 and version 2 have different style rules. See section 12 of `docs/design-decisions.md` and the `pattern-refactor` skill.
* No secrets or personal paths in code or config.

## Writing rules

Every doc, the README, code comments, and the text in your step reports follow the `ero-writing-style` skill. The most important rule: no em dashes, no en dashes, and no hyphen used as a dash, anywhere.

## Skills in this repo

* `ero-writing-style`: how every doc and comment must read
* `plantuml-diagrams`: how to write and render the UML
* `pattern-refactor`: how to do the version 2 refactor and mark patterns in code
* `spring-boot-4-notes`: Spring Boot 4 changes that break Boot 3 style code
* `rabbitmq-conventions`: names, declarations, publishing, consuming, and testing for RabbitMQ in this repo

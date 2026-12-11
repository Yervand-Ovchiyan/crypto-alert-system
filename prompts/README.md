# How the prompts were made

I built this app with AI, the way the assignment allows. The work happened in three steps.

1. Brainstorm. In a chat with Claude, I picked the app idea, the three services, RabbitMQ, the Coinbase API, and the seven design patterns.
2. Planning. In a second chat with Claude, I went through every open decision one at a time. Claude gave a recommendation and the reason, and I made the call. The decisions are in `docs/design-decisions.md`. Claude then wrote the numbered prompts in this folder from those decisions.
3. Building. Claude Code built the system in this repo, one prompt at a time. After each prompt it printed a step report. I read it, and Claude Code committed under my name after I approved.

## The files

* `01` to `10`: the planned prompts, in order.
* `08b-ui-polish.md`: added after prompt 08, to make the live alerts page clean and easy to follow in the video.
* `08c-ui-impeccable.md`: added after prompt 10, to give the live alerts page real color and a clearer new alert moment.
* `followups.md`: every extra instruction I gave Claude Code outside the numbered prompts, like answers to its questions and small fixes.

## Rules Claude Code followed

`CLAUDE.md` in the repo root holds the standing rules: run the tests after every step, ask before guessing on a big decision, never call the real Coinbase API in tests, and never change the acceptance tests after the `v1` tag. The skills in `.claude/skills/` hold the writing style, the diagram setup, the refactor rules, the Spring Boot 4 notes, and the RabbitMQ conventions. The `frontend-design` skill is Anthropic's official skill, copied with its Apache 2.0 license. The `impeccable` skill by Paul Bakaus is copied with its Apache 2.0 license, and I used it for the final design pass.

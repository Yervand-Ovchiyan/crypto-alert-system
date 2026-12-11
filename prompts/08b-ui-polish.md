# Prompt 08b: UI polish for the live alerts page

## Goal

Make the notification page look clean, calm, and designed by a person, and make it easy to follow in a screen recording. No Java changes and no API changes.

## Read first

* `CLAUDE.md`
* `docs/design-decisions.md` sections 1, 5, 9
* Skill `ero-writing-style`

## Part A: add the design skill

Copy Anthropic's official frontend-design skill from https://github.com/anthropics/skills (folder `skills/frontend-design`) into `.claude/skills/frontend-design/`, with `SKILL.md` and its license file exactly as they are. Read it and follow it. Where it conflicts with the brief below, the brief wins.

## Design brief

* Subject: the live alert feed of a read only crypto price alert system. The audience is a professor watching a screen recording, and a user waiting for alerts. The page's main job is to make each new alert easy to notice and its source label easy to understand.
* It must not look like a trading app: no green and red candle look, no neon on black, no ticker tape, no "to the moon" tone.
* Look: clean, calm, restrained, and not AI generated. Avoid indigo or violet buttons, identical rounded cards with soft grey shadows, gradients, emoji, ALL CAPS labels, and meta text joined with middle dots.
* One memorable element only: the moment a new alert arrives. Everything else stays quiet.
* Fonts: no CDN or external font URLs, so the page works offline in demo mode. Use a well chosen system font stack, or bundle one open license font file with its license.

## Changes

1. A short header: the system name and one plain line saying what the page shows.
2. A live status line: when the page last refreshed, and a clear message if the notification service cannot be reached.
3. Each alert row shows the coin, the message, the time (the exact time on hover), and the source label. LIVE, CACHED, and SAMPLE each have their own look, and a small legend says what each one means.
4. New alerts stand out for a few seconds when they arrive.
5. A short note when any shown alert is SAMPLE, saying the prices come from the demo script.
6. The empty state keeps the Swagger UI link and explains the first step in one sentence.
7. A footer with plain links to Swagger UI (http://localhost:8082/swagger-ui.html), the prices endpoint (http://localhost:8081/prices/latest), and the RabbitMQ page (http://localhost:15672). Links only, no calls to those services from the page.
8. Respect prefers-reduced-motion, keep visible keyboard focus, and work at phone width.

## Rules

* Only change files in `notification-service/src/main/resources/static/` (plus a font file and its license if you bundle one), the skill folder, and the docs listed below.
* Plain HTML, CSS, and JavaScript. No libraries, no build step. Keep using textContent for server text.
* Page text follows `ero-writing-style`.

## Steps

1. Do Part A.
2. Look at the current page on the demo stack. Write the design plan the skill asks for: 4 to 6 named colors with hex values, fonts, an ASCII wireframe, and the one memorable element. Review it against the brief. Print the plan and STOP. Ero approves it or sends changes.
3. After approval, build it. Run the demo stack, create the three demo rules from section 4, and watch the alerts arrive in the browser pane. Fix what looks off.
4. Save two screenshots to `docs/screenshots/`: `empty.png` (no alerts yet) and `alerts.png` (all three demo alerts shown).
5. Update `docs/design-decisions.md` section 9 to describe the new page.

## Done when

* `./mvnw verify` passes.
* `git diff --stat v2 -- '*/src/main/java'` prints nothing.
* `git diff --stat v1 -- acceptance-tests` prints nothing.
* The two screenshots exist and look right.
* The dash check finds nothing in the files you changed.
* The demo rules are deleted and the stack is stopped.

## Stop

Print the step report and follow the commit protocol in `CLAUDE.md`.

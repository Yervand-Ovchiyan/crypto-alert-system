# Prompt 08c: make the live alerts page look polished with Impeccable

## Goal

The live alerts page is calm but still looks grey and plain. Make it look confident and alive, still clean, using the Impeccable design skill. No Java changes and no API changes.

## Part A: add the skill

1. Clone https://github.com/pbakaus/impeccable into a temporary folder outside this repo. Copy its `.claude/skills/impeccable` folder into `.claude/skills/impeccable/`, unchanged, and copy the repo's license file into that folder too. It is Apache 2.0. If the license is not Apache 2.0 or the copy fails, stop and ask. Delete the temporary folder.
2. Read the skill. For this prompt it replaces the frontend-design skill. Where they differ, follow Impeccable. Where Impeccable conflicts with the brief below, the brief wins.
3. In prompts/README.md, under "Rules Claude Code followed", add one sentence: "The `impeccable` skill by Paul Bakaus is copied with its Apache 2.0 license, and I used it for the final design pass."

## Brief

* It is a live monitoring page for a read only alert system. It should feel alive and trustworthy, with real color and clear hierarchy, and be easy to follow in a screen recording.
* It must not look like a trading app: no green and red candle look, no neon on black, no ticker tape.
* Give each coin (BTC, ETH, SOL) a clear identity in the row, and make the moment a new alert arrives stand out more than it does now.
* Keep every feature from section 9 of docs/design-decisions.md, including the source labels, legend, sample note, empty state, and footer links.
* No CDN or external font URLs, so the page works offline in demo mode. You may bundle up to two open license font files in static/ with their license files.
* Still avoid generic AI looks: indigo or violet buttons, identical cards with soft grey shadows, decorative gradients, emoji, ALL CAPS labels.

## Steps

1. Run the demo stack. Run Impeccable's critique on the current page and print the scores.
2. Write a short plan using Impeccable's bolder, colorize, typeset, and delight guidance: colors with hex values, fonts, and what changes. Print the critique and the plan, then STOP for approval.
3. After approval, build it. Raise the ?v= number on the CSS and JS links in index.html. Then run Impeccable's polish pass.
4. Create the three demo rules from section 4 and watch the alerts arrive in the browser pane. Check phone width, reduced motion, and keyboard focus.
5. Replace docs/screenshots/empty.png and docs/screenshots/alerts.png.
6. Update section 9 of docs/design-decisions.md to match the new look.

## Done when

* ./mvnw verify passes.
* git diff --stat v2 -- '*/src/main/java' prints nothing, except the one line Locale fix in PriceService.java from the prompt 10 review.
* git diff --stat v1 -- acceptance-tests prints nothing.
* With the demo stack up, ./mvnw verify -Pacceptance still passes.
* The two screenshots are updated and look right.
* The demo rules are deleted and the stack is stopped.

## Stop

Print the step report and follow the commit protocol in CLAUDE.md.

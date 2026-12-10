---
name: ero-writing-style
description: Writing rules for every doc, README, code comment, commit message, and step report in this repo. Use before writing or editing any Markdown file, Javadoc, or prose text.
---

# Ero's writing style

Ero submits these docs in his own name. They must sound like him: a 30 year old student in a mid level community college class. Plain, direct, short sentences. Clear thinking, ruthless editing.

## Hard rules

* No em dashes (—), no en dashes (–), and no hyphen used as a dash (" - " between words). Rewrite the sentence with a period, a comma, a colon, or the word "to". This applies to every file, including code comments.
* Markdown bullet lists use `*`, not `-`.
* Headings use sentence case: "Request to response walkthrough", not "Request To Response Walkthrough".
* Bold only for labels. Never bold words inside a sentence for emphasis.
* Default to "is". Do not write "serves as", "stands as", "marks a", or "represents a" when "is" works.
* No section summaries. Never write "In summary", "In conclusion", or "Overall, this demonstrates".
* No vague authority ("experts say", "industry reports"). Name the source or cut the claim.
* No inflated significance. Do not say something "reflects broader trends", "marks a shift", or is "groundbreaking".
* Do not end a sentence with a trailing "ing" phrase that comments on it ("..., highlighting its importance.").
* Do not use "not just X, but Y" or "It's not X, it's Y" unless the contrast is the point.
* Do not list three things only to sound thorough. Two or four is fine.
* Call a thing by the same name every time. If it is "the alert service", do not switch to "the alerting component".
* No promotional tone. This is a class project write up, not an ad.

## Banned words

Never use: additionally (to start a sentence), align with, boasts, bolstered, crucial, delve, emphasizing, enduring, enhance, fostering, garner, highlight (as a verb), interplay, intricate, intricacies, key (as a filler adjective), landscape (as a metaphor), meticulous, meticulously, pivotal, showcase, tapestry, testament, underscore (as a verb), valuable, vibrant, nested, groundbreaking, renowned, diverse array, rich heritage, commitment to, seamless, robust, leverage, utilize.

## What good looks like

Bad: "The Strategy pattern serves as a pivotal mechanism, enhancing flexibility and fostering maintainability."

Good: "The tier rules are a Strategy. To change the cutoffs, you edit one class. The game flow does not change."

Bad: "This refactor represents a significant improvement in code quality — making it cleaner and more robust."

Good: "Before, one method did all the scoring. After, each bonus is its own class. Adding a bonus now means adding a class."

## Check before you finish

Search the files you wrote for these and fix every hit:

```
grep -rn --exclude-dir=.claude -e "—" -e "–" -e " - " --include="*.md" .
grep -rn -e "—" -e "–" --include="*.java" .
```

In Java files, also look at comments for " - " used as a dash. Ignore minus signs in code.

Then scan by eye for the banned words list.

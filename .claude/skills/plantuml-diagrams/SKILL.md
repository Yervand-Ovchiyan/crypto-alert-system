---
name: plantuml-diagrams
description: How to write, render, and embed the UML diagrams for this repo with PlantUML. Use when a prompt asks for any diagram, or when code changes make an existing diagram wrong.
---

# PlantUML diagrams

## Where files go

* Sources: `docs/uml/<name>.puml`
* Rendered images: `docs/uml/<name>.png`, next to the source
* Commit both. GitHub does not render PlantUML, so the docs embed the PNG.

Use lowercase file names with hyphens: `use-cases.puml`, `class-v1.puml`, `class-v2.puml`, `sequence-submit-answer.puml`.

## Rendering

PlantUML needs Java (installed). To avoid needing Graphviz, start every diagram with the Smetana layout:

```
@startuml
!pragma layout smetana
...
@enduml
```

Sequence diagrams do not need the pragma, but it does no harm.

Get the jar once and keep it out of git:

```
mkdir -p tools
curl -L -o tools/plantuml.jar https://github.com/plantuml/plantuml/releases/latest/download/plantuml.jar
```

If that URL fails, open https://github.com/plantuml/plantuml/releases, download the newest main jar, and save it as `tools/plantuml.jar`. Make sure `tools/` is in `.gitignore`. Render all diagrams:

```
java -jar tools/plantuml.jar -tpng docs/uml/*.puml
```

Open each PNG and check it is readable: no overlapping labels, no cut off boxes. If a diagram is too crowded, split it into two.

## Content rules

* Class and method names in diagrams must match the real code exactly. After a refactor, regenerate the diagrams from the code that is really there.
* Show pattern roles with stereotypes, for example `class StreakBonus <<Decorator>>` and `interface ScoreRule <<Component>>`.
* Leave out getters, setters, and framework noise. Show the classes and methods that explain the design.
* Every diagram gets a `title` line.
* Text inside diagrams follows the `ero-writing-style` skill too.

## Embedding

In Markdown docs, embed with a relative path and one plain sentence before it saying what the diagram shows:

```
The class diagram below shows the scoring decorators after the refactor.

![Version 2 class diagram](uml/class-v2.png)
```

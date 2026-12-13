# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Master's thesis repository: a tool that supports relational database design across the **conceptual** (ER model, INFO0009 notation at ULiège), **logical** (relational model) and **physical** (SQL/DDL) phases, and propagates design decisions between them. Research question: *"How can we facilitate database design at every level (conceptual, logical, and physical) by propagating the effects of each informed decision from one level to the others?"*

The chosen technology is a **VS Code extension with a language server** around a custom DSL, **RDML** (Relational Database Modelling Language). A fork of bigER (remote `bigER`, branch `bigER-extension`) was used to try out extensibility; see `research/tool-research.md` for the reasoning.

## Current state

The project is being scaffolded on the `extension-scaffold` branch. `extension/` holds the VS Code extension (still mostly the Yeoman template); `webview/`, `docs/` and `.vscode/` are empty placeholders, and so is the root `package.json`. `rdml/rdml.ebnf` covers the conceptual layer only, in ISO/IEC 14977 notation (the editor's EBNF extension lints it); spec gaps it had to decide are marked `GAP n`. When you add build steps (webview, root workspace), update this file with their build, lint and test commands.

### Language server (`language-server/`)

Xtext 2.36 + Sprotty server 1.2.0 + ELK 0.10, Java 21 toolchain, Gradle 9 wrapper, Java only (no Xtend). Architecture modelled on upstream bigER. Versions live in `gradle/libs.versions.toml`; Xtext is capped below 2.37 and ELK below 0.11 by Sprotty 1.2.0, so upgrade them together. Shared build settings live in the convention plugin `buildSrc/src/main/groovy/rdml.java-conventions.gradle`, not in per-subproject blocks.

- `io.github.lukaeichten.rdml`: the language (grammar `Rdml.xtext`, MWE2 workflow `GenerateRdml.mwe2`, validation, scoping); no LSP/diagram dependencies.
- `io.github.lukaeichten.rdml.ide`: LSP services, Sprotty diagram server (`ide.diagram`), launchers (`ide.launch`).
- `Rdml.xtext` is still a **placeholder** (just enough RDML to parse `rdml/examples`) and is to be replaced.
- Diagrams: Sprotty injects one `IDiagramGenerator` for every diagram type, so `RdmlDiagramGenerator` only dispatches on the requested type to one generator per view. To add a view, add a constant to `RdmlDiagramType` and register its generator there. Only the conceptual view exists (`ide.diagram.conceptual`): one node with a name label per entity and relationship type, no edges yet, and placed in a row because ELK is not yet bound in `RdmlDiagramModule`.
- Diagram type strings (`RdmlDiagramType`, e.g. `rdml-conceptual`) and element type strings (`ConceptualModelType`, e.g. `node:entity`) are a contract with the client: the extension and webview must use the same strings. Element IDs come from `IdProposals` (`kind_name`, sanitised for DOM/CSS) and are made unique by the `IdCache`.
- Generated code (`src/*/xtext-gen`, `model/generated`) is git-ignored and recreated from the grammar; stubs in `src/main/java` are created once and then hand-maintained.

Commands (run in `language-server/`):

- `./gradlew build`: generate from the grammar, compile, test, and install the server into `extension/server/` (target set by `rdml.extensionServerDir` in `gradle.properties`).
- `./gradlew test` / `./gradlew :io.github.lukaeichten.rdml:test --tests '*RdmlParsingTest*'`: all tests / one test class.
- `./gradlew generateXtextLanguage`: rerun only the Xtext generator.
- `./gradlew runSocketServer [--debug-jvm]`: run the server on TCP port 5008 for debugging.

### Extension (`extension/`)

TypeScript, bundled with webpack. `src/extension.ts` is still the template and does not start a language client yet; when it does, it should launch the server that `./gradlew build` installs into `extension/server/`. Commands (run in `extension/`):

- `npm run compile` / `npm run watch`: bundle once / on change.
- `npm run lint`: ESLint over `src`.
- `npm test`: compile tests and bundle, lint, then run them with `vscode-test`.
- `npm run package`: production bundle (also run by `vscode:prepublish`).

## Layout

- `rdml/language-specification.md`: the normative RDML spec (v0.1 draft). **This is the source of truth.**
- `rdml/rdml.ebnf`: grammar (ISO/IEC 14977 EBNF); it must agree with the spec, including every marked example.
- `rdml/README.md`: TODO list of conceptual constructs not yet specified (weak entities, keys, attribute kinds, relationship attributes, specialisation, ...).
- `research/`: thesis research notes (tool comparison, three-phase design notes).

## Working with the RDML spec

- Examples marked ✅/❌ are normative. If prose and an example disagree, the spec has a bug that must be fixed, not worked around. The grammar and the tests must accept every ✅ and reject every ❌ example.
- Rule IDs (`LEX-01`, `ID-02`, `REL-01`, ...) are used as diagnostic codes in the language server **and** as test names. Every rule must appear in Appendix A (diagnostics catalogue); keep the two in sync when adding or changing rules.
- When writing or generating the grammar, any decision it takes that the spec does not state is a gap in the spec: report it or add it to the spec rather than deciding silently.
- Open decisions are marked `> **TODO**` and collected in Appendix B; sections marked *(draft)* (logical/physical layers, versioning) are not stable.
- Design goals that drive most decisions: G1 INFO0009 notation, G2 human-readable, G3 diff-stable (one canonical serialisation, LF only, sorted declarations), G4 hand edits and comments/remarks survive saves from the graphical editor (the serialiser only rewrites modified declarations).
- Diagram positions are deliberately not stored in `.rdml` files; they live in a separate file.

## Conventions

- Commit messages use Conventional Commits with a scope, e.g. `feat(rdml): ...`, `research(tools): ...`, `refactor: ...`.
- Prose in the spec uses British spelling ("modelling", "serialiser").

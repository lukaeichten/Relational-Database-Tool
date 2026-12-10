# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Master's thesis repository: a tool that supports relational database design across the **conceptual** (ER model, INFO0009 notation at ULiège), **logical** (relational model) and **physical** (SQL/DDL) phases, and propagates design decisions between them. Research question: *"How can we facilitate database design at every level (conceptual, logical, and physical) by propagating the effects of each informed decision from one level to the others?"*

The chosen technology is a **VS Code extension with a language server** around a custom DSL, **RDML** (Relational Database Modelling Language). A fork of bigER (remote `bigER`, branch `bigER-extension`) was used to try out extensibility; see `research/tool-research.md` for the reasoning.

## Current state

There is no code, build system or test suite yet. `extension/`, `docs/` and `.vscode/` are empty placeholders (the `extension-scaffold` branch is where the extension is meant to be set up). `rdml/rdml.ebnf` covers the conceptual layer only, in ISO/IEC 14977 notation (the editor's EBNF extension lints it); spec gaps it had to decide are marked `GAP n`. When you add the scaffold, update this file with the build, lint and test commands.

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

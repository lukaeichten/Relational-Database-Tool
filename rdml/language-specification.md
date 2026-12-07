# Relational Database Modelling Language Specification

- Version 0.1 (draft)
- 7th December 2026

---

## How to read this document

- **Normative** text defines the language. The tool must behave exactly as described.
- **Examples** marked ✅ (valid) or ❌ (invalid) are normative too. If the prose and an example disagree, the spec has a bug that has to be fixed. The EBNF grammar and the test suite must agree with every marked example.
- **Rule IDs** (e.g. `ID-02`) name individual constraints. They are used as diagnostic codes in the language server and as test names. All rules are collected in [Appendix A](#appendix-a-diagnostics-catalogue).
- **Rationale** blocks explain why a decision was taken. They are informative, not normative.
- **TODO** blocks mark decisions that are still open.

Sections marked *(draft)* are not yet stable.

---

## 1 Introduction

The **Relational Database Modelling Language** (RDML) is a declarative domain-specific language that defines database models.
RDML is used to describe relational database models in all three design phases (conceptual, logical, and physical).

Students of the
[INFO0009 Bases de données (organisation générale)](https://www.programmes.uliege.be/cocoon/20262027/cours/INFO0009-2.html)
course at the [University of Liège](https://www.uliege.be/) will use this language to build their entity-relationship
models for the course project and to learn how different design decisions propagate through the design phases.

### 1.1 Goals

1. **G1** RDML supports the notations taught in the INFO0009 course.
2. **G2** RDML is human-readable.
3. **G3** RDML is diff-stable: the serialiser writes model elements in exactly one way, and a small change to the model produces a small diff.
4. **G4** RDML can be edited by hand. Comments and remarks written by hand survive when the graphical editor saves the file.

### 1.2 Non-goals

- RDML does not store the positions of the diagram components of the described model.
  Positions are stored in a separate file.
- Change propagation between the design phases (e.g. a change in the logical layer updating the conceptual layer) is not part of version 0.1.

---

## 2 Notation

The grammar is written in EBNF in the [`rdml.ebnf`](rdml.ebnf) file.
This specification is the source of truth.
The grammar must be consistent with it, including all marked examples.

> When the grammar is generated, check every place where it takes a decision that this document does not state:
> each one is a gap in the specification.

---

## 3 Lexical structure

### 3.1 Encoding and line endings

Files are encoded in plain UTF-8, without a byte-order mark (BOM).

The Line Feed character (LF, U+000A, often written `\n`) begins a new line.

- **LEX-01** (error): A Carriage Return (CR, U+000D) anywhere in the file is an error. This includes CRLF line endings.
- **LEX-03** (error): A byte-order mark (U+FEFF) at the start of the file is an error.

> **Rationale.** A single line-ending convention keeps diffs stable across Windows, macOS and Linux (G3).

> Developers on Windows should configure Git accordingly (e.g. a `.gitattributes` entry `*.rdml text eol=lf`).

### 3.2 Whitespace

Whitespace separates lexical tokens.
Whitespace characters are the space (U+0020), the Line Feed and the tab (U+0009).

- **LEX-02** (warning): Outside string literals, tabs are accepted by the parser but are not part of the canonical form. Inside string literals, tabs are an error ([STR-02](#37-string-literals)). The serialiser replaces them, and the extension offers a quick fix.

> **Rationale.** Developers who edit the file by hand may use an editor that indents with tabs.
> Rejecting the whole file for that would be unfriendly (G4), while the canonical form still stays stable (G3).

### 3.3 Comments

Comments are ignored by the semantics of RDML, but **they are preserved by the tooling**:
a comment written by hand must still be in the file after the graphical editor saves it (G4).

There are two kinds of comments:
- **Line comments** begin with a double slash (`//`) and end at the next Line Feed.
- **Block comments** begin with a slash-asterisk (`/*`) and end with the next asterisk-slash (`*/`).

Comments cannot be nested.

### 3.4 Remarks

Remarks let the modeller add an explanation to a model element.
Unlike comments, remarks are part of the model:
they belong to the element that follows them and are displayed in the graphical editor.

There are two kinds of remarks:

- **Line remarks** begin with a triple slash (`///`) and end at the next Line Feed.
  Whitespace between the triple slash and the first non-whitespace character is ignored.
- **Block remarks** begin with a slash-octothorpe (`/#`) and end with the next octothorpe-slash (`#/`).

Remarks cannot be nested.

The text of a remark never contains a Line Feed.
Both kinds of remarks may be spread over several lines in the file, and the lines are joined into one text by the following rules.

#### 3.4.1 Line remarks spread over several lines

Consecutive line remarks form **one** remark. The Line Feeds between them are not part of the remark text.
The lines are joined with a single space, unless the previous line already ends with a space.
A line remark without content (`///` alone) adds nothing.

✅ Joined with a space:
```rdml
/// Students who are enrolled
/// in at least one course.
entity 'Student' { … }
```
Remark text: `Students who are enrolled in at least one course.`

✅ The previous line ends with a space, so no additional space is added:
```rdml
/// Students who are enrolled␣
/// in at least one course.
```
Remark text: `Students who are enrolled in at least one course.` (`␣` stands for a trailing space.)

✅ An empty line remark adds nothing:
```rdml
/// First part.
///
/// Second part.
```
Remark text: `First part. Second part.`

> **Note.** As a consequence, line remarks cannot contain line breaks or paragraphs. Use a block remark for that.

#### 3.4.2 Block remarks

The text of a block remark is built as follows:

1. Line Feeds directly after `/#` and directly before `#/` are removed.
2. All leading whitespace after each remaining Line Feed is removed.
3. The remaining lines are joined like line remarks: with a single space, unless the previous line already ends with a space. An empty line adds nothing.

✅
```rdml
/#
    Weak entity: a room only exists
      inside a building.
#/
entity 'Room' { … }
```

Remark text: `Weak entity: a room only exists inside a building.`

✅ The same remark on one line:
```rdml
/# Weak entity: a room only exists inside a building. #/
```
Remark text: `Weak entity: a room only exists inside a building.`

> **Note.** As a consequence, a remark cannot contain line breaks, paragraphs or indentation.
> Line remarks and block remarks differ only in how they are written in the file, not in the text they can express.

> **TODO** — Decide whether the space before `#/` in a one-line block remark (`/# text #/`) is part of the remark text or removed. The example above assumes it is removed (trailing whitespace of the remark is trimmed).

#### 3.4.3 Attachment

A remark belongs to the next declaration in the same block. Every declaration that has an identifier can carry a remark:

- aggregates,
- entities,
- attributes,
- relationships,
- roles (the participant line that declares the role).

Later versions may add further declarations to this list.

Any number of Line Feeds may separate a remark from its declaration.

✅ Remarks on a relationship and on a role:
```rdml
/// Who supervises whom.
relationship 'Supervision' {
    /// Every employee has at most one supervisor.
    'Employee' 0:1 'is supervised by';
    'Employee' 0:N 'supervises';
}
```

- **REM-01** (error): A remark that is not followed by a declaration in the same block is an error. This applies both at the end of a block and at the end of the file.

❌ Remark at the end of a block:
```rdml
entity 'Student' {
    attribute 'name';
    /// This remark has no attribute after it.
}
```

❌ Remark at the end of the file:
```rdml
entity 'Student' {
    attribute 'name';
}
/// Nothing follows this remark.
```

> **TODO** — Decide:
> - what happens with two separate remarks before the same declaration (e.g. a group of line remarks, an empty line, then a block remark). Are they concatenated, or is it an error?
> - whether a comment may appear between a remark and its declaration;
> - whether remarks are copied into the logical and physical layers.

### 3.5 Mixing comments and remarks

The first opening delimiter determines what follows.
Everything until the matching closing delimiter is content, even if it looks like another delimiter.

| Input | Result |
|---|---|
| `// /// text` | line comment, content `/// text` |
| `/// // text` | line remark, content `// text` |
| `//// text` | line remark, content `/ text` |
| `/* /# */` | block comment, content `/#` |
| `/# /* #/` | block remark, content `/*` |
| ❌ `/* */ */` | syntax error: the second `*/` has no opening `/*` |
| ❌ `/# #/ #/` | syntax error: the second `#/` has no opening `/#` |
| ❌ `/* /# */ #/` | syntax error: the block comment ends at the first `*/`, and the `#/` has no opening `/#` |

> **Note.** Because `////` starts a remark, a developer who comments out a remark by typing `//` *without* a space in front of `///` gets a remark whose content starts with `//`.
> VS Code's *Toggle Line Comment* inserts `// ` with a space, so the shortcut is safe, but typing it by hand is not.

### 3.6 Quoted identifiers

Identifiers begin and end with an apostrophe (`'`).
They are also called *quoted identifiers*.

- **ID-01** (error): An identifier must start with an ASCII letter (`A`–`Z`, `a`–`z`).
- **ID-02** (error): After the first character, an identifier may only contain ASCII letters, digits (`0`–`9`), the space character, hyphens (`-`) and underscores (`_`). Letters with accents or other non-ASCII characters are not allowed.
- **ID-03** (error): The empty identifier `''` is not allowed.
- **ID-04** (error): An identifier must not contain two or more consecutive spaces.
- **ID-05** (error): An identifier must not end with spaces.

The apostrophe cannot be escaped inside an identifier.

Identifiers are **case-sensitive**: `'Employee'` and `'employee'` are two different identifiers.

| Identifier | Valid? | Reason |
|---|---|---|
| `'Student'` | ✅ | |
| `'Entity A'` | ✅ | spaces are allowed |
| `'first-name'` | ✅ | |
| `'room_2'` | ✅ | |
| `' Entity A'` | ❌ | ID-01: starts with a space |
| `'Entity  A'` | ❌ | ID-04: two consecutive spaces |
| `'Entity A '` | ❌ | ID-05: identifier ends with space |
| `'2nd floor'` | ❌ | ID-01: starts with a digit |
| `'Étudiant'` | ❌ | ID-01: `É` is not an ASCII letter |
| `'Année'` | ❌ | ID-02: `é` is not allowed |
| `'O''Brien'` | ❌ | the apostrophe cannot be escaped |
| `''` | ❌ | ID-03 |

> **Rationale.**
> - *Quoted identifiers and keywords.* Because identifiers are always quoted, a keyword can never clash with a name chosen by a developer.
> A developers can name an attribute `'key'` or `'index'`, and new keywords can be added in later versions without breaking existing files.
> Text boxes inside a GUI display a more human readable identifier/name.
> - *ASCII only.* Loosening a rule later is backward compatible, tightening it is not.
> If a later version allows accents, every file written for version 0.1 is still valid.
> Starting strict is therefore the safe direction.
> - *Apostrophe for identifiers, double quote for strings.* String literals ([§3.7](#37-string-literals)) need to contain characters that identifiers forbid (accents, apostrophes in names such as `"Gaël D'Hondt"`).

### 3.7 String literals

String literals begin and end with a double quote (`"`).
They may contain any UTF-8 character except the Line Feed and the tab. The double quote and the backslash are written with an escape sequence:

| Escape sequence | Character |
|---|---|
| `\"` | double quote (`"`) |
| `\\` | backslash (`\`) |

- **STR-01** (error): A backslash followed by any other character is an unknown escape sequence.
- **STR-02** (error): A tab inside a string literal is an error.

| String literal | Valid? | Content |
|---|---|---|
| `"Gaël D'Hondt"` | ✅ | `Gaël D'Hondt` |
| `"CC-BY-4.0"` | ✅ | `CC-BY-4.0` |
| `"the \"core\" model"` | ✅ | `the "core" model` |
| `"C:\\models"` | ✅ | `C:\models` |
| `""` | ✅ | empty string |
| `"line\nbreak"` | ❌ | STR-01: `\n` is not an escape sequence |
| `"a"b"` | ❌ | syntax error: the string ends after `a` |

String literals are currently only used in the file header ([§4](#4-file-structure)).

### 3.8 Keywords

Keywords used in version 0.1:

| Keyword | Meaning | Defined in |
|---|---|---|
| `aggregate` | starts an aggregate declaration | [§6.4](#64-aggregates) |
| `entity` | starts an entity declaration | [§6.1](#61-entities) |
| `attribute` | starts an attribute declaration | [§6.2](#62-attributes) |
| `relationship` | starts a relationship declaration | [§6.3](#63-relationships-participants-and-roles) |

Directives (always written with the `#` prefix, see [§3.10](#310-directives)):

| Directive | Meaning | Defined in |
|---|---|---|
| `#metadata` | free metadata of the model | [§4.1](#41-metadata) |
| `#settings` | settings for the tool | [§4.2](#42-settings) |

Setting keys, only meaningful inside `#settings`: `dialect`, `case`, `normalisation`.

Reserved keywords for possible future extensions:
`weak`, `relation`, `key`, `domain`, `index`, `depends`, `primary`, `foreign`.

### 3.9 Literals

Cardinalities have the form `min:max`:

- `min` is a non-negative integer.
- `max` is a positive integer or the letter `N`, which means that there is no upper limit.
- Integers are written without leading zeros: `0`, `1`, `12` are valid, `01` is not.

Syntax and meaning are checked separately. The grammar accepts any `integer:integer` and `integer:N`, and the following rules check the values:

- **CARD-01** (error): `max` must be at least `1`. Example: `0:0`.
- **CARD-02** (error): `min` must not be greater than `max`. Example: `2:1`.

| Cardinality | Valid? | Reason |
|---|---|---|
| `0:1` | ✅ | |
| `1:1` | ✅ | |
| `0:N` | ✅ | |
| `2:5` | ✅ | |
| `0:0` | ❌ | CARD-01 |
| `2:1` | ❌ | CARD-02 |
| `N:1` | ❌ | syntax error: `min` must be an integer |
| `0:M` | ❌ | syntax error: only `N` is allowed |
| `01:N` | ❌ | syntax error: leading zero |

> **Rationale.** `0:0` and `2:1` have the correct form but a wrong meaning. Reporting them as rule violations (and not as syntax errors) gives developers a precise message with a quick fix, and the parser does not have to recover from an error in the middle of a relationship.
> Only `N` is allowed because the INFO0009 notation uses `N` for an unbounded maximum, and having a single spelling keeps diffs stable (G3).

The meaning of a cardinality is defined in [§6.3](#63-relationships-participants-and-roles).

### 3.10 Directives

A directive is a keyword prefixed with an octothorpe (`#`), with no whitespace between them: `#metadata`, `#settings`.
Directives are instructions for the tool, not part of the model.

❌ `# metadata` (whitespace between `#` and the keyword)

### 3.11 Punctuation

| Symbol | Use |
|---|---|
| `;` | terminates an attribute, a participant, a metadata entry and a setting |
| `{` `}` | delimit a block |
| `:` | separates `min` and `max` in a cardinality |
| `.` | separates the parts of a qualified name ([§7](#7-names-and-scoping)) |
| `=` | separates a key from its value in the header |
| `[` `]` | delimit a list in the metadata |
| `,` | separates the items of a list |
| `#` | prefixes a directive |

---

## 4 File structure

An RDML file consists of:

1. an optional header, made of an optional `#metadata` block followed by an optional `#settings` block;
2. a set of declarations ([§6](#6-declarations)).

The parser accepts declarations in any order. The serialiser writes them in the canonical order ([§9](#9-canonical-form)).

- **HDR-01** (error): Each header block may appear at most once.
- **HDR-02** (error): Header blocks must appear before the first declaration.

> **TODO** — Decide whether the parser accepts `#settings` before `#metadata` (the serialiser always writes `#metadata` first).

> **TODO** — Decide on a format version line (see [§11](#11-versioning-draft)).

> **TODO** — Before the release in mid-February 2027, decide how the conceptual declarations will sit in the file once the logical and physical layers exist (e.g. wrapped in a block per layer, or not). Changing this costs nothing now, but once developers have files it requires a migration.

### 4.1 Metadata

The `#metadata` block is a free dictionary for the modeller.
Keys are string literals. Values are string literals or lists of string literals.
The tool does not interpret the metadata.

✅
```rdml
#metadata {
    "authors" = ["Ada Lovelace", "Gaël D'Hondt"];
    "model version" = "1.2";
    "license" = "CC-BY-4.0";
    "reviewed" = "true";
}
```

- **HDR-03** (error): A key must not appear twice in the same `#metadata` block.

Lists contain string literals separated by commas. An empty list is allowed. A trailing comma and nested lists are not allowed.

| Value | Valid? |
|---|---|
| `["Ada Lovelace", "Alan Turing"]` | ✅ |
| `["Ada Lovelace"]` | ✅ |
| `[]` | ✅ |
| `["Ada Lovelace", "Alan Turing",]` | ❌ syntax error: trailing comma |
| `[["a"], ["b"]]` | ❌ syntax error: nested list |

> **Note.** Numbers and booleans have no type of their own. They are written as strings (`"1.2"`, `"true"`).

> Developers may store anything they like in the metadata, including values that change often (e.g. a "last edited" timestamp).
> The tool itself never writes to `#metadata`.

### 4.2 Settings

The `#settings` block configures the tool.
The set of keys is fixed, and every value is checked.

✅
```rdml
#settings {
    dialect = "postgresql";
    case = "pascal";
    normalisation = "bcnf";
}
```

| Key | Meaning | Allowed values |
|---|---|---|
| `dialect` | SQL dialect used for the logical and physical layers | TODO |
| `case` | how quoted identifiers are translated into SQL names, e.g. `'Entity A'` → `EntityA` with `"pascal"` | TODO, including an option that keeps the names as quoted SQL identifiers |
| `normalisation` | normal form that the logical layer is normalised to, e.g. `"bcnf"` | TODO |

- **SET-01** (error): An unknown setting key is an error.
- **SET-02** (error): A setting value that is not in the list of allowed values is an error.
- **SET-03** (error): A setting key must not appear twice.
- **SET-04** (error): Two different identifiers that are translated to the same SQL name by the `case` setting are an error.
  Example: with `case = "pascal"`, `'Entity A'`, `'EntityA'` and `'entity a'` all become `EntityA`.
  The tool checks this continuously.

> **Rationale.** The settings are stored in the model file and not in the VS Code settings of each user, so that every contributor produces the same logical and physical model from the same file.

> **TODO** — List the allowed values of each key and the default value used when a key (or the whole block) is omitted.

> **TODO** — For the logical layer: identifiers that become SQL reserved words (e.g. `'Order'`, `'User'`) and dialect-specific length limits of SQL names.

---

## 5 Example of a complete file

✅
```rdml
#metadata {
    "authors" = ["Ada Lovelace"];
    "model version" = "0.3";
}

#settings {
    dialect = "postgresql";
    case = "pascal";
    normalisation = "bcnf";
}

/// A course offered by the university.
entity 'Course' {
    attribute 'code';
    attribute 'title';
}

entity 'Student' {
    attribute 'matricule';
    /// Full name as written on the student card.
    attribute 'name';
}

relationship 'Enrolment' {
    'Student' 0:N 'enrols in';
    'Course' 0:N 'is followed by';
}
```

---

## 6 Declarations

> **TODO** — The following parts of the conceptual layer are not yet specified (they are tracked in the project README):
> - entity identifiers (keys);
> - attributes of relationships;
> - weak entities and identifying relationships (`weak` is reserved);
> - attribute kinds (e.g. composite, multivalued) and specialisation, as far as INFO0009 covers them.

### 6.1 Entities

An entity declaration consists of the `entity` keyword, a quoted identifier and a block containing attribute declarations.
The declaration ends with the closing curly brace. No semicolon follows it.

✅
```rdml
entity 'Entity A' {
    attribute 'attribute 1';
}
```

- **ENT-01** (error): An entity must declare at least one attribute.

❌ ENT-01: empty block
```rdml
entity 'Entity A' {}
```

❌ Syntax error: the block is missing
```rdml
entity 'Entity A';
```

> **Rationale.** An empty block is a rule violation rather than a syntax error, so that the parser accepts the entity while a developer is still typing it and the diagnostic can say exactly what is missing.

### 6.2 Attributes

An attribute declaration appears in the block of an entity.
It consists of the `attribute` keyword, a quoted identifier and a semicolon.

The order in which attributes are written is part of the model and is kept by the serialiser.

✅ See [§6.1](#61-entities).

- **ATT-01** (error): Two attributes of the same entity must not have the same name.

### 6.3 Relationships, participants and roles

A relationship declaration consists of the `relationship` keyword, a quoted identifier and a block containing participants.
The declaration ends with the closing curly brace.

Each participant consists of:

1. the name of an entity or an aggregate that takes part in the relationship;
2. a cardinality ([§3.9](#39-literals));
3. a role name (a quoted identifier);
4. a semicolon.

Roles are **mandatory**, as in the INFO0009 course.
The relationship block forms a scope for its role names ([§7](#7-names-and-scoping)).

The order in which participants are written is kept by the serialiser.

**Meaning of the cardinality.** RDML uses the *look-here* notation of INFO0009: the cardinality written next to a participant states how many instances of the relationship **each instance of that participant** takes part in.

✅
```rdml
entity 'Entity A' {
    attribute 'attribute a1';
}

entity 'Entity B' {
    attribute 'attribute b1';
}

relationship 'Relationship 1' {
    'Entity A' 1:1 'relationship 1 with entity A';
    'Entity B' 0:N 'relationship 1 with entity B';
}
```

Here each instance of `'Entity A'` takes part in exactly one instance of `'Relationship 1'`, and each instance of `'Entity B'` takes part in any number of instances (possibly none).

✅ Recursive relationship: the same entity takes part twice, and the roles tell the two participations apart.
```rdml
relationship 'Supervision' {
    'Employee' 0:1 'is supervised by';
    'Employee' 0:N 'supervises';
}
```

There must be at least two participants of a relationship.

- **REL-01** (error): A participant must refer to an existing entity or aggregate.
- **REL-02** (error): Two roles of the same relationship must not have the same name.
- **REL-03** (error): A participant without a role is an error.


### 6.4 Aggregates

An aggregate declaration groups entity and relationship declarations.
It consists of the `aggregate` keyword, a quoted identifier and a block containing entity and relationship declarations.
The declaration ends with the closing curly brace.

An aggregate can itself take part in relationships outside of it, as a participant.

✅
```rdml
aggregate 'First Aggregate' {
    entity 'First Entity A' {
        attribute 'attribute a1';
    }

    entity 'First Entity B' {
        attribute 'attribute b1';
    }

    relationship 'First Relationship' {
        'First Entity A' 1:1 'first relationship with entity A';
        'First Entity B' 0:N 'first relationship with entity B';
    }
}

aggregate 'Second Aggregate' {
    entity 'Second Entity A' {
        attribute 'attribute a1';
    }

    entity 'Second Entity B' {
        attribute 'attribute b1';
    }

    relationship 'Second Relationship' {
        'Second Entity A' 1:1 'second relationship with entity A';
        'Second Entity B' 0:N 'second relationship with entity B';
    }
}

relationship 'Relationship 1' {
    'First Aggregate' 0:1 'first aggregate relationship';
    'Second Aggregate' 1:1 'second aggregate relationship';
}
```

---

## 7 Names and scoping

A **scope** is the region in which a name can be used.
Scopes are formed by:
- the file (top level);
- the block of an aggregate;
- the block of an entity (attributes);
- the block of a relationship (roles).

Visibility rules:

1. **Top-level declarations are always visible**, from every scope, without qualification.
2. Inside an aggregate, its own entities and relationships are used without qualification.
3. Declarations inside **another** aggregate are only visible with a qualified name: the name of the aggregate, a dot, and the name of the declaration, e.g. `'First Aggregate'.'First Entity A'`.

Uniqueness and shadowing:

- **SCO-01** (error): A name must not be declared twice in the same scope. Entities, relationships and aggregates share one namespace per scope.
- **SCO-02** (error): Shadowing is not allowed: a declaration inside an aggregate must not have the same name as a top-level declaration.
- **SCO-03** (error): An attribute must not have the same name as an entity or relationship that is visible from its scope (a top-level entity or relationship, or an entity or relationship of the same aggregate, including the attribute's own entity).
- **SCO-04** (error): A role must not have the same name as an entity or relationship that is visible from its scope (a top-level entity or relationship, or an entity or relationship of the same aggregate, including the role's own relationship).

Two different aggregates may each contain a declaration with the same name, because neither of them is visible unqualified from the other.

✅ Two aggregates reuse the same name:
```rdml
aggregate 'Campus Liege' {
    entity 'Room' { attribute 'number'; }
}

aggregate 'Campus Gembloux' {
    entity 'Room' { attribute 'number'; }
}
```

❌ SCO-02: `'Room'` inside the aggregate shadows the top-level `'Room'`:
```rdml
entity 'Room' { attribute 'number'; }

aggregate 'Campus Liege' {
    entity 'Room' { attribute 'number'; }
}
```

❌ SCO-01: an entity and a relationship with the same name in the same scope:
```rdml
entity 'Teaching' { attribute 'year'; }

relationship 'Teaching' {
    'Professor' 0:N 'teaches';
    'Course' 1:N 'is taught by';
}
```

❌ SCO-03: the attribute `'Address'` shadows the entity `'Address'`:
```rdml
entity 'Address' { attribute 'street'; }

entity 'Student' {
    attribute 'name';
    attribute 'Address';
}
```

❌ SCO-04: the role `'Supervision'` shadows its own relationship:
```rdml
relationship 'Supervision' {
    'Employee' 0:1 'Supervision';
    'Employee' 0:N 'supervises';
}
```

❌ SCO-03 & SCO-04: the attribute `'Supervision'` conflicts with the relationship `'Supervision'` and the rolw `'Employee'` shadows with the entity `'Employee'`.
```rdml
entity 'Employee' {
    attribute 'name';
    attribute 'Supervision';
}

relationship 'Supervision' {
    'Employee' 0:1 'Employee';
    'Employee' 0:N 'supervises';
}
```

Fully qualified names will be needed for references in later parts of the language (e.g. keys and the logical layer): `'First Aggregate'.'First Entity A'.'attribute a1'`.

> **Note.** Moving an entity into or out of an aggregate changes every reference to it from other aggregates.
> This is accepted:
> entities are not expected to move between aggregates often.

> **TODO** (future) — Optional user-defined short names (aliases) for long qualified names.

---

## 8 Static semantics

Rules that only involve one construct are listed in the section of that construct.
Rules that involve several constructs will be collected here (e.g. "a weak entity needs an identifying relationship").

> **TODO** — Add cross-construct rules once weak entities and keys are specified.

---

## 9 Canonical form

The canonical form is the way in which the serialiser writes a model element. Every element is written in exactly one way, so that the output of the graphical editor is deterministic (G3).

### 9.1 Scope of reformatting

When the graphical editor saves the file, the serialiser only rewrites the declarations that were modified. Everything else, including hand-written formatting, comments and the order of declarations, stays exactly as it is in the file.

A file that was written entirely by the serialiser is therefore fully in canonical form. A file that was edited by hand keeps its hand-written parts until they are modified in the graphical editor.

> **Rationale.** Rewriting only what changed keeps hand edits intact (G4) and keeps the diff of a save limited to the change that was actually made (G3).

> **TODO** — Define what counts as a "modified declaration":
> - If one attribute of an entity changes, is the whole entity rewritten, or only the attribute line?
> - Renaming an entity changes every participant that refers to it. Are those relationships rewritten in full, or is only the reference replaced?
> - Is a declaration whose remark changed considered modified?

> **TODO** — Define where a **new** declaration is inserted when the existing declarations are not in canonical order (e.g. after a hand edit). Proposal: before the first declaration of the same kind whose name sorts after the new one, or at the end of its kind group if there is none.

### 9.2 Order

**Header.** `#metadata` comes first, then `#settings`, then the declarations.

**Metadata** is kept as written: the order of the keys and the formatting of the `#metadata` block are never changed by the serialiser.

**Declarations** are written in this order, both at the top level and inside each aggregate:

1. aggregates,
2. entities,
3. relationships.

Within each kind, declarations are sorted **alphabetically** by name:

1. Names are first compared with all letters converted to lowercase, character by character, in ASCII order.
2. If two names are equal in this comparison, they are compared as written, in ASCII order, so that uppercase letters come before lowercase letters.

This gives the order `A`, `a`, `B`, `b`, `C`, … For the other allowed characters, ASCII order gives: space, `-`, digits, `_`, letters.

Example of a sorted list:
```
'Address'
'address'
'Booking'
'booking 2'
'booking-2'
'Course'
```

**Attributes and participants are not sorted.** They keep the order in which they are written.

> **Rationale.** Alphabetical order does not depend on the history of edits, so two contributors who build the same model get the same file.

> The cost is that renaming a declaration may move its whole block, which shows up in a diff as a deletion and an insertion.
> This is accepted because developers are not expected to read the file often.

> The order of attributes and participants carries meaning (e.g. the identifier first, related attributes together, the later column order in the logical layer), so it is kept.

### 9.3 Layout

- Indentation is 4 spaces per block level. No tabs.
- Lines end with LF, and the file ends with a single LF.
- Trailing whitespace at the end of a line is removed.
- One declaration starts per line. Each attribute, participant, metadata entry and setting is written on its own line.
- A blank line separates two declarations at the same level, and the header from the declarations.
- Comments and remarks move together with the declaration they belong to.

> **Note.** Removing trailing whitespace interacts with the joining rule of remarks ([§3.4.1](#341-line-remarks-spread-over-several-lines)): a line remark that ended with a space no longer does after formatting. This does not change the remark text, because the joining rule adds the space anyway.

### 9.4 Remarks

The serialiser chooses between a line remark and a block remark depending on the length of the remark text.
Since a remark text never contains a Line Feed ([§3.4](#34-remarks)), both forms can express every remark, and the choice only affects how the file looks.

> **TODO** — Define the rule exactly:
> - the length threshold (e.g. measured in characters, including or excluding indentation);
> - how a long remark is wrapped over several lines (at which column, only at spaces?);
> - which form is used below and above the threshold.
>
> **Note.** Wrapping depends on the text, so changing a single word in a long remark can re-wrap all following lines, and a remark that grows past the threshold switches from line remarks to a block remark. Both produce a larger diff than the change itself. This is acceptable as long as the rule is deterministic.

> **TODO** — Decide in which order settings are written (fixed order or as written).

---

## 10 Logical and physical layers *(draft)*

The logical and physical layers are specified once the conceptual layer is stable and approved.

Decisions taken so far:

- All three layers are stored in the same file.
- Content may be repeated between layers, so that each layer can be read on its own.
- Developers may edit the logical and physical layers by hand. Changes in one layer may later propagate to the other layers, but propagation is an advanced feature that will be implemented at the end.

> **TODO** — So that propagation can be added later **without changing the file format**, the following has to be part of the format from the start:
> - **Correspondence**: every logical and physical element records which element of the layer above it comes from. Matching by name is not reliable after a rename.
> - **Origin**: every element is marked as *derived* (generated from the layer above and unchanged) or *modified by the user*. Making *derived* the default and marking only the exceptions keeps the file readable and makes every manual decision visible in a diff.

> **TODO** — Interim behaviour until propagation exists:
> - elements modified by the user are never overwritten when a layer is regenerated;
> - if a layer no longer matches the layer above, the tool reports a diagnostic with a quick fix to regenerate it.

> **TODO** — Classify changes for upward propagation (logical → conceptual, physical → logical):
>
> | Change in the lower layer | Effect on the upper layer |
> |---|---|
> | has exactly one equivalent (e.g. a rename) | propagate automatically |
> | has several possible equivalents | ask the user |
> | has no equivalent (e.g. a physical index) | stays local |

---

## 11 Versioning *(draft)*

> **TODO** — Decide whether files carry the version of the RDML format, e.g. a first line `#rdml "0.1"`.
> Proposal:
> - The extension reads files of its own format version.
> - Older files are upgraded on load by a chain of small migration steps (0.1 → 0.2 → 0.3), each of which transforms the file. The extension does not keep a parser for every old version.
> - Files with a **newer** version are refused with a message asking the user to update the extension.
> - Most changes only loosen the language (e.g. allowing accents in identifiers) and need no migration step at all.
>
> Without a version line, the extension has to guess the version from the content, which becomes unreliable once two versions differ only slightly.

The model version chosen by the developers is unrelated to the format version. It belongs in `#metadata` ([§4.1](#41-metadata)).

---

## Appendix A Diagnostics catalogue

| ID | Severity | Rule |
|---|---|---|
| LEX-01 | error | Carriage Return in the file |
| LEX-02 | warning | tab in the file (outside string literals) |
| LEX-03 | error | byte-order mark at the start of the file |
| ID-01 | error | identifier does not start with an ASCII letter |
| ID-02 | error | identifier contains a character that is not allowed |
| ID-03 | error | empty identifier |
| ID-04 | error | two or more consecutive spaces in an identifier |
| ID-05 | error | trailing space in an identifier |
| STR-01 | error | unknown escape sequence in a string literal |
| STR-02 | error | tab in a string literal |
| CARD-01 | error | `max` is lower than 1 |
| CARD-02 | error | `min` is greater than `max` |
| REM-01 | error | remark not followed by a declaration in the same block |
| HDR-01 | error | header block appears more than once |
| HDR-02 | error | header block after a declaration |
| HDR-03 | error | duplicate metadata key |
| SET-01 | error | unknown setting key |
| SET-02 | error | setting value not allowed |
| SET-03 | error | duplicate setting key |
| SET-04 | error | two identifiers translate to the same SQL name |
| ENT-01 | error | entity without attributes |
| ATT-01 | error | two attributes of the same entity with the same name |
| REL-01 | error | participant refers to an unknown entity or aggregate |
| REL-02 | error | two roles of the same relationship with the same name |
| REL-03 | error | participant without a role |
| SCO-01 | error | name declared twice in the same scope |
| SCO-02 | error | declaration in an aggregate shadows a top-level declaration |
| SCO-03 | error | attribute shadows a visible name |
| SCO-04 | error | role shadows a visible name |

## Appendix B Open issues

1. **Aggregates**: single relationship or any group, membership in several aggregates, nesting. See [§6.4](#64-aggregates).
2. **Missing conceptual constructs**: keys, relationship attributes, weak entities, attribute kinds, specialisation. See [§6](#6-declarations).
3. **Comment attachment rule**. See [§3.3](#33-comments).
4. **`////`**: remark or comment. See [§3.5](#35-mixing-comments-and-remarks).
5. **Allowed setting values and defaults**. See [§4.2](#42-settings).
6. **File-level structure for the three layers**, to be fixed before the release in mid-February 2027. See [§4](#4-file-structure).
7. **Format version line**. See [§11](#11-versioning-draft).
8. **Correspondence and origin markers** for the logical and physical layers. See [§10](#10-logical-and-physical-layers-draft).
9. **What counts as a modified declaration**, and where new declarations are inserted in a file that is not in canonical order. See [§9.1](#91-scope-of-reformatting).
10. **Rule for choosing and wrapping line or block remarks**. See [§9.4](#94-remarks).
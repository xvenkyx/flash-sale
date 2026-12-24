# 1. Record architecture decisions

- **Status:** Accepted
- **Date:** 2026-12-24

## Context

This platform will make many decisions that are expensive to reverse: how services talk to each other,
how stock is protected from overselling, how code reaches production. Six months from now nobody will
remember *why* Kafka was chosen or *why* stock lives in Redis during a sale, and a new engineer will
either repeat old debates or undo a decision without knowing its reason.

## Decision

We record every significant architecture decision as an **Architecture Decision Record (ADR)** in
`docs/adr/`, using the lightweight format by Michael Nygard:

- **Title**, numbered and never reused (`NNNN-short-title.md`)
- **Status**: Proposed, Accepted, Deprecated, or Superseded by ADR-NNNN
- **Context**: the forces at play, including the options considered
- **Decision**: what we will do, in full sentences
- **Consequences**: what becomes easier and what becomes harder

ADRs are immutable once accepted. To change a decision we write a new ADR that supersedes the old one,
so the history of our thinking is preserved. ADRs are reviewed in pull requests like code
(`/docs/adr/` has its own entry in CODEOWNERS).

## Consequences

- Decisions are discoverable next to the code they shape, and travel with every clone of the repo.
- Writing an ADR forces us to compare options explicitly before committing to one.
- There is a small cost per decision; we only write ADRs for decisions that affect structure,
  non-functional properties, dependencies, interfaces or delivery - not for routine code choices.

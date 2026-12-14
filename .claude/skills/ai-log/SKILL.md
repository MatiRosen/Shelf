---
name: ai-log
description: Update AI-LOG.md, the Spanish record of how AI was used to build Shelf. Collects from the session the AI suggestions that were accepted, changed or discarded, the AI's mistakes and the user's own decisions, drafts the entries in the user's voice and writes them after the user approves. Use when the user asks to update the AI log, at the end of a feature, or after an AI mistake was caught.
---

# Update AI-LOG.md

`AI-LOG.md` is in Spanish and written in first person: it is the user's account of how they used AI, not Claude's.
It has five fixed sections:

1. **Herramientas**: tools and what each was used for (architecture, UI, tests, debugging, docs).
2. **Interacciones clave**: the 3 to 5 that mattered most, in a table: Tarea | Herramienta | Qué pedí | Qué hice con el
   resultado (acepté, modifiqué o descarté) | Por qué.
3. **Cuando la AI se equivocó**: at least one case. What I noticed, how I fixed it and what I learned.
4. **Decisiones mías**: at least two design or architecture decisions I made, with or without AI support, and why.
5. **Qué haría distinto**: what I would do differently, and what I would not delegate to an AI in a project like this.

## Steps

### 1. Collect candidates

Use this session and `git log` since the last `docs(ai-log)` commit. Look for:
- a suggestion the user changed or turned down;
- an AI mistake that was caught, whether by the user, a test, a hook, `/review-pr` or the real API;
- a decision the user made, with the reason they gave;
- a tool or skill that saved real work, or did not.

If no candidate is worth an entry, tell the user there is nothing to add and stop. That is a normal outcome.

### 2. Draft in the user's voice

Write in Spanish, first person, and keep it short: one or two sentences per cell.
- Never invent the "por qué". If the reason is not stated in the conversation, ask the user for it.
- Be honest. Leave out the boring wins, keep the mistakes, and do not polish the AI's role.
- Keep "Interacciones clave" at 5 rows or fewer. If a new candidate is stronger than an existing row, propose the
  swap and say which row it replaces.
- This is a portfolio project. Write for any reader of the repository.

### 3. Show, then write

- Show the user the proposed changes as a diff and wait for their OK or their edits.
- Then edit `AI-LOG.md` on the current feature branch and commit it as `docs(ai-log): <what changed>`.

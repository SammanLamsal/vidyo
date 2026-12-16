## Priorities

Write every change with **cleanliness, readability, and maintainability** in mind. These come before brevity and cleverness. Someone new to the codebase should be able to read a function once and understand it.

## Project decisions

- Video playback uses **libmpv**. Don't use Media3/ExoPlayer or the platform `MediaPlayer` for the player.

## Readability

- Prefer plain, explicit code over cleverness. Ten obvious lines beat one dense line.
- Use descriptive names for functions, variables, and types. Avoid abbreviations unless they are universal (`uri`, `id`, `ui`).
- Keep functions small and focused on one job. Extract a helper when a block needs a comment to explain what it does.

## Comments

- Keep comments few. Code should explain *what* it does on its own.
- Comment only the non-obvious *why*: a workaround, a deliberate trade-off, etc.
- Don't narrate code, leave commented-out code, or add comments that restate a name.
- Short `///` doc comments on public types are fine when they add context the name can't.

## Maintainability

- Match the surrounding code: its structure, naming, idioms, and module layout.
- Put code where it belongs
- Don't duplicate logic. Reuse existing helpers before writing new ones.
- Remove dead code, unused imports, and leftover debugging output.
- Keep changes scoped to the task. Don't refactor unrelated code in the same change.

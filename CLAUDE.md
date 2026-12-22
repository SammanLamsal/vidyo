## Priorities

Write every change with **cleanliness, readability, and maintainability** in mind. These come before brevity and cleverness. Someone new to the codebase should be able to read a function once and understand it.

## Project decisions

- Video playback uses **libmpv**. Don't use Media3/ExoPlayer or the platform `MediaPlayer` for the player.
- libmpv keeps its state in native globals, so only one `MpvPlayer` can exist per process. Don't create a second one for things like previews or thumbnails.

## Off limits

- Never read or print `keystore.properties` or the release keystore it points to, with any tool.
- Don't run release or signing tasks (`assembleRelease`, `installRelease`, `signingReport`). Ask the user to run them.

## Checking changes

Run `./gradlew testDebugUnitTest assembleDebug` after changing code or build files.

Some mistakes pass that check:

- **R8 runs only in release builds.** Anything native code or reflection finds by name needs a rule in `app/src/main/keepRules/rules.keep`. When a change could be affected, tell the user it needs a release build to confirm.
- **Room has no destructive fallback.** An entity change needs a version bump and a migration in `VidyoDatabase`, or the app crashes for existing users. Commit the new schema JSON in `app/schemas`.
- **The NDK version is set in three places:** `app/build.gradle.kts`, `buildscripts/include/depinfo.sh`, and `devenv.nix`. Change them together, then rebuild the native libraries as described in `buildscripts/README.md`.

`devenv.nix` declares the toolchain, so SDK, build-tools, and JDK changes go there too.

## Readability

- Ten obvious lines beat one dense line.
- Use descriptive names for functions, variables, and types. Avoid abbreviations unless they are universal (`uri`, `id`, `ui`).
- Keep functions small and focused on one job. Extract a helper when a block needs a comment to explain what it does.

## Comments

- Keep comments few. Code should explain *what* it does on its own.
- Comment only the non-obvious *why*: a workaround, a deliberate trade-off, etc.
- Don't narrate code, leave commented-out code, or add comments that restate a name.
- Short KDoc (`/** */`) on types and functions is fine when it adds context the name can't.

## Maintainability

- Match the surrounding code: its structure, naming, idioms, and module layout.
- Don't duplicate logic. Reuse existing helpers before writing new ones.
- Remove dead code, unused imports, and leftover debugging output.
- Keep changes scoped to the task. Don't refactor unrelated code in the same change.

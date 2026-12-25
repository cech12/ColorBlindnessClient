# AGENTS.md

Instructions for AI coding agents working on this repository.

## About the mod

ColorBlindness Client is a client-side mod with one post effect for each color blindness variant (8 effects). A player
activates an effect with a key or with the client command `/cb`, and then sees the whole game (world and GUI) with
changed colors. Only one effect is active at the same time. It is not saved when the game is closed.
The complete feature catalog and the matching tests are in [TESTING.md](TESTING.md).
The sister mod [ColorBlindness](https://github.com/cech12/ColorBlindness) offers the same colors as potion effects for
server-side use. Its shaders and matrices are the same, keep them in sync.

## Project structure

- `common/` - effects, keys, command (`Constants`), rendering (`client/EffectRendererHelper`), resources (post effects,
  shader, lang). `common/src/gametest/` contains all client game tests (vanilla API only).
- `fabric/`, `forge/`, `neoforge/` - loader specific code only: registration, render hook, reload listener.
  `<loader>/src/gametest/` is a thin adapter that starts the common tests. Never put test logic there.
- `buildSrc/` - shared Gradle logic (`multiloader-common.gradle`, `multiloader-loader.gradle`, incl. the gametest
  source set wiring and the code coverage).
- `scripts/` - harmless log lines of the server start test (`server-starttest.allowlist`). The script is shared and
  lives in cech12/MinecraftModActions.

## Build and test

```bash
./gradlew build                              # all loaders, release jars in <loader>/build/libs
./gradlew :fabric:runClientGameTest          # client game tests of one loader (also :forge:, :neoforge:), opens a game window
```

The tasks fail if a test fails. CI (`.github/workflows/cicd-workflow.yml`) runs the tests of every loader and the server
start test on every pull request. Without display use `xvfb-run` like the CI.

## Conventions

- All versions live in `gradle.properties`. Every new field must also be added to the `expandProps` map in
  `buildSrc/src/main/groovy/multiloader-common.gradle`.
- One branch per Minecraft version, the newest is `26.x`.
- `CHANGELOG.md` follows Keep a Changelog, version scheme `<MC version>-<mod version>` (e.g. `1.21.11-1.5.0.1`).
- Every new feature or bugfix gets a game test (bugfixes as regression test that names the issue), and the feature
  table in `TESTING.md` is updated. Check that the new test fails when the feature is broken.

## Do not

- Push directly to version branches (`26.x`, `1.21.11`, ...). Use a feature branch and a pull request.
- Create tags or releases, touch the publish jobs of the CI or any secrets.
- Change mod behavior in a test-only PR. If a test reveals a bug, disable the test with a reason
  (see "Known issues" in TESTING.md) and open an issue.

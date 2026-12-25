# Testing

ColorBlindness Client has two automated test levels. Both run in CI on every pull request and before publishing a
release.

| Level | What it checks | Loaders | Where it runs |
|---|---|---|---|
| **Client game tests** | Every feature of the mod in a real game client, including the colors that are really rendered | Fabric, Forge, NeoForge | Gradle (`runClientGameTest`) |
| **Server start test** | The built release jar does not break a real dedicated server | Forge, NeoForge | Docker, shared workflow of [cech12/MinecraftModActions](https://github.com/cech12/MinecraftModActions) |

The mod only works on the client, so there are no server game tests. Fabric never loads the mod on a server
(`"environment": "client"`), so there is nothing to test there.

## Running the tests locally

```bash
./gradlew runClientGameTest              # all loaders, better one after another: every client needs about 3 GB memory
./gradlew :fabric:runClientGameTest      # one loader (also :forge:, :neoforge:)
./gradlew :fabric:runClientGameTest -PrunDisabledTests   # also the disabled tests
```

The tests open a game window for each loader, which closes itself afterward. Do not click or type in it. On a machine
without display use a virtual one (`xvfb-run`, see the CI workflow).

JUnit reports are written to `<loader>/build/clientgametest-report.xml`, logs to `<loader>/runs/clientgametest/logs/`.

## How the tests are organized

```
common/src/gametest/java/.../gametest/        test logic, only vanilla API (shared by all loaders)
  ColorBlindnessClientGameTests               central list of all tests and of the disabled ones
  ClientGameTestRunner                        runs the tests, writes the report and closes the game
  ClientTestContext                           creates the test world, types commands, presses keys, reads rendered colors
  ExpectedEffect                              the documented effects with name, key mapping and color matrix
  SwatchScreen                                shows stripes of known colors
  tests/*Tests                                the tests, grouped by feature
<loader>/src/gametest/                        thin adapter that starts the tests
```

Only Fabric offers an API for client game tests. The small runner (the same as in
[ColorBlindness](https://github.com/cech12/ColorBlindness)) is used instead, so that the same tests run on every loader.
The rendering tests show stripes of known colors, take a screenshot and compare the colors with the ones that are
calculated from the matrices of `ExpectedEffect`. If a matrix is changed intentionally, change it there, too.

The test classes are never part of the release jars.

### Writing a new test

Add a method to a class in `tests/` and register it in its `register` method. Tests in a world must activate the effect
they need, because the previous test may have left another one. The tests run in their own thread: everything that
touches the game must be executed with `context.run` or `context.get`. Check that the new test fails when the feature is
broken, and add it to the table below.

## Features and tests

| Feature | Test(s) |
|---|---|
| Every effect changes the colors as documented | `render/<effect>` (8 tests) |
| Colors are unchanged without effect and after clearing it | `render/unchanged_without_effect`, `render/unchanged_after_clearing_the_effect` |
| The world is changed, not only the GUI | `render/changes_the_world` |
| The menus outside of a world are unchanged, the effect is still active in the next world | `render/only_changed_in_the_world` |
| `/cb <effect>` activates and replaces an effect, `/cb clear` removes it | `command/activates_and_clears` |
| Unknown effects are ignored | `command/unknown_effect_changes_nothing` |
| The chat suggests the command and its arguments | `command/is_suggested` |
| The names do not depend on the system language | `command/names_do_not_depend_on_the_language` (disabled, KI-1) |
| One key per effect in an own category of the controls screen, not bound by default | `keys/are_in_the_controls_screen` |
| English names of keys and category | `keys/are_translated` |
| Bound keys are saved | `keys/are_saved` |
| A key toggles its effect, the key of another effect switches to that one | `keys/toggle_the_effects`, `keys/switch_between_the_effects` |
| Keys do nothing while typing in the chat or if they are not bound | `keys/do_nothing_while_a_screen_is_open`, `keys/do_nothing_without_a_bound_key` |
| Reloading resources (F3+T) with an active effect (crash fixed in 26.1-2.0.0.1) | `reload/effects_still_work` |
| Rendering while the shaders are not loaded, are unloaded in this moment, or are loaded twice | `reload/unloaded_shaders_are_skipped`, `reload/unloading_while_rendering_does_not_crash`, `reload/repeated_reset_keeps_the_shaders` |
| Platform services | `platform/name_matches_the_loader`, `platform/detects_loaded_mods`, `platform/detects_development_environment`, `platform/missing_service_is_reported` |
| Missing events are ignored (Forge, NeoForge) | `loader/missing_events_are_ignored` |
| The release jar starts on a dedicated server (Forge, NeoForge) | server start test |

### Known issues

Tests that fail because of a known bug are listed with a reason in `ColorBlindnessClientGameTests.disabledTests()`. They
are reported as skipped. Remove the entry together with the bugfix.

| Id | Loader | Bug | Cause |
|---|---|---|---|
| KI-1 | all | If the system language is Turkish or Azerbaijani, five effects can only be activated with a dotless i (`/cb achromatopsıa`), and their keys are not translated | `ColorEffect#getKeyTranslatable` and `Constants#getCommands` use `toLowerCase()` without `Locale.ROOT` |

## Code coverage

Every run measures the code coverage with JaCoCo and writes a report to
`<loader>/build/reports/jacoco/gametest/html/index.html`.

| Loader | Lines | Branches |
|---|---|---|
| Fabric | 95.1 % (137 of 144) | 97.7 % (43 of 44) |
| Forge | 96.1 % (146 of 152) | 96.0 % (48 of 50) |
| NeoForge | 94.7 % (144 of 152) | 96.0 % (48 of 50) |

Not executed: the handling of exceptions in `EffectRendererHelper` that Minecraft does not throw anymore (broken post
effect files are handled by its `ShaderManager`), `ColorEffect.buttonPressed` without key mapping, an implicit
constructor, and the production environment.

`MixinGameRenderer` (Fabric) is not measured, because Mixin copies its code into `GameRenderer`. Every test of a
rendered effect fails on Fabric without it.

## Not tested automatically

| Feature | Why | Manual check |
|---|---|---|
| Rendering with a real graphics card and with shader mods (Iris, OptiFine) | The CI uses software rendering | Start the game, activate an effect |
| Binding a key in the controls screen | Vanilla GUI (the registered keys are tested) | Options > Controls > Key Binds |

# CLAUDE.md

Guidance for working in **botmaker-studio-api**, the contract a BotMaker Studio plugin compiles against.

Read the umbrella `../CLAUDE.md` first, `../docs/refactor/24-plugin-platform.md` for why this module exists at
all and `../docs/refactor/25-compatibility.md` before changing any public member. This file states what is
true now. The mechanisms that were here and went — `Assets`, `Capture`, `Sources`, `PluginSource`, the
parameter-data surface, the scaffold/seed surface, `ValueType`/`ValueCodec`/`ValueCatalog`, the catalog's
method-reference builder, `@Replaces`/`@Since` — and why each went are in
`../docs/refactor/31-umbrella-history.md` (*contract*); the text this file carried until 2026-09-28 is
`git show ad93451:CLAUDE.md` in this repository. Search there before re-proposing one.

The design and the reasons behind it are in `docs/architecture/`, one file per section (moved there unchanged
on 2026-10-05).

## Read before touching

| Touching | Read (`docs/architecture/`) |
|---|---|
| any public member | `easy-to-break.md`, then `../docs/refactor/25-compatibility.md` |
| `StudioPlugin.declare()`, the `…Holder` interfaces, the lifecycle steps, `PluginType`, `ComponentType`, `ManagedValue`, `SlotEditor`, `ToolbarItem` steps, `Ref` | `declaration-steps.md` |
| `Ref.member`, the SDK's activity-body text | `two-strings.md` |
| a new value a plugin constructs | `no-public-constructor.md` |
| which package a type goes in, `StyleClasses`, the palette annotations, `@Migrate`, `@Refactor` | `packages.md` |
| `StudioServices`, `Runs`, `log()`, `onProjectOpened`/`onProjectClosing`, `pluginValues()` | `studio-services.md` |
| `PluginType`/`EditableType`/`ComponentType` semantics | `value-vocabulary.md` |
| `PaletteCatalog`, `SourceOrder`, `MemberId` | `catalog.md` |
| `botmaker.japicmp.baseline`, a japicmp failure | `japicmp.md` |
| `assist/` (`AssistantTool`, `takesOneOf`, `ToolSchema`, `@Describe`, `@Key`): flat on the wire, sealed in Java | `../docs/refactor/38-llm-edits.md` §6, §6a |

## What this module is

Interfaces, records, annotations, and the step classes that build a declaration. It has no implementation of
a host, references no Studio type, and depends on `botmaker-bot-api` (`compile`, 2026-11-29: a bot's `@Param`, `Params`,
`@Pools`, `Pool`, `Claims` and `Secret` live there, and a plugin sees the same classes) and `javafx-controls` (`provided`).

**One runtime class: `managed.ManagedValues`**, the bot-side half of a managed value
(`claim(ManagedValue<T>, Consumer<? super T>)`, `install(Class<?>...)`). It runs inside a bot, which already
has this jar through any plugin whose own annotation (meta-annotated `@ManagedMarker`) sits there. Add nothing else of the kind: the test is *does
every plugin with a bot-side half need it, and does it name nothing but this module and the JDK*. The bot's own
`params` package passed it too until 2026-11-29, when `Pool` and `Claims` moved to `botmaker-bot-api`. And `managed.RunHostValues` (2026-11-15, plan `2026-11-15-run-claims.md` phase 10): a plugin's
run-time half reads and writes its own values of this PC, served by the run's agent, refused without one. And
`run.RunArguments` (2026-11-18, web discovery plan phase 4): a declared run's main reads what it was started with,
the `-Dbotmaker.run.arguments` property the host sets (Base64-URL JSON, read by the package's own `RunJson`).
And `ask.Ask` (2026-12-18, the user's call: asking the bot's user is the contract's, which plugins extend): a bot asks
a value of any type, one choice or several in order, through the run's `AskDoor` (`ServiceLoader`; the SDK's
`WindowAskDoor`, which shows the plugin's own `AskWindow` beside the host's ask), else the console; a non-plain type is read by bot-api's `ValueSpeller`.
The build-time weaver (`value.weave`, 2026-12-11) is gone (2026-12-14, plan `2026-12-13-plugin-expressions.md` phase
9): a plugin edits a value as the bot wrote it, a `value.Expr`, and nothing records calls.

Studio is the host; `botmaker-sdk` is the first plugin — a *privileged default* plugin, but a plugin, with
no back door. If the SDK needs something this module does not expose, the contract is wrong, not the SDK.

## Rules

- **An interface a plugin implements grows only by `default` members.** Its abstract ones are what every
  plugin writes: `PluginType`'s `type()`/`fresh()`, `EditableType.editor`,
  `ComponentType`'s four, `SlotEditor`'s two, `Probe.probe`. An interface only the host
  implements (`StudioServices`, `PluginValues`, the contexts) may add abstract ones. A member an already-built
  plugin cannot survive is a Studio major (`easy-to-break.md`).
- **Nothing from a plugin crosses as a `Class<?>` the host must load**; compare by binary name (`TypeRef`).
- **No syntax tree and no Java text, in either direction**: an editor reads a value and writes one.
- **A service goes on `StudioServices` only when the host is the sole possible source of it** — a
  capability, never a vocabulary (`studio-services.md`).
- **Every surface is declared by steps; factories are method references**, with the two strings in
  `two-strings.md` kept. **A list surface is named by holder classes** (2026-10-28): one holder interface per
  step, its one method what the holder gives (`ToolbarHolder.toolbar()`); the host builds a holder by its
  no-argument constructor only when it asks. No supplier overloads, no field reflection, no overridable
  lifecycle: `onProjectOpened`/`onProjectClosing` are steps. **No public constructor on a value a plugin builds** (`no-public-constructor.md`).
- **The catalog degrades, never throws** (`catalog.md`). **No Jackson here.**
- **A plugin is one jar, named by its pom** (2026-10-27): the `botmaker.plugin` property names its
  `DeclaredPlugin` subclass, the coordinate is its id. `StudioPlugin` is sealed to `DeclaredPlugin`.
- **japicmp fails on any incompatible change, with no ignore list**; the baseline is `v0.24.0`,
  pinned ahead of its tag on 2026-12-17 (`value.Held` and `builtFrom` went for `builtBy`), so the next release is
  `--studio-api 0.24.0` (`japicmp.md`).

## Style

`../docs/refactor/00-conventions.md` applies. Two things specific to this module:

- **Javadoc is the deliverable.** A plugin author has this module's Javadoc and nothing else — no source of
  the host, no examples inside the repository. Every public member says what it is *for*, and every design
  decision that constrains an implementor (the callback that is not invoked on cancel, the label that falls
  back to the member name, the empty catalog meaning "declined to curate") is written down where they will
  read it.
- **No utility methods that are not about the contract.** A general-purpose helper that merely happens to be
  useful goes in a plugin or the toolkit.

## Building

```bash
mvn test        # the step tests, PaletteCatalogTest, SlotEditorTest, TypeRefTest, ManagedValuesTest,
                # StudioPluginDefaultsTest, the context defaults tests — the module's only behaviour
mvn verify      # the above plus japicmp against botmaker.japicmp.baseline (docs/architecture/japicmp.md)
mvn install     # com.github.BotMakerDev:botmaker-studio-api at the pom's main -SNAPSHOT
```

Published through JitPack, which serves each git tag under `com.github.BotMakerDev`; a tag's pom carries its
release version and `main` a `-SNAPSHOT` (umbrella doc 43). **The maintainer owns the publish** — releases are cut
from the umbrella with `sluice --studio-api <version>`.

Unlike `botmaker-session` and `botmaker-sdk` this module runs **no `flatten-maven-plugin`**: flatten exists to
bake a `${botmaker.*.version}` into the published pom, and this module's one pin, `botmaker.botapi.version`, is a
property of the same pom, which the release commit writes. Its
`jitpack.yml` runs `.jitpack/build.sh`, the umbrella's `tools/jitpack/build.sh` (umbrella doc 43 §6), with
`-Dbotmaker.japicmp.skip=true`.

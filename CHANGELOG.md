# Changelog

What each released version of `botmaker-studio-api` changes, in a few bullets. `ROADMAP.md` stays the
detailed engineering log; this is the short answer, and it is what `release.sh` publishes as the GitHub
Release body.

**`release.sh` refuses to cut a version with no section here** (`check_changelog`, decide pass, before
anything is tagged). If the top section still says `## [Unreleased]`, rename it to the version being cut and
date it.

Sections are `## [x.y.z] — YYYY-MM-DD`, newest first.

**This module's compatibility rule is stricter than any other in the repository, and every entry below should
be read against it:** a plugin's compiled `.class` files cannot be rewritten by anybody, so a change here
that an already-built plugin cannot survive is a **major** change, and one that only a Studio major release
is allowed to make. Additions arrive as `default` methods.

## [Unreleased]

- **A pool says its candidates in words** (2026-12-28): `PluginPool.saying` gives what a person reads for each one where
  it is picked by hand, as on the phone, and `said` reads it. Without it the Java of the value is shown. An addition.
- **A plugin's window learns who the bot is set to play as** (2026-12-27): `PluginValues.identity()`, `default`, gives a
  `BotIdentity`: the code a run of that account reads from bot-api's `RunIdentity`, and the words for the window.

- **A number typed for a choice is its position first**: of the choices 3, 5 and 10, `3` is the third one, as the
  console numbers them. A number that is no position is still read as a label (`Question.typed`).
- **`Ask.value(prompt, type, start)` shows its start on the console**, and an empty line takes it. Without a start, an
  empty line is asked again, as before.
- **Merged palettes keep the problems of each** (`PaletteCatalog.mergedWith`), also of a palette that could not be built
  and offers nothing.
- **`SlotContext.enclosingMethodSource()` is gone** (2026-12-26), a break: it named the bot's method around a slot as
  text, for a flow's value, and flows went on 2026-11-09. An editor that asked which call it is in keeps
  `enclosingExecutable()` and `parameter()`.
- **A number an assistant's tool or a run is given is finite**: `NaN`, an infinity and a number too large for a `double`
  are refused, naming the key.
- **`CallSchema.set` takes a varargs call with any number of elements**, and checks a call of any number of arguments.
- The Javadoc of the managed values, the packages, telemetry and component types says what is true now: a plugin's
  parameter is a method of a `@Param` group, and its files are in `plugins/<groupId>/<artifactId>/`.

## [0.24.0] — 2026-12-21

- **A plugin says what its showcase bot holds** (2026-12-19, plan `2026-12-19-plugin-window-guidance.md` phase 6).
  Studio's plugin window draws each type in a small bot it makes on the author's computer, the showcase. The new step
  `PluginDeclaration.showcase(ShowcaseHolder…)` (`StudioPlugin.showcase()`, `default`) gives a `Showcase`:
  `sample(Type.class, services -> expr)` is the value the *Looks like* tab's slot of that type holds;
  `constant`, `group` and `value` declare the open-set constants, classes and method values the plugin's editors list
  there; `resources("folder")` copies files of the plugin's jar into the showcase. Expressions are `Expr`s, built
  only when the host writes the showcase, with its services. Additive.
- **The palette is steps only; its annotations are gone** (2026-12-19, plan `2026-12-19-plugin-engine.md` phase 4).
  `@Palette`, `@Hidden`, `@PaletteDefault`, `@PaletteLabel`, `@Fills`, `@ReadsScreen`, `@Untraced`, `@EntryPoint`,
  `CatalogHolder`, `PluginDeclaration.catalog(Class)` and `PaletteCatalog.of(Class...)` are removed: a plugin names
  a `PaletteHolder` with `.palette(Holder.class)`, and a host reads `StudioPlugin.catalog()`, built from it.
  `PaletteSteps.untraced(Ref...)` marks calls a run's trace leaves out, and `readsScreen()`/`untraced()` list the
  marked members for a host that traces. **Breaks** every plugin that annotated a class or named a `catalog`
  holder: move each annotation to its step (`@Palette` → `offer`, `@Hidden` → `hidden`, `@PaletteDefault` →
  `byDefault`, `@PaletteLabel` → `label`, `@Fills` → `fills`, `@ReadsScreen` → `readsScreen`, `@Untraced` →
  `untraced`, `@EntryPoint` → `entryPoint`); the library it offers then needs no contract. Rides the v0.24.0
  baseline.
- **A plugin declares its palette by steps** (2026-12-19, plan `2026-12-19-plugin-engine.md` phase 3):
  `PluginDeclaration.palette(Holder.class)`, a `PaletteHolder` giving `palette.PaletteSteps`: `offer(Class, Category
  [, icon, label])`, `hidden`, `byDefault`, `label`, `fills`, `readsScreen` and `entryPoint`, members named by method
  reference, so the library it offers names no contract type. `PaletteCatalog.of(PaletteSteps)` catalogues it as the
  annotations did; `StudioPlugin.palette()` answers the steps; a plugin has a palette step or a `catalog` holder, not
  both. `Ref.Void0` names a `void` method of no argument. `FacadeEntry` carries its `entryPoints` (a new canonical
  constructor; the old one is kept). The annotations stay until every plugin has moved (phase 4).
- **`Expr.edited` is gone for `Expr.rewritten(change, rewrite)`; `CallSchema.set` follows `clearedOn`** (2026-12-19,
  plan `2026-12-19-plugin-engine.md` phase 2). A call's edit is a `CallSchema`'s `set` or `unset`; a rewrite no
  single call says (a part's fields written anew) is `rewritten`, kept when it evaluates to what `change` makes of
  the value and refused otherwise: `edited` without its appended form. `set` of a call now takes off what is `clearedOn` it, one way only, and does not write a call of no
  argument that would change nothing once the calls it takes off are gone (`set(setup, Setup::notPopup)` on
  `.popup()` only takes `.popup()` off). **Breaks** a plugin calling `edited`: unreleased since v0.23.0, it rides the
  v0.24.0 baseline.
- **A type's calls state what no signature says, once** (2026-12-19, plan `2026-12-19-plugin-engine.md` phase 1):
  `value.CallSchema.of(Button.class)` takes the facts `exclusive`, `after`, `implies`, `converts` and `clearedOn`,
  each naming calls by typed constants. Its `set(x, call, args)` rewrites the calls by them and keeps the rewrite when
  it evaluates to what the call makes of the bot's value, else appends the call. `unset`, `clear` and `convert` are
  the other edits. An edit a plugin wrote three times with `Expr.edited` is one call. New, compatible.
- **Asking the person running the bot is the contract's** (2026-12-18, spec `2026-12-12-ask-once-choices-design.md`,
  the user's call, so a plugin extends it): `ask.Ask.value(prompt, type[, start])` asks a value of any type,
  `Ask.one(prompt, choices[, label])` one of a list and `Ask.ordered(…)` several in the order picked, each answered as
  the object itself. A choice is shown by its `Labelled.label()`, an enum constant's name in words, else
  `String.valueOf`. The run's host asks through an `AskDoor` found by `ServiceLoader`; with none, the console asks
  (choices by number from 1 or by label, `2,1` for an order), and the end of its input cancels. A `String`, a whole
  or fractional number or a yes/no is typed as a line; any other type is read by the run's `ValueSpeller`.
- **A plugin's run asks with a `Question`** (2026-12-18): `RunChannel.ask(Question)` and
  `ask(RunStatus card, Question)` answer a bot-api `Answer`, a value's Java or the positions picked. The
  `AskKind` asks and `AskKind` itself are deprecated for removal; the host still answers them this release.
- **A plugin's run shows its question in a window of its own** (2026-12-18): implement `ask.AskWindow` (`show`,
  `close`) and pass it to `RunChannel.ask(card, question, window)`; the host asks everywhere else too, takes the first
  answer and closes the window. A host built before it ignores the window. `Question.startTyped()` gives a plain
  value's start as a person types it. The toolkit's `Asks.window` is one.
- **Breaking: `value.Held` and `builtFrom` are gone** (2026-12-17). Give a plain accessor for every part of a call
  (`writtenAs(Goal::of, Goal.Of::check)`): a method reference the bot wrote now reaches the factory as a stand-in of the
  parameter's type, which equals another of the same text and throws when called, and is written back as it was. A
  factory that asks such a part while it is made names the plugin's own method that does not:
  `.builtBy((Ref.Of2<…>) MyTypes::atLeast)`, which takes the factory's parts and may be private. `builtAs` and `when`
  stay.
- **`botmaker plugin validate` refuses an unannounced removal** (2026-12-16, `Migrate`'s javadoc): an element deprecated
  for removal with no rule, no body that is one and no `@Migrate.Dropped`, and a release that removes an element its
  last release did not announce so, unless the pom's `botmaker.removed` lists it. It warned before.
- **A deprecated element whose own body says what replaces it needs no `@Migrate` rule** (2026-12-16): a Studio of
  this release reads `holding(x) { return members(x); }` as the rule. A rule you write for it still wins.
- **A plugin sees every live run of the open bot and watches any one** (2026-12-15, plan
  `2026-12-15-explore-live-runs.md`): `Runs.going()` lists them oldest first as `ViewedRun`s, `Runs.onGoing` says when
  the list changed, and `Runs.watch(runId, RunWatcher)` hands one run's telemetry and the host's capture of what it
  shows (`RunWatcher.frame`, a `BufferedImage`; `unavailable` with why; `ended`) until the handle closes. The host
  captures a run only while a watch of it is open. All `default`: an already-built plugin is untouched.
- **`RunView.telemetry(byte[])`** (2026-12-15, `default`): every view of a run hears the run's telemetry, so a view
  whose target only the run knows (a run of several that picked its own device) learns it from what the run says.
- **`RunView.paint(Graphics2D, width, height)`** (2026-12-15, `default`): a run recorded with its boxes has each
  captured picture painted by the run's views before it is written, so the video shows what the plugin's own windows
  draw over the run. Draws nothing by default.
- **`Expr.allArgs(Ref)`** (2026-12-16, `default`): the arguments of every such call, in the order written, for a call a
  bot may write several times (`.over(a).over(b)`), where `args` reads the first alone.
- **`Expr.last(List<Ref>)`** (2026-12-16, `default`): which of several calls was written last, for calls that undo each
  other (`.marking().absent()`).

### Changed

- Built against botmaker-bot-api 0.3.0 (was 0.2.0).

## [0.23.0] — 2026-12-14

- **`Expr.has` and `args` read a step before a `then`** (2026-12-14, javadoc only): a step on a type the chain passed
  through is read, `has(HAS)` of `Need.when(fact).has(a, b)`; no signature changed.

### Added

- `PluginValues.member(set, named)`: the constant of an open set an expression names, `from(HOME.market)`'s argument
  read as `Member.of("HOME", "market")`, found by the host's own reading of the bot, never by its label or its value.
  What an editor reads a reference by without evaluating it (2026-12-14, plan `2026-12-14-tools-read-expr-parts.md`
  phase 1). A `default`, empty on a host with no project.
- `Expr.arg(Ref)`: the first argument of a call or of a factory held in a typed constant, `way.arg(WAY_OF)`, without
  `args(…).stream().findFirst()`; and `Expr.set(call, Optional)`, which sets the argument when one is given and keeps
  the expression otherwise, so one call's argument carries to another in one line:
  `way.set(Way::pick, setup.arg(Setup::fromPick))`. Both `default`.
- `Expr.all(Class)`: every part of an expression that is a kind, in the order written, so an editor finds the
  pictures of `TextField.of(Pictures.SEARCH).typesParameter(Login::email)`, which has no value of its own because of
  its method reference; and `Expr.is(Class)`, whether an expression is a kind whatever type its place takes
  (`TextField.of(…)` read off an `Input` field), what `as` checks. Both `default` (2026-12-14, plan
  `2026-12-14-tools-read-expr-parts.md` phase 2).

### Fixed

- An `Expr` step named on a supertype is the subtype's step when the subtype overrides it answering itself
  (2026-12-14, plan `2026-12-13-plugin-expressions.md` phase 12b): `Input::tried` added to a `Button` expression
  was refused as "no step of a Button", though the bot's `.tried()` on it compiles.

### Removed

- `ValueContext.source()` and `ValueContext.write(Object)` (2026-12-14, plan `2026-12-13-plugin-expressions.md`
  phase 10): `set(Object)` now answers `Optional<String>`, empty when written, else why not, as `write` did; a host
  still tells its status line. What the grammar could not read is shown from `expression(type).label()`, a part kept
  as written. `PluginValues.addClass(ManagedValue, String, Object)` went too: a class is added with its setup as an
  `Expr` (`Expr.call(Setup::named, Expr.of("Market"))`). `ComponentType`'s several factories, `DeclaredCall.when`,
  `Held`, `methods()`/`classes()` as names and `appendCall`'s method name stay: the SDK's elements, picture tags and
  plan parts are still written from objects, and a method name is typed into a reference by the slot it lands in.

- `value.weave` whole (`Weaver` and its build step; 2026-12-14, plan `2026-12-13-plugin-expressions.md` phase 9,
  never released): a plugin's classes are no longer woven and record nothing. A window or tool reads and edits a
  value as the bot wrote it, an `Expr`; a value a run made, with links its declared factory cannot rebuild, is refused
  by the host's writer, its message naming the type. The `Weaver` entry below describes the unreleased design.

### Added

- `Expr.then(call, args)` (2026-12-14): a call answering another type after an expression,
  `when.then(When::isUnset)` for `Need.when(Progress::boundGameId).isUnset()`; `Ref.then` checks it.
  `StudioServices.reference(type, typed)` gives the bot's own method by its reference as typed (`Puzzles::solve`,
  `Shapes.Account::email`), as the functional type you name, or with `Enum.class` a constant of one of the bot's
  enums (`TwoStepWay.SMS_CODE`); the host finds it in the bot's source, you parse nothing.
- What a write made, handed back by the host, so a plugin rebuilds no name (2026-12-14):
  `StudioServices.parameter(type, ParameterWrite)` the parameter a write declares, `component(type, set, record,
  component)` a record component's accessor (`Shapes.Account::email`), and `PluginValues.runParameter(Expr)` the
  during-a-run parameter an expression names, its type, value and age.
- `value.Expr` (2026-12-13): your window or tool reads and edits a value as the bot wrote it — the calls that build
  it, a constant or parameter it names, a plain value — instead of the object it evaluates to, so an edit keeps every
  call, constant and comment it did not touch. Name a call by method reference (`tree.set(Tree::wheel, Expr.of(5))`);
  every argument is an `Expr` (`Expr.of` for a plain value, one of `StudioServices.constants`/`parameters` for a
  named one); a varargs call's elements come as one `List`; a query of a varargs or overloaded method takes a typed
  constant (`Ref.Of2<Do, Goal[], Do> SERVES = Do::serves`). `ValueContext.expression(Class)` and `set(Expr)` read and
  write a slot; `Ref.callable`, `step` and `check` say why a call is refused.
- The host looks names up for you (2026-12-13, `default` methods): `StudioServices.constant(type, set, member)` gives
  the bot's constant of your open set as an `Expr`, `parameter(type, runParameter)` its parameter; never match a
  label. `Expr.supplier(body)` writes `() -> body` for a `Supplier` argument, `Expr.parameter()` says whether an
  expression names a parameter, and a parameter fits an argument typed `Params.Of` (`Need.atLeast(Farm::gold, 5)`).
- `Expr.made(factory, args…)` (2026-12-13): the same expression built by another factory or constructor call, every
  step after it kept as written — rename `Setup.named("Home").popup()` to `Setup.named("Shop").popup()`, or turn
  `Button.of(p)…` into `Button.cycling(List.of(p))…`. Refused for a factory that does not answer the type, and for an
  expression that starts with no factory (a constant).
- `Expr.made` across kinds and factories read like steps (2026-12-13): `has(factory)` asks whether the expression
  starts with that very factory, `args(factory)` gives its arguments, and a factory of another kind of the type
  (`Button.of` to `TextField.of`, both an `Input`) makes that kind, each step the kind's own of the same name.
- Edits every plugin would write itself (2026-12-13, `default` methods over the base forms): `removeAll(refs)`,
  `removeWhen(call, test)` (taken off when its argument reads so), `ensure(call)` (added unless there),
  `setOrRemove(call, value)` (null takes it off), and `edited(change, tidy, appended)`, which keeps the tidy form
  only when it evaluates to what `change` makes of the value, else appends, else throws the new `Expr.Refused` — the
  refusal a plugin's own edits throw too, its message what the window or tool shows. `as(kind)` gives the same
  expression as a kind of its type or what it is a kind of (`Expr<Input>` as the `Button` it is), so that kind's steps
  apply; a host-only member, which a plugin never implements.
- `Expr.list` and `Expr.elements()` (2026-12-13): a list argument the bot wrote, `List.of(a, b)`, read element by
  element and given back as a new list, the elements you kept staying as written.
  `PluginValues.add(set, member, Expr)` declares a new constant or field from its calls, and
  `addClass(set, member, Expr)` a new class from its setup's: neither evaluates the value.

### Changed

- **Break:** `PluginValues.appendCall(String method, Expr<?> call)` replaces `appendCall(String, Ref, Argument...)`,
  and `PluginValues.Argument` is gone: build the call with `Expr.call(Owner::method, …)`, a constant argument from
  `StudioServices.constants`.

- `value.weave.Weaver`: the build step `botmaker-plugin-parent` runs over a plugin's compiled classes. Every link and
  factory records its call in bot-api's `Chains`, and every value type gets a `$named(String)` reference for a bot's
  constant, so the host can read and write the plugin's values as the calls that built them, with nothing from the
  plugin's author. A sealed interface hands its name to a permitted class: a permitted class of its own would break
  a bot's exhaustive `switch`. Each woven class keeps its calls in a field of its own (`Chains.Recorded`), and each
  wrapper loads its `Method` once as a dynamic constant: about 150 ns per recorded call.

- `PluginValues.calledBots()` (2026-12-09): the bots the bot links to call, by their constant's name in the host's
  `calls/Bots.java`, so a plugin's tool can hold one (the SDK's `edit_plan press then=`). A compatible default.

- **`PluginPool.lentToCalls()`** (2026-12-09): the pool's pick is lent to every bot the run calls that declares the
  same parameter, laid over the values its top keeps for it; `isLentToCalls()` reads it. Compatible.

- `Runs.start(RunEntry, Map, List<Pin> pins)` (2026-12-06, plan `2026-12-06-tool-walks-and-rests.md` phase 1): every
  lone run is now dealt a row of the bot's pools, and a plugin pins part of it, so its tool runs its entry on what its
  user looks at. A `default` calling the two-argument start: compatible. A pin is `run.Pin`: `Pin.of(pool, value)`, a
  value of one of the plugin's pools that the host writes as the dealing does, or `Pin.written(text)`, a pin its user
  wrote, handed on unread; a plugin never writes a value as Java.

- A scope's key parts (2026-12-05, plan `2026-12-04-params-variants.md` phase 5d): `Scope.andKey(typeName)` and
  `ScopePart.key(typeName)` name a key type the bot's author made (bot-api's `Key`) by binary name, its value left to
  the host, which fills it from the run's parameter of that type. A lock whose key the run lacks is not taken.
  `ScopePart.axis()` and `axisType()` answer an `Optional`, empty for a key part, and `ScopePart.key()` its type name.
  `starts(…)` is asked for a lone run too, with no picks.
- Scopes and locks (2026-12-04, plan `2026-12-04-params-variants.md` phase 5c): `run.ScopeAxis` (a plugin's own enum,
  `identity()` marking the axis values are kept per), `run.ScopePart`, `run.Scope` (`contains`, `project`) and
  `run.Lock` (a scope and how many live runs may hold it at once). The host counts every bot's runs of this PC
  together, value by value. `starts(Holder.class)` (`StartHolder`, `run.RunStart`): what a run about to start is, given
  what it was dealt, its scope and the locks it holds its whole life. `run.RunLocks`: a lock a run takes while it
  goes, refused while it is full, freed at the run's end.
- Built against botmaker-bot-api 0.2.0 (was 0.1.0).

### Changed

- **Breaking: links are never declared** (2026-12-12, plan `2026-12-11-recorded-chains.md` phase 8): `@Link`,
  `Wither`, `DeclaredCall.with`, `withEach` and `flag` (and the same on `DeclaredCallType`), `with(wither, held,
  apply)`, `ComponentType.withers()` and the inference of links from a type's methods are removed. The weaver records
  every call that builds a plugin's value, so a plugin author deletes those lines and writes plain Java: any public
  method answering its own type is a link, any public constructor of a woven class a chain's head (`ConstructionSites`
  weaves each `new X(…)` outside X's nest, for a concrete class with links of its own or inherited). A record's
  canonical constructor records nothing: the plugin's own code calls it to copy a value, and a copy that claimed to be
  `new X(every component)` would lose the value's links; a plugin edits a value its bot wrote through bot-api's
  `Chains.withArgs`/`without` instead. `writtenAs` and `Held` stay for a factory's own parts.
- **Breaking: `PluginPool.claiming` answers `Lock`s** (2026-12-04): a run dealt a candidate holds those locks, typed,
  instead of text keys; `claimedWith` is `locksWith`. A plugin's run takes a lock while it goes through `RunLocks`,
  no longer through `Claims`, which is the bot's own now.

- `ParameterWrite.rows(group, name, records, record)` and `ParameterWrite.Rows` (2026-12-01): a during-a-run
  parameter holding a list of one record of a plugin's `ManagedOpenSet.OfRecords`, starting empty (the SDK keeps a
  shaped readout's rows so, `List<Shapes.GoogleAccount>`). Compatible.
- **A pool for one of your types** (2026-11-30): `PluginPool.fills(GoogleAccount.class)` gives this PC's candidates
  for every parameter of the bot of exactly that type which changes outside a run. `PluginPool.type()` names what a
  pool deals. Two pools for one type are refused. The host deals each such parameter of one run a different
  candidate.

### Changed

- **Break: `PluginPool.parameter()` answers an `Optional`**, empty for a type pool.

## [0.22.0] — 2026-11-30

### Added

- **`StudioServices.calls()`, a plugin's call of a bot** (2026-11-29, plan `2026-11-29-bot-calls-local.md` phase 8):
  `run.BotCalls.start(CalledBot, values, claims)` runs a bot the plugin's own pom links as a `<type>bmk</type>`
  dependency, as its own process, and answers a `run.CallHandle` at once (`runId()`, `ended()`, the bot-api
  `CallResult`, and `stop()`). Values are by the called bot's parameter name (`Group.method` where two groups share one),
  typed: a string, a boxed primitive, a `Duration`, a JDK or bot-api enum, a `Secret` (by its name). Anything else, an
  unlinked bot or a claim another run holds is refused with an `IOException` in the user's words. Compatible: a
  `default` answering `BotCalls.NONE`.

### Changed

- **`params.Param`, `Pools`, `Pool` and `Claims` moved to `botmaker-bot-api`** (2026-11-29, spec
  `2026-11-29-bot-contract-design.md`), which this module now depends on at `compile`: `com.botmaker.bot.params.Param`
  and `com.botmaker.bot.pools.{Pools, Pool, Claims}`. A plugin that names one changes its import; a bot is repaired
  by Studio's upgrade. `Pool.fills` takes bot-api's `Params.Of` instead of `Ref.Of1`; `Farm::account` still compiles.
- Built against botmaker-bot-api 0.1.0.

### Added

- **How a run is going, `run.RunStatus`** (2026-11-29, replaces the unreleased `RunChannel.waiting(words)` of
  2026-11-28): a plugin's code in a run tells its status by `RunChannel.status(RunStatus.of("Signing in")
  .progress(3, 7).fact("Account", "gerard").picture(png, "The number").waitsOnYou())`, `RunStatus.none()` to clear it.
  Every surface draws it (the Runs window, the editor bar, the status bar, the desktop notice, the phone); a status
  that waits on its user is the card's amber state, and nothing is asked back. Capped, never refused for size: a
  headline over 500 characters, a fact's name over 40 or value over 200 cut; past 6 facts or 6 pictures, or a picture
  over 512 KB, dropped. PNG or JPEG only. Its default prints a waiting status's words. Compatible.
- **An ask with a card**, `RunChannel.ask(RunStatus card, AskKind kind, List<String> choices)` (2026-11-29): the
  question shows the run's card, pictures included (a captcha's tiles), and is answered in place; its default asks the
  old `ask(kind, prompt, choices)` with the card's headline. Compatible.
- **A plugin's own status view**, `statusViews(MyStatusView.class)` (2026-11-29): a `StatusViewHolder` gives a
  `run.StatusView`, a JavaFX node the host shows in a run's pane and the Runs window's full view, built from the
  run's status (`StatusView.Context`: run id, status, the open ask, `answer`, services), told each new status by
  `update` and closed once hidden. `StudioPlugin.statusViews()`, final in `DeclaredPlugin`. Compatible.

- A window that comes back after a rebind (2026-11-28, compatible): `Dialogs.keep(window, key)` hands the host a
  window of yours; before the host replaces your plugin's loader (a dev Reload, a rebuilt jar, the project's
  libraries changed, a project switch) it asks the key what the window shows and closes it, and once the same
  project binds again hands the key to your `reopen(MyWindows.class)` holders (`ReopenHolder.reopen(key, services)`,
  `StudioPlugin.reopen`). A window left open ran your classes on a closed loader and failed at its next class load.
  The toolkit's windows call `keep` themselves.

- A set of records (2026-11-27, compatible): `ManagedValue.openSet(id).ofRecords().in(holder)` declares a class of
  records nested in it, data only (`Shapes { record RecentApp(String name, List<Badge> badges) {} }`), as
  `ManagedOpenSet.OfRecords`. `PluginValues.records(set)` lists each record with its components and
  `PluginValues.addRecord(set, name, components)` declares one; a `PluginValues.Component` holds a JDK class
  (`Component.of("name", String.class)`) or another record of the set (`Component.ofRecord("badges", "Badge")`),
  alone or `listed()`. A record with a component no `Component` says is not listed. A plugin built earlier whose
  exhaustive `switch` over every kind of `ManagedOpenSet` meets the SDK's `Shapes` throws `MatchException`: give such
  a switch a `default` (japicmp sees no break, as with `ManagedClasses`, 2026-10-16).

## [0.21.0] — 2026-11-27

### Added

- `RunView.background()` and `BackgroundLaunch(spec, backend)` (2026-11-27, compatible): a view says what its bot would
  have started in a private display, so the host's Remote Pilot can offer Background mode for it. The plugin names the
  launch target and the display backend; the host brings the display up, launches the game and routes the phone
  through it. A plugin that does not override it offers none.
- `RunView.start(StudioServices, ViewedRun, Runnable)` and `ViewedRun(id, bot, properties)` (2026-11-27): a view is
  told which live run it was built for and, for a run started beside the open bot (`SideRuns.start`), the run
  properties it was started with, so a plugin that runs several at once can show each run's own window or emulator.
  The default calls the old `start`, so no view changes. Compatible.

- `PluginPool.noting(Noting<T>)` and `PluginPool.noteOn(T, Picks, StudioServices)` (2026-11-27): a plugin's pool
  gives words about a row dealt one candidate, given the row's earlier picks, which the Runs window shows on that row
  with ⚠ (an account dealt where it disagrees with what the place last read). A note never changes what is dealt; a
  noting that throws fails the dealing with the plugin named. Compatible.

- `PluginPool.claiming(Claiming<T>)` and `PluginPool.claimedWith(T, StudioServices)` (2026-11-27): a plugin's pool
  names keys a run dealt one candidate holds alone, as `Claims.claim` names them, so a shared desktop goes to any
  number of runs but its mouse to the one that takes it over. The host deals the candidate only while every key is
  free, and the run holds them from its start, so its own claim of one is granted. Compatible.
- `PluginPool.sharing(Sharing<T>)` and `PluginPool.sharedBy(T)` (2026-11-27): a plugin's pool says how many live
  runs may hold one candidate at once (`Sharing.ANY` for no limit), so a desktop many games play on is dealt to
  several runs while an emulator instance goes to one. Without it each candidate still goes to one run. Compatible.
- `views(Holder.class)` (`RunViewHolder`, `run.RunView`, `run.ViewTarget`, `StudioPlugin.runViews()`): a plugin names
  what the host's Remote Pilot shows of one live run, a window, emulator, monitor or the desktop, with the reason
  when there is nothing to show; the host does the capture, encoding and input. A default step: a plugin that
  declares none shows the run's place. Compatible.
- `RunView.overlay(byte[])` (2026-11-27): the plugin turns one telemetry frame of its run into the message the phone
  draws over the picture, since the host knows no plugin's frame format. A default member; empty draws nothing.
  Compatible.
- A host also asks for a view while no run goes (2026-11-27), so the pilot shows what a run would; a view may be built
  and dropped without a run.

- `Runs.start(RunEntry, Map<String, ?>)`: a plugin's own window starts an entry it declared with arguments it asked
  its user for (a goal typed beside the button), checked against the entry's `takes` record and refused on the
  status line when one does not fit. A default: a host that cannot hand arguments on starts the entry only when none
  is given. Compatible.

## [0.20.0] — 2026-11-24

### Removed

- `Param.visibility()`, `Param.EDITOR`, `Param.PUBLIC`, `Param.Visibility` and `Param.Shown.visibility()`, deprecated
  since 2026-11-04: every parameter is the user's, shown in the Parameters window and the Runner alike. A plugin
  declares its parameter with `shown(description)`; `shown(description, visibility)` and `ManagedParam.visibility()`
  went. A bot's `@Param(visibility = …)` is dropped by Studio's upgrade, which still reads it to move an old field.
  Binary-incompatible: the baseline is pinned ahead to `v0.20.0`.

## [0.19.1] — 2026-11-22

### Added

- `History.together(label, writes)`: a plugin's writes that need not see each other made together, as one step, or
  none of them; the first refusal is the answer. Each write answers at once and is made when `writes` ends, so a
  host sends them in one go: the Screens map's Tidy, sixty setup writes. A read inside sees the bot as before. A
  default method: a host that does not send writes together runs it as `batch`.

## [0.19.0] — 2026-11-21

### Added

- A plugin's run can have a companion: the step `companions(Holder.class)` names holders implementing
  `CompanionHolder`, whose `companion()` gives a fresh `run.RunCompanion` each run. It says which of the plugin's
  `RunEntry`s it `serves()`, and the core calls `start(RunContext)` when such a run starts and `stop()` when it ends,
  whether or not Studio is open; Studio never runs one. `RunContext` gives the entry and the project's
  `StudioServices`. `StudioPlugin.runCompanions()` is a default, so compatible.
- A plugin under development restarts its own run on its rebuilt jar: `StudioServices.devReload(RunEntry)` stops the open
  project's run, reloads every plugin over its jars as they are now and starts the reloaded plugin's same entry,
  answering `run.DevReload.Started` once accepted (the caller's instance is closing) or `DevReload.Refused` with why:
  not in dev mode, the plugin did not load, no such entry. A host that does not reload answers
  `DevReload.REFUSED_HERE`. Compatible.
- A plugin's run takes typed parameters: `RunEntry.takes(Params.class)` names a record whose components, read as an
  assistant tool's are (`@Describe`, optional, enums, nested records), are what the run takes; `schema()` lists them
  and `needsArguments()` says whether any is required (such an entry stays off Studio's bar). The host checks what
  it is given against them before the start, a refusal naming the field, and the run's main reads them with
  `run.RunArguments.read(Params.class)`, a field left out null. `ToolSchema.of(record)` and
  `ToolSchema.build(record, values)` read a record's schema and build one from values. Compatible.
- A method value of a generic type keeps its arguments: `ManagedValue.method(…).in(…).startsAs(Owner::noTargets)`
  takes the method's whole return type (`List<Launcher>`) and its first value from a static method of no argument,
  and `ManagedMethod.form()` says that type (the class itself for one declared by `holds`). The host writes a created
  method with it, and repairs on bind a method a host wrote raw (`List launchTargets()`), which no reader could edit.
  Declare a `List` or any generic value by `startsAs`, not by `holds` and a cast. Compatible.

### Changed

- Every file states its license and copyright by REUSE (`REUSE.toml`, `LICENSES/`), every Java source starts with
  its SPDX header, and the `reuse` workflow checks both on each push.
- Licensed under PolyForm Noncommercial 1.0.0, copyright LiQiyeDev: free for any noncommercial use, commercial use
  needs a license from LiQiyeDev. Releases up to v0.18.0 stay CC0 1.0.

## [0.18.0] — 2026-11-16

### Added

- **A run's own values of this PC** (2026-11-15, compatible; `managed.RunHostValues`): your plugin's runtime code
  reads one of its `HostHolder` values with `RunHostValues.read(VALUE)` and changes it with `update(VALUE, kept -> …)`,
  which reads and writes under the folder's lock so several runs keep each other's changes. Only your own jar's
  values are answered; BotMaker commits what a run changed when it ends. Outside a run started by BotMaker both
  answer empty or say why.

- **Setup work holds what a run could be dealt** (2026-11-15, compatible; `StudioServices.liveRuns()`,
  `run.LiveRuns`): `hold(parameter, value, by)` holds a value of a parameter your pool fills in the host's registry of
  live runs until the returned `Held` is closed or the process ends, so a start of several runs is dealt another; it
  throws `LiveRuns.Taken`, in the user's words, when a live run holds it. A host with no registry answers
  `LiveRuns.NONE`, whose holds hold nothing.
- **Pools: several runs of a bot at once** (2026-11-15, compatible; `params.Pools`, `params.Pool`): a `@Pools` class of
  the bot's `params` package holds pools, each filling one parameter by method reference
  (`Pool.of(a, b).fills(Farm::account)`, `Pool.all(Hero.class).take(3).fills(Farm::team)`, `.each(n)`, `.rotate()`).
  The parameter itself is unchanged; the host deals each run its elements. A lambda given to `fills` is refused.
- **`params.Claims`** (2026-11-15, compatible): `claim(key)` holds a value only a running bot knows so no other live
  run takes it, `release(key)` frees it early. Served by the run's agent; without one every claim is granted.
- **A plugin's pools** (2026-11-15, compatible; the step `pools(…)`, `PoolHolder`, `run.PluginPool`, `run.PoolOffer`,
  `StudioPlugin.pools()`): `PluginPool.fills(MY_PARAM).from(MyPools::candidates)` gives the values this PC has for
  one of your own parameters, which the host deals to several runs at once, one each. `.narrowedBy(…)` leaves the
  candidates that go with the row's earlier picks (`Picks.of(parameter)`); `.offering(…)` answers ways to have more
  (`PoolOffer.of(title, action)`), which only the user's click runs. Nothing changes for a plugin that declares none.

- **`StudioServices.sideRuns()`** (2026-11-15, compatible; `run.SideRuns`, `run.SideRun`): run a bot that is not the
  open one, beside it, with or without a bot open. `start(folder, properties, environment)` compiles a project folder
  or an unpacked `.bmk` when its sources changed and starts it in its own process; the properties are its `-D`s, and
  the environment reaches only the process, never its command line. The default is `SideRuns.NONE`, which refuses.
- **`SideRuns.catalogCopy(repo)`** (2026-11-15, compatible, a `default` that refuses): the run copy of a catalog bot
  (`owner/repo`) for a plugin that runs one of its own, such as the SDK's Google sign-in: its newest approved
  release, the `.bmk` checked against the catalog's sha256, kept once, and the last copy offline. Only a bot the
  catalog ranks official is got this way, as no trust sheet is shown.

## [0.17.1] — 2026-11-13

### Added

- **`StudioServices.hostHistory()`** (2026-11-13, compatible): the undo of your values of this PC, a `History` like
  `history()`'s, for your window's own ↶/↷. One step per `hostValues()` write, a `batch` one too; it never takes back
  the bot's code, and the editor's ↶ never takes back these values. Served with or without a bot open; a host that
  keeps no such folder answers `History.NONE`.

- **`managed.HostHolder`, `ManagedValue.onHost()` and `StudioServices.hostValues()`** (2026-11-12, compatible): a
  holder enum that implements `HostHolder` holds your plugin's values of this PC, every bot's (its emulators, their
  instances), under a `@ManagedMarker` annotation of their own. Declare them with `ManagedValue.method`/`openSet` as a
  bot's, and read and write them through `services.hostValues()`, the same `PluginValues` with the same editors.
  No bot run reads them and no secret is one. `ManagedValue.param` refuses a host holder. `hostValues()` is a
  `default` answering `PluginValues.NONE` until a host keeps the folder.

## [0.17.0] — 2026-11-10

No source changes since v0.16.0; re-released for updated upstream pins.

### Added

- **`RunEntry.offBar()`, `RunEntry.onBar()` and `Runs.start(RunEntry)`** (2026-11-09, compatible): declare a run
  `RunEntry.of("Keep exploring", KeepExploring::main).offBar()` and the host puts no toolbar button for it; your
  plugin's own window starts it with `services.runs().start(entry)`, run exactly as its button would be. The entry stays
  declared, equal to its on-bar copy, and the assistant still lists and runs it. `start(RunEntry)` is asynchronous and
  advisory: refused while a run goes or when no loaded plugin declares the entry; `Runs.NONE` ignores it.
- **`@Param.WrittenByRun`** (2026-11-09, compatible): put it on a plugin's own group annotation to say only a run
  writes the values of a group it marks. A host then locks such a group on the canvas whole; the SDK's `@Facts` carries
  it.
- **A varargs `@Link` is one list part** (2026-11-06): `.serves(A, B)` reads and writes as one part holding every
  argument, its wither taking the array and its accessor giving a `List` or an array. `CallDeclaration.withEach` declares
  one for a JDK type or an odd name, as `.with` does for a single value; it refuses a wither that is not varargs.

- **`StudioServices.hasUi()`** (2026-11-05), `default` true: false in a host with no user interface attached, such as
  the core serving a bot with no Studio. There `dialogs()` is the new `Dialogs.NONE` (every chooser cancelled, no
  dialog shown) and `theme()` the new `Theme.PLAIN` (nothing applied), so a window request is answered, never thrown.
  Compatible.
- The javadoc of `PluginDeclaration.onProjectOpened` and `StudioServices.hasUi()` says that an open step runs once in
  each host process (Studio and the headless core). A step that asks the user something checks `hasUi()` first.

### Documented

- `CallSteps` says how a chain through another class is declared (2026-11-04): `writtenAs(When::atLeast,
  Test::when, Test::limit)`, the receiver written by its own class's declaration. No signature changed.

### Changed (breaking)

- **A parameter's category is its group class** (2026-11-05). `Param.category()` and `Param.Shown.category()` are
  removed, and `ManagedParam`'s `shown` step takes only the line under the parameter and its visibility:
  `.shown("Who the bot greets first", Param.Visibility.PUBLIC)`. The Parameters window lists a parameter under the
  class that holds it, the class `.in(…)` names, so a plugin that wants two headings declares two holders. Studio's
  upgrade strips `category = …` from a bot.
- **A holder is a constant of the marker's `Holder` enum** (2026-11-04). The marker's id enum names it, `enum Id
  implements ManagedId<Holder>`, and `ManagedValue.method`, `param` and `openSet` return steps whose `.in` takes
  only that `Holder`: `in(String)` is gone, and `.in(Other.X)` does not compile. A constant is UPPER_SNAKE and
  names the class `FLOW_LAYOUT` → `FlowLayout`; another spelling, or two constants whose class names differ only
  by case, is refused at declaration. `ManagedValue.holder()` still answers the simple name. To move a plugin:
  add `enum Holder { … }` beside `Id`, one constant per class your values sit in, and write `.in(Holder.X)`.

### Added

- `@Param.Kept(at)` (2026-11-04), compatible: when a run last wrote a during-a-run parameter's value, on its method in
  `params`. A host's fit keeps it with the value; it never reaches a starting copy.
- `PluginValues.runParameters`, `addRunParameter` and `forgetRunParameter`, with `RunParameter` and `ParameterWrite`
  (2026-11-04), compatible: a plugin lists the values a run keeps with their age, adds such a parameter with its own
  annotations on it, and sets one back to its starting value. A parameter changed outside a run never crosses.

### Changed

- **`ManagedValue.param` needs a marker methods may carry** (2026-11-04): a plugin's parameter is a method of its
  group in the bot's `params/` folder, never a holder's field. A marker whose `@Target` leaves out `METHOD` is
  refused when the plugin declares a parameter; one with `METHOD` and without `FIELD` is accepted now.

### Added

- **`@Param` on a class: a parameter group** (2026-11-04). Each no-argument instance method of a class marked
  `@Param` in the bot's `params` package is one parameter, whole — name, type, and this computer's value as its
  body; the package is never committed, and `starting-params/` holds the author's starting values. `@Param.Shown`
  (on a method) gives its category and description, else the class's own, and `changes()`: `Param.Changes`
  `OUTSIDE_RUN` (the Parameters window edits it, the default) or `DURING_RUN` (the bot writes it).
  `Param.Visibility`, `Param.EDITOR`/`PUBLIC` and both `visibility()` members are deprecated for removal: a value
  only the author sets is the bot's data, not a parameter. `@Param` on a field still works and is deprecated for
  removal: Studio's upgrade will turn such fields into a group.

- **`PluginState` and `StudioServices.stateDir()`**: a plugin keeps what this machine learned about a bot in its
  own folder of it, `<bot>/.botmaker/plugins/<group>/<artifact>/`. `PluginState.folder(botDir, groupId,
  artifactId)` names it the same way for the host and for the plugin's runtime (a run's `user.dir` is the bot).
  The host keeps it out of git, publish, `.bmk` and Versions, and keeps it when a run copy moves to a newer tag.
  `stateDir()` is a default answering empty. Compatible.
- **`run.RunEntry`, `RunEntryHolder` and the step `runs(MyRuns.class)`**: a plugin offers runs of its own beside
  the bot's `main`. An entry is a title and a `main(String[])` named by method reference
  (`RunEntry.of("Explore map", ExploreMap::main)`), checked when it is built. The host runs it as it runs the bot,
  with the bot's value-holder class names as `args`. Two entries of one plugin with one title are refused.
  `StudioPlugin.runEntries()` is a default. Compatible.
- **`run.ReportView`, `ReportViewHolder` and the step `reportViews(MyReportViews.class)`**: a plugin offers charts
  in the host's reports of the bot's runs. A view has a title, a `Chart` (bars, bars by day, lines, heatmap, donut,
  table) and one of the plugin's own line-value keys (`TraceLine.values`), or two for a grid (`against`). It can
  also name one level (`only`), count every line carrying the key (`counting(Lines.EVERY_LINE)`) and add up a
  number instead of counting (`weighedBy("millis")`). `StudioPlugin.reportViews()` is a default. Compatible.
- **`palette.@ReadsScreen`**: marks a method whose result was read off the game's screen. A host that traces
  calls marks that result in the run's log and hides it in anything that leaves the machine. Compatible.
- **`run.RunChannel`, and the step `onBotRun(Owner::started)`**: a bot's run hands each plugin a channel to its
  host before the bot's `main` runs. Through it the plugin's runtime writes its log lines (a `TraceLine`, with the
  cause), its run's details (an opaque map), its own encoded frames (read back by its own overlay through
  `Runs.onTelemetry`), reads and sets the run's debug switch, and asks the runner a question
  (`ask(AskKind, prompt, choices)`, empty when the host cannot ask). Only the host implements it; every member is
  `default`. `RunChannel.console()` is what a run with no host gets: lines on the console, the rest dropped. Compatible: nothing a built plugin uses changes.
- **`RunChannel.folder()`**: the run's own folder, where the host keeps the run's log; a plugin keeps the files it
  saves during the run beside it. Empty when no host keeps one. Compatible.
- **`run.AskKind`**: what a question asks for — text, a number, a whole number, yes/no, one of a list.
- **`TraceLine.values()`**: a line a plugin gives its `RunChannel` carries values by keys of its own
  (`screen` → `Home`). The host keeps them in the run's log and offers each as `plugin.<key>` to group reports by;
  it reads no key. The ten-part constructor stays and gives no values. Compatible.

## [0.15.0] — 2026-11-10

### Added

- **`RunEntry.offBar()`, `RunEntry.onBar()` and `Runs.start(RunEntry)`** (2026-11-09, compatible): declare a run
  `RunEntry.of("Keep exploring", KeepExploring::main).offBar()` and the host puts no toolbar button for it; your
  plugin's own window starts it with `services.runs().start(entry)`, run exactly as its button would be. The entry stays
  declared, equal to its on-bar copy, and the assistant still lists and runs it. `start(RunEntry)` is asynchronous and
  advisory: refused while a run goes or when no loaded plugin declares the entry; `Runs.NONE` ignores it.
- **`@Param.WrittenByRun`** (2026-11-09, compatible): put it on a plugin's own group annotation to say only a run
  writes the values of a group it marks. A host then locks such a group on the canvas whole; the SDK's `@Facts` carries
  it.
- **A varargs `@Link` is one list part** (2026-11-06): `.serves(A, B)` reads and writes as one part holding every
  argument, its wither taking the array and its accessor giving a `List` or an array. `CallDeclaration.withEach` declares
  one for a JDK type or an odd name, as `.with` does for a single value; it refuses a wither that is not varargs.

- **`StudioServices.hasUi()`** (2026-11-05), `default` true: false in a host with no user interface attached, such as
  the core serving a bot with no Studio. There `dialogs()` is the new `Dialogs.NONE` (every chooser cancelled, no
  dialog shown) and `theme()` the new `Theme.PLAIN` (nothing applied), so a window request is answered, never thrown.
  Compatible.
- The javadoc of `PluginDeclaration.onProjectOpened` and `StudioServices.hasUi()` says that an open step runs once in
  each host process (Studio and the headless core). A step that asks the user something checks `hasUi()` first.

### Documented

- `CallSteps` says how a chain through another class is declared (2026-11-04): `writtenAs(When::atLeast,
  Test::when, Test::limit)`, the receiver written by its own class's declaration. No signature changed.

### Changed (breaking)

- **A parameter's category is its group class** (2026-11-05). `Param.category()` and `Param.Shown.category()` are
  removed, and `ManagedParam`'s `shown` step takes only the line under the parameter and its visibility:
  `.shown("Who the bot greets first", Param.Visibility.PUBLIC)`. The Parameters window lists a parameter under the
  class that holds it, the class `.in(…)` names, so a plugin that wants two headings declares two holders. Studio's
  upgrade strips `category = …` from a bot.
- **A holder is a constant of the marker's `Holder` enum** (2026-11-04). The marker's id enum names it, `enum Id
  implements ManagedId<Holder>`, and `ManagedValue.method`, `param` and `openSet` return steps whose `.in` takes
  only that `Holder`: `in(String)` is gone, and `.in(Other.X)` does not compile. A constant is UPPER_SNAKE and
  names the class `FLOW_LAYOUT` → `FlowLayout`; another spelling, or two constants whose class names differ only
  by case, is refused at declaration. `ManagedValue.holder()` still answers the simple name. To move a plugin:
  add `enum Holder { … }` beside `Id`, one constant per class your values sit in, and write `.in(Holder.X)`.

### Added

- `@Param.Kept(at)` (2026-11-04), compatible: when a run last wrote a during-a-run parameter's value, on its method in
  `params`. A host's fit keeps it with the value; it never reaches a starting copy.
- `PluginValues.runParameters`, `addRunParameter` and `forgetRunParameter`, with `RunParameter` and `ParameterWrite`
  (2026-11-04), compatible: a plugin lists the values a run keeps with their age, adds such a parameter with its own
  annotations on it, and sets one back to its starting value. A parameter changed outside a run never crosses.

### Changed

- **`ManagedValue.param` needs a marker methods may carry** (2026-11-04): a plugin's parameter is a method of its
  group in the bot's `params/` folder, never a holder's field. A marker whose `@Target` leaves out `METHOD` is
  refused when the plugin declares a parameter; one with `METHOD` and without `FIELD` is accepted now.

### Added

- **`@Param` on a class: a parameter group** (2026-11-04). Each no-argument instance method of a class marked
  `@Param` in the bot's `params` package is one parameter, whole — name, type, and this computer's value as its
  body; the package is never committed, and `starting-params/` holds the author's starting values. `@Param.Shown`
  (on a method) gives its category and description, else the class's own, and `changes()`: `Param.Changes`
  `OUTSIDE_RUN` (the Parameters window edits it, the default) or `DURING_RUN` (the bot writes it).
  `Param.Visibility`, `Param.EDITOR`/`PUBLIC` and both `visibility()` members are deprecated for removal: a value
  only the author sets is the bot's data, not a parameter. `@Param` on a field still works and is deprecated for
  removal: Studio's upgrade will turn such fields into a group.

- **`PluginState` and `StudioServices.stateDir()`**: a plugin keeps what this machine learned about a bot in its
  own folder of it, `<bot>/.botmaker/plugins/<group>/<artifact>/`. `PluginState.folder(botDir, groupId,
  artifactId)` names it the same way for the host and for the plugin's runtime (a run's `user.dir` is the bot).
  The host keeps it out of git, publish, `.bmk` and Versions, and keeps it when a run copy moves to a newer tag.
  `stateDir()` is a default answering empty. Compatible.
- **`run.RunEntry`, `RunEntryHolder` and the step `runs(MyRuns.class)`**: a plugin offers runs of its own beside
  the bot's `main`. An entry is a title and a `main(String[])` named by method reference
  (`RunEntry.of("Explore map", ExploreMap::main)`), checked when it is built. The host runs it as it runs the bot,
  with the bot's value-holder class names as `args`. Two entries of one plugin with one title are refused.
  `StudioPlugin.runEntries()` is a default. Compatible.
- **`run.ReportView`, `ReportViewHolder` and the step `reportViews(MyReportViews.class)`**: a plugin offers charts
  in the host's reports of the bot's runs. A view has a title, a `Chart` (bars, bars by day, lines, heatmap, donut,
  table) and one of the plugin's own line-value keys (`TraceLine.values`), or two for a grid (`against`). It can
  also name one level (`only`), count every line carrying the key (`counting(Lines.EVERY_LINE)`) and add up a
  number instead of counting (`weighedBy("millis")`). `StudioPlugin.reportViews()` is a default. Compatible.
- **`palette.@ReadsScreen`**: marks a method whose result was read off the game's screen. A host that traces
  calls marks that result in the run's log and hides it in anything that leaves the machine. Compatible.
- **`run.RunChannel`, and the step `onBotRun(Owner::started)`**: a bot's run hands each plugin a channel to its
  host before the bot's `main` runs. Through it the plugin's runtime writes its log lines (a `TraceLine`, with the
  cause), its run's details (an opaque map), its own encoded frames (read back by its own overlay through
  `Runs.onTelemetry`), reads and sets the run's debug switch, and asks the runner a question
  (`ask(AskKind, prompt, choices)`, empty when the host cannot ask). Only the host implements it; every member is
  `default`. `RunChannel.console()` is what a run with no host gets: lines on the console, the rest dropped. Compatible: nothing a built plugin uses changes.
- **`RunChannel.folder()`**: the run's own folder, where the host keeps the run's log; a plugin keeps the files it
  saves during the run beside it. Empty when no host keeps one. Compatible.
- **`run.AskKind`**: what a question asks for — text, a number, a whole number, yes/no, one of a list.
- **`TraceLine.values()`**: a line a plugin gives its `RunChannel` carries values by keys of its own
  (`screen` → `Home`). The host keeps them in the run's log and offers each as `plugin.<key>` to group reports by;
  it reads no key. The ten-part constructor stays and gives no values. Compatible.

## [0.14.1] — 2026-11-01

### Added

- **`@Link`**: mark a method of your own type that answers a copy with one thing changed, and every
  declaration of the type chains it with no `.with`/`.flag`. `x(A)` is read by `x()` (or `isX()` for a
  `boolean`), the flag `x()` by `boolean isX()`; a mark on an interface method covers every implementation.
- **`writtenAs(Owner::factory)` with no accessors** (one to ten parts): each parameter is read by the method
  of its name, or `isName()` for a `boolean`. Needs `-parameters`, which `botmaker-plugin-parent` turns on. A
  part or a link with no reader is refused when the declaration is built — in your plugin's tests.
- An explicit `.with`/`.flag` on a marked method replaces the marked link in its place (a reader under
  another name, a `Held` part).
- **`ComponentType.rebuilds(value)` and `ComponentType.writer(declarations, value)`**: a class written by
  several factories needs no `.when` — the host writes a value with the declaration that rebuilds it equal,
  else the first that writes it. Keep `.when` for a choice equality cannot make.
- **`@Migrate.Dropped("why")`**: on an element you deprecate for removal that nothing replaces, in place of a
  `@Migrate` rule. Studio shows the reason beside each use when a bot's upgrade breaks them, and
  `botmaker plugin validate` warns (never refuses) on an element deprecated for removal with neither.

## [0.14.0] — 2026-11-01

### Changed (breaking)

- **`@Param` describes the field only** (2026-10-29): `min()`, `max()` and `options()` removed, and with them
  `slot.Bounds` and `ValueContext.bounds()`. A value that needs a range or a closed choice gets a type of its
  own (an `enum`, or a plugin type whose editor holds its limits); the contract carries no value rules. Studio's
  upgrade strips the three members from a bot's `@Param`.
- **`StudioServices.resourcesDir()` is the calling plugin's own folder** (2026-10-30, javadoc only):
  `src/main/resources/plugins/<group>/<artifact>/`, named as its holders' package, so two plugins never write the
  same file. A plugin writes a path under it into the bot (`images/ore.png`) and finds it on the bot's classpath
  as `plugins/<group>/<artifact>/images/ore.png`. No signature changed.

### Added

- **`Dialogs.saveFile(title, initialDir, fileName, extensions…)`** (2026-10-28): a chooser for a file to write,
  proposing a name. A default answering cancelled, so nothing already built breaks; Studio implements it. A
  plugin that calls it is refused at load by a Studio older than it.

## [0.13.0] — 2026-10-28

### Changed (breaking)

- **Toolbar groups are gone** (2026-10-28). `ToolbarGroup` is deleted: Studio gives each plugin a tab of its own on
  the bar, below Studio's row, so a plugin no longer picks a section. Replace `.in(group, order)` with
  `.onBar(order)`, or `.inOverlay(order)` for what was `ToolbarGroup.OVERLAY` (the overlay editor's Actions tab).
  `ToolbarItem.group()` is now `place()`, answering `ToolbarItem.Place.BAR` or `OVERLAY`.
- **A plugin is named in its pom, and its coordinate is its id** (2026-10-27). Set
  `<properties><botmaker.plugin>com.example.MyPlugin</botmaker.plugin></properties>` in the plugin's pom; the host
  reads it from the jar's `META-INF/maven/<groupId>/<artifactId>/pom.xml`, with `groupId:artifactId` as the id and
  `<name>` as what a user reads. Exactly one pom in a jar may name a class: one jar is one plugin. Delete
  `META-INF/services/com.botmaker.plugin.api.StudioPlugin`. A flattened pom must keep `properties`.
- **`StudioPlugin.id()`, `displayName()`, `StudioPlugin.id(String)` and `PluginDeclaration.Naming` are gone.** Start
  a declaration with `StudioPlugin.declare()`. `StudioPlugin` is sealed to `DeclaredPlugin`, which is
  `non-sealed`: the plugin class is a `public final` subclass of it with a public no-argument constructor.
- **Every surface is named by the class giving it** (2026-10-28). Every step but `assistantGuide`, `trial`,
  `readiness` and the lifecycle takes holder classes, and each takes only its own kind: the holder implements
  `TypeHolder` (`types()`, and `components()` when a type has parts), `ValueHolder` (`values()`), `EditorHolder`
  (`editors()`, narrowest first), `ToolbarHolder` (`toolbar()`), `RunOverlayHolder` (`runOverlay()`),
  `AssistantHolder` (`tools()`), `OverlayHolder` (`overlay()`) or `CatalogHolder` (`catalog()`). Replace
  `.toolbar(() -> MyToolbar.ALL)` with `.toolbar(MyToolbar.class)`, and make `MyToolbar` implement
  `ToolbarHolder` with `toolbar()` answering the list. A holder is a concrete class, static if nested, with a
  constructor taking no arguments; the host builds it only when it asks. Holders are no longer read field by
  field. The `Supplier` overloads and `parts(…)` are gone, and `overlay`/`catalog` refuse a second holder.
- **The lifecycle is declared** (2026-10-28): `.onProjectOpened(MySession::open)` and
  `.onProjectClosing(MySession::close)`. `DeclaredPlugin.projectOpened` and `projectClosing` are `final`.

### Added

- **`StudioServices.log()`** (2026-10-28), a `PluginLog` (`info`, `warn`, `error`) the host shows under the
  plugin's name, instead of printing to standard error.
- **A plugin may ship `@Migrate` rules** (2026-10-28, javadoc only, no member changed). To remove or reshape an
  element, mark it `@Deprecated(forRemoval = true)` and write its rule anywhere in the plugin, compiled against
  it; Studio reads the rule from the plugin's `-sources.jar` and rewrites each bot's uses. The next release
  removes the element and its rule together. A rule the bot's author writes wins over the plugin's.

## [0.12.0] — 2026-10-25

### Added

- **`StudioPlugin.readiness()` and `run.Readiness`** (2026-10-25): a plugin says whether the open project's bot
  can start now, as a level (`READY`, `WAITING`, `BLOCKED`) and a reason. Declare it with
  `PluginDeclaration.readiness(MyReadiness::now)`. The host asks every plugin off the JavaFX thread, every few
  seconds while the bot's Run window is open, and shows the least ready answer. `null` means nothing to say.
  A default method: a plugin built earlier says nothing.

- **`PluginValues.appendCall(method, call, arguments…)`** appends `Owner.call(…);` to a bot's method
  (`Tavern::body`), before its closing `return`. The call is a typed method reference to a plugin's
  `public static` method. Each `PluginValues.Argument` is a value the grammar writes (`Argument.value`), or a
  constant or field of an open set named as itself (`Argument.member`). No Java text crosses, and the write is one
  History step. It is what the SDK's screen map uses to record presses into an activity's body.

- **Types and managed values are named by the class that holds them**: `.types(MyTypes.class)`,
  `.values(MyValues.class)`. The plugin contributes every `public static final` `PluginType`, `ComponentType` or
  `ManagedValue` field there, and each element of a list field, in field order, once each. A new type is declared
  by writing its field; the hand-kept `ALL` list, which failed silently when one was left out, is no longer needed.
  `types(…)` gives the parts too, so `.parts(…)` is rarely wanted. The supplier forms stay. Additive.
- **`@Fills(label = …)`**, on a public static no-argument method a bot compiles against: the host declares the
  method's return type as a value the bot fills in, starting as a call to the method and drawn as a pill saying
  the label. Nothing about the type is declared in the plugin, and the plugin draws nothing.
- **`ValueContext.declared(Class)`**: the call declaration the host writes a class with, for an editor that takes
  a value apart by its parts. The declaration's editor is then a plain method reference
  (`.editor(() -> GeometryEditors::point)`) rather than a lambda naming the field it initialises. Additive.

### Removed

- **The macro recorder's contract** (breaking, rides `v0.11.0`): the package `…api.record` (`@Records`,
  `Gesture`, `RecordedValue`), `StudioPlugin.recordedValues()` and `PluginDeclaration.recorded(…)`. Studio's
  ⏺ Record went from the overlay editor earlier, so nothing called them. A plugin records what the author did
  through `PluginValues.appendCall`, as typed calls of its own.
- **`TypeSteps.Fresh.filledBy` and `TypeSteps.Filled`** (breaking; japicmp pinned ahead to `v0.11.0`). Mark the
  method `@Fills` instead of declaring `PluginType.value(X.class).filledBy(Owner::m).shownAs(…)`.
- **Members nothing used** (breaking, rides `v0.11.0`): `ToolParam` and `AssistantTool.params()` (read
  `schema().fields()`; the kinds are `ToolSchema.Field.Kind`), the one-argument `PaletteCatalog` constructor,
  `PaletteCatalog.facadesIn` and `categories()`, `MemberId.declaringClassName()`, the one-argument `MemberEntry`
  constructor, `ManagedParam.conditional()`, `Ref.Void0` and the `OverlayToolContext.insertVoid` overloads but the
  one-argument one (a `void` call of more arguments goes through `insertMember`). `EnumGroups.groupType()` and
  `PluginValues.Member.parse` are package-private; `Member.read` is the public reader.

### Changed

- **`ManagedValue` is split by shape** (breaking, inside the `v0.11.0` already pinned ahead). It is a sealed class
  permitting `ManagedParam`, `ManagedMethod` and `ManagedOpenSet`; an open set is one of `ManagedOpenSet.OfConstants`,
  `OneEnum`, `EnumGroups` or `ManagedClasses`. Each carries only its own parts. The entry points are the same
  (`ManagedValue.param/method/openSet`) and end in the subtype, so a field may be typed `ManagedParam<Greeting>`;
  `ManagedValue<Greeting>` still compiles. `openSet(…).ofEnumGroups(…)` names what `ofEnums(…)` did, and
  `ofEnums` is gone. Each shape's steps moved into its own class (`ManagedParam.Steps` …), so a source naming a
  step class (`ManagedValue.Reason.when`, `SetHolderStep`) breaks; a declaration written as one chain does not. A
  method value has no `when` and an enum set no `referredToAs`, refused by the compiler now rather than at load.
  `ManagedValue` keeps only what every shape has (`id`, `marker`, `holder`, `type`, `reason`, `cast`):
  `ManagedValue.Shape`, `shape()`, `isParam()`, `isOpenSet()`, `isEnum()`, `isGrouped()`, `isClasses()` and each
  shape's own accessors (`initial()`, `form()`, `byName(…)`, `setup()` …) are gone. Switch on the subtype, or type
  the field by it. `ManagedValues.claim` takes a `ManagedMethod`, so claiming an open set or a parameter no
  longer compiles.
- **Closed sets typed, one frame context** (breaking, rides `v0.11.0`): `ManagedParam.visibility()` returns
  `Param.Visibility`, not its id. `PluginValues.methods(MethodShape)` and `createMethod(MethodShape, className,
  method)` replace `voidMethods()`, `booleanMethods()`, `createVoidMethod` and `createBooleanMethod`.
  `isReferredByName()` and `byReference(…)` are on `ManagedOpenSet` (false and null for an enum set), not on
  `OfConstants` and `ManagedClasses` apiece. `frame()` and `watchedArea()` are declared once, on the new
  `overlay.FrameContext`, which `OverlayToolContext`, `ProbeContext` and `AgentContext` extend; a part's
  `watched(OverlayContext)` is still asked before any frame exists. A managed value's `in(holder)` refuses what
  is not a class's simple name (`com.bot.Sdk`, `My Sdk`) when the plugin loads, rather than the host writing a
  class javac refuses.
- **Two types moved package** (breaking, rides `v0.11.0`; change the import): `toolbar.ActionContext.Area` is
  the top-level `overlay.Area`, beside `Pixel`, since the overlay is what passes one; `value.Fills` is
  `palette.Fills`, beside the other marks the host reads off a plugin's own classes.
- **`DeclaredCallType` takes `when(…)`**, as `DeclaredCall` does: both take their steps from one shared,
  package-private base, so a type whose Java is a call can be one of several declarations of its class. Source
  stays as it was; a compiled plugin rebuilds (binary break, rides `v0.11.0`), since each step's erased return
  type is now that base. Internal splits with no change a plugin sees: `AssistantTool`'s reflection is
  `ToolSchemas` (a record read into its schema) and `ToolArguments` (what was sent built back into one),
  `PaletteCatalog.of` is `CatalogReader`, and `PluginDeclaration`'s steps share one copy.
- **A method reference compiled by ECJ is named as such.** ECJ (Eclipse, VS Code's Java) compiles a serializable
  `Owner::method` into a lambda; the refusal now says so and to build with javac.

## [0.11.0] — 2026-10-23

### Added

- **`PluginValues.appendCall(method, call, arguments…)`** appends `Owner.call(…);` to a bot's method
  (`Tavern::body`), before its closing `return`. The call is a typed method reference to a plugin's
  `public static` method. Each `PluginValues.Argument` is a value the grammar writes (`Argument.value`), or a
  constant or field of an open set named as itself (`Argument.member`). No Java text crosses, and the write is one
  History step. It is what the SDK's screen map uses to record presses into an activity's body.

- **Types and managed values are named by the class that holds them**: `.types(MyTypes.class)`,
  `.values(MyValues.class)`. The plugin contributes every `public static final` `PluginType`, `ComponentType` or
  `ManagedValue` field there, and each element of a list field, in field order, once each. A new type is declared
  by writing its field; the hand-kept `ALL` list, which failed silently when one was left out, is no longer needed.
  `types(…)` gives the parts too, so `.parts(…)` is rarely wanted. The supplier forms stay. Additive.
- **`@Fills(label = …)`**, on a public static no-argument method a bot compiles against: the host declares the
  method's return type as a value the bot fills in, starting as a call to the method and drawn as a pill saying
  the label. Nothing about the type is declared in the plugin, and the plugin draws nothing.
- **`ValueContext.declared(Class)`**: the call declaration the host writes a class with, for an editor that takes
  a value apart by its parts. The declaration's editor is then a plain method reference
  (`.editor(() -> GeometryEditors::point)`) rather than a lambda naming the field it initialises. Additive.

### Removed

- **The macro recorder's contract** (breaking, rides `v0.11.0`): the package `…api.record` (`@Records`,
  `Gesture`, `RecordedValue`), `StudioPlugin.recordedValues()` and `PluginDeclaration.recorded(…)`. Studio's
  ⏺ Record went from the overlay editor earlier, so nothing called them. A plugin records what the author did
  through `PluginValues.appendCall`, as typed calls of its own.
- **`TypeSteps.Fresh.filledBy` and `TypeSteps.Filled`** (breaking; japicmp pinned ahead to `v0.11.0`). Mark the
  method `@Fills` instead of declaring `PluginType.value(X.class).filledBy(Owner::m).shownAs(…)`.
- **Members nothing used** (breaking, rides `v0.11.0`): `ToolParam` and `AssistantTool.params()` (read
  `schema().fields()`; the kinds are `ToolSchema.Field.Kind`), the one-argument `PaletteCatalog` constructor,
  `PaletteCatalog.facadesIn` and `categories()`, `MemberId.declaringClassName()`, the one-argument `MemberEntry`
  constructor, `ManagedParam.conditional()`, `Ref.Void0` and the `OverlayToolContext.insertVoid` overloads but the
  one-argument one (a `void` call of more arguments goes through `insertMember`). `EnumGroups.groupType()` and
  `PluginValues.Member.parse` are package-private; `Member.read` is the public reader.

### Changed

- **`ManagedValue` is split by shape** (breaking, inside the `v0.11.0` already pinned ahead). It is a sealed class
  permitting `ManagedParam`, `ManagedMethod` and `ManagedOpenSet`; an open set is one of `ManagedOpenSet.OfConstants`,
  `OneEnum`, `EnumGroups` or `ManagedClasses`. Each carries only its own parts. The entry points are the same
  (`ManagedValue.param/method/openSet`) and end in the subtype, so a field may be typed `ManagedParam<Greeting>`;
  `ManagedValue<Greeting>` still compiles. `openSet(…).ofEnumGroups(…)` names what `ofEnums(…)` did, and
  `ofEnums` is gone. Each shape's steps moved into its own class (`ManagedParam.Steps` …), so a source naming a
  step class (`ManagedValue.Reason.when`, `SetHolderStep`) breaks; a declaration written as one chain does not. A
  method value has no `when` and an enum set no `referredToAs`, refused by the compiler now rather than at load.
  `ManagedValue` keeps only what every shape has (`id`, `marker`, `holder`, `type`, `reason`, `cast`):
  `ManagedValue.Shape`, `shape()`, `isParam()`, `isOpenSet()`, `isEnum()`, `isGrouped()`, `isClasses()` and each
  shape's own accessors (`initial()`, `form()`, `byName(…)`, `setup()` …) are gone. Switch on the subtype, or type
  the field by it. `ManagedValues.claim` takes a `ManagedMethod`, so claiming an open set or a parameter no
  longer compiles.
- **Closed sets typed, one frame context** (breaking, rides `v0.11.0`): `ManagedParam.visibility()` returns
  `Param.Visibility`, not its id. `PluginValues.methods(MethodShape)` and `createMethod(MethodShape, className,
  method)` replace `voidMethods()`, `booleanMethods()`, `createVoidMethod` and `createBooleanMethod`.
  `isReferredByName()` and `byReference(…)` are on `ManagedOpenSet` (false and null for an enum set), not on
  `OfConstants` and `ManagedClasses` apiece. `frame()` and `watchedArea()` are declared once, on the new
  `overlay.FrameContext`, which `OverlayToolContext`, `ProbeContext` and `AgentContext` extend; a part's
  `watched(OverlayContext)` is still asked before any frame exists. A managed value's `in(holder)` refuses what
  is not a class's simple name (`com.bot.Sdk`, `My Sdk`) when the plugin loads, rather than the host writing a
  class javac refuses.
- **Two types moved package** (breaking, rides `v0.11.0`; change the import): `toolbar.ActionContext.Area` is
  the top-level `overlay.Area`, beside `Pixel`, since the overlay is what passes one; `value.Fills` is
  `palette.Fills`, beside the other marks the host reads off a plugin's own classes.
- **`DeclaredCallType` takes `when(…)`**, as `DeclaredCall` does: both take their steps from one shared,
  package-private base, so a type whose Java is a call can be one of several declarations of its class. Source
  stays as it was; a compiled plugin rebuilds (binary break, rides `v0.11.0`), since each step's erased return
  type is now that base. Internal splits with no change a plugin sees: `AssistantTool`'s reflection is
  `ToolSchemas` (a record read into its schema) and `ToolArguments` (what was sent built back into one),
  `PaletteCatalog.of` is `CatalogReader`, and `PluginDeclaration`'s steps share one copy.
- **A method reference compiled by ECJ is named as such.** ECJ (Eclipse, VS Code's Java) compiles a serializable
  `Owner::method` into a lambda; the refusal now says so and to build with javac.

## [0.10.0] — 2026-10-18

### Changed (breaking, 0.10.0)

- **`@Migrate` is the bot author's rule for any element of an old API**, not only a type's values: a method,
  constructor, field or whole type (`Migrate.Kind`), named by the rule's own signature (its name, its parameter
  types, `@Migrate.Self` on the receiver), the owner by `value()` or, when that type is gone, by `name()`. The
  host substitutes the rule at every use in the project; managed values are still copied, `@Migrated`.
- **Removed: `@ReplacedBy`, `PluginType.replacedBy()`, `DeclaredType.replacedBy(Class)` and
  `DeclaredCallType.replacedBy(Class)`.** A plugin says nothing about its own changes and may delete an element
  outright; the bot's author writes what replaces it. A plugin built against 0.9 that calls `replacedBy` fails
  to link: drop the call.

### Build

- **JavaFX 27** (2026-10-18), from 25.0.4: `javafx-controls`, still `provided`. No contract member changed;
  JavaFX 27 needs Java 25, the level this module already compiles at.
- **JitPack builds with `.jitpack/build.sh`**, the umbrella's `tools/jitpack/build.sh`: Maven 3.9.9 and every
  dependency from Google's mirror of Maven Central first, with backoff and Maven's 429 retry, so Central's
  `429 Too Many Requests` no longer loses a tag. The statx shim comes with it.

### Added

- **An open set may be a class of nested classes** (2026-10-16): `ManagedValue.openSet(id).ofClasses(Screen.class)
  .fields(Input.class, BotConstants::input).setup(Screen::setup)`. The holder nests `public static final class
  Market extends Screen { public final Button beerBuy = …; @Override public Setup setup() { return …; } }` beside its
  constant `public static final Market MARKET = new Market();`, so a value can name one field of one member —
  `Screens.MARKET.beerBuy`, read as what `fields`' method makes of `("MARKET", "beerBuy")` and written back as that
  reference — and javac refuses a field the class has not got. `ManagedValue.isClasses()`, `fieldType()`,
  `byField(member, field)` and `setup()` read the declaration. In `PluginValues` a field is
  `Member.of("MARKET", "beerBuy")` (`members`, `open`, `add`, `uses`, `rename`, `repoint`, `remove`), the class
  itself `Member.of("MARKET")` (`open` reads and writes what its setup returns), and `groups`, `renameGroup` and
  `removeGroup` act on whole classes; the new `addClass(set, member, setup)` declares one. Additive: a plugin built
  against 0.9 is unaffected.
- **An assistant tool's parameters may nest**: a record component may be a record, a `List` of records, a `List`
  of an enum, or a `Map<String, String>`, besides the scalars, enums and `List<String>`. A batch is a list of
  records instead of text lines to parse. `AssistantTool.schema()` (`ToolSchema`) is the whole tree a host writes
  the schema from; `params()` stays the top level, with the new `ToolParam.Kind` constants.
- **One tool for a family of actions: `takesOneOf(sealedInterface)`**, handled by an `ActionHandler` that gets the
  chosen action's record. Each permitted record is an action, its id the record's name in `snake_case`, its
  `@Describe` (now allowed on a type) what it does. On the wire it is flat, `action` plus the union of the actions'
  fields, and the tool refuses a field the action does not take or one it needs, in a sentence. Additive.
- **A list of actions**: a component may be a `List` of a sealed interface of records, each element flat as an
  action tool's call is (`ToolSchema.Field.oneOf()`), so one call carries several edits of different kinds. A
  refusal names the element: `'edits[1].index' is required for insert`.
- **`@Key("class")` sends a component under another key**, for a key that cannot be a component's name: a Java
  keyword (`class`, `package`) or `wait`. A new annotation, so `@Describe` is unchanged.
- **Leniency an assistant needs**: a text component takes a bare number or `true` as its text, a map's `null`
  value is `""`, and an optional enum sent as `""` is left out.
- **`StudioServices.history()`, the host's undo** (`History`): `undo()`, `redo()`, `canUndo()`/`canRedo()`, the
  next step's label each way, `onChanged` and `batch(label, writes)`, which records several `PluginValues` writes
  as one step. A plugin window's ↶ is the editor's, in the same order as the user's edits. Additive: the default
  is `History.NONE`, whose batch just runs its writes.

- **`PluginValues.booleanMethods()` and `createBooleanMethod(className, method)`**: the bot's `public static
  boolean` methods that take nothing, as `Class::method`, and a new one written as `return false;`, so a plugin's
  window can offer "only while…" without reading Java. Both `default`: an older host answers none and refuses.
- **`TrialEntry.TARGET`**, the system property `botmaker.trial.target`: when a trial runs one of the bot's methods
  whole, Studio sets it to `com.bot.Collect#body` (binary class name) before calling the entry, and clears it for a
  single statement, so a plugin can do what its run does before that method.
- **`StudioPlugin.assistantGuide()`**, declared with `PluginDeclaration.assistantGuide(String)`: how a bot built on
  the plugin is laid out, in plain sentences, which the host gives the AI assistant beside the plugin's tools.
  Defaults to empty; a plugin built against an older contract says nothing.

- **`PluginValues.classes()`**: the simple names of the bot's own top-level classes, the plugins' holders left out
  — what a plugin offers beside `createMethod`, so the bot's author picks the class a new method goes in, or types a
  new one. Defaults to none.
- **A plugin addresses its values by declaration, never by an id's spelling.** Every `PluginValues` operation
  takes the plugin's own `ManagedValue` (`open(FLOWS)`, `groups(ACTIVITIES)`, `add(PICTURES, member, value)`),
  and a constant of an open set is a `PluginValues.Member` (`Member.of("Collect", "WON")`), which owns the
  `"Group.NAME"` spelling. `voidMethods()` and `createVoidMethod(…)` replace passing two `null`s.
  `ValueContext.member(ManagedValue)` answers a `Member`, and `writeMember(ManagedValue, Member)` writes one.
- **`Param.Visibility`**: a plugin parameter is `shown(category, description, Param.Visibility.PUBLIC)`. The
  annotation element stays a `String`.
- **`ManagedValue.byGroup(Class, group)`** answers the nested enum's value typed, in an `Optional`.
- **`RunProperty<T>`**: a run property declared once with how its text reads and writes;
  `Runs.get(property)` / `Runs.set(property, value)`.
- **`Held<T, H>`: a call's part the host holds as something the factory does not take**, declared once
  (`Held.as(Activity.class, Step::activity)`, `Held.list(…)`, `Held.map(…)`, which drops a stray entry) and
  written at its place with `held.part()` or `held.part(give)`. The host checks each part it read against its
  kind before anything is built; a part of another kind is not this call. `DeclaredCall.builtFrom(parts ->
  step(parts.get(ACTIVITY), parts.get(BODY)))` builds a value typed from its held parts,
  `with(wither, held, apply)` sets a link the same way, and `builtAs(Supplier)` builds a call with no parts as
  the plugin's own value. The host reads the same parts as before; only the plugin's declaration changes.
- **A conditional parameter**: `ManagedValue.param(…).shown(…).when(scope -> …)` declares a plugin's parameter
  only while its condition holds. The condition reads the bot's other values of the plugin through a host-built
  `ParamScope` (`scope.value(SETTINGS)`), and anything about the computer from the plugin's own code. While it
  does not hold, the host neither writes the field into a bot nor lists it in the Parameters window or the Runner;
  a field already written stays. `ManagedValue.appliesIn(scope)` answers it, a condition that throws counting as
  holding. `PluginValues.open(param)` and `create(param)` now open and write a plugin's own parameter, which is how
  a plugin window sets one.

A plugin built against this contract needs a host on it: a breaking release, **0.9.0**.

### Removed

Every untyped form the operations above replace, with no deprecation period — a plugin built against 0.8 that
calls one fails to link on a 0.9 host, and recompiling names what to change:

- The `String`-id `PluginValues` operations (`open(String)`, `members(String)`, `add(String, String, Object)`, …)
  and their two-`null` forms: pass the `ManagedValue` and a `Member`, or call `voidMethods()` /
  `createVoidMethod(…)`. A host now implements `open(ManagedValue)`; every other operation is a `default` that
  refuses as a host with no source tree does.
- `ValueContext.member(String)` / `writeMember(String, String)`, `ParamShownStep.shown(…, String visibility)`,
  and `ManagedValue.byGroup(String)` answering `Object`.
- `Runs.property` / `setProperty` and `Runs.DEBUG_PROPERTY`: a host implements `get` / `set(RunProperty)`, and the
  debug toggle is `Runs.DEBUG`, a `RunProperty<Boolean>`.
- `DeclaredCall.components` / `build`, `DeclaredCallType.build`, and `DeclaredCall.with(wither, part,
  BiFunction<T, Object, T>)`, which took a call apart into a `List<Object>` and built it back by position: declare
  the part `Held`.

## [0.9.0] — 2026-10-12

### Build

- **JitPack builds with `.jitpack/build.sh`**, the umbrella's `tools/jitpack/build.sh`: Maven 3.9.9 and every
  dependency from Google's mirror of Maven Central first, with backoff and Maven's 429 retry, so Central's
  `429 Too Many Requests` no longer loses a tag. The statx shim comes with it.

### Added

- **`PluginValues.classes()`**: the simple names of the bot's own top-level classes, the plugins' holders left out
  — what a plugin offers beside `createMethod`, so the bot's author picks the class a new method goes in, or types a
  new one. Defaults to none.
- **A plugin addresses its values by declaration, never by an id's spelling.** Every `PluginValues` operation
  takes the plugin's own `ManagedValue` (`open(FLOWS)`, `groups(ACTIVITIES)`, `add(PICTURES, member, value)`),
  and a constant of an open set is a `PluginValues.Member` (`Member.of("Collect", "WON")`), which owns the
  `"Group.NAME"` spelling. `voidMethods()` and `createVoidMethod(…)` replace passing two `null`s.
  `ValueContext.member(ManagedValue)` answers a `Member`, and `writeMember(ManagedValue, Member)` writes one.
- **`Param.Visibility`**: a plugin parameter is `shown(category, description, Param.Visibility.PUBLIC)`. The
  annotation element stays a `String`.
- **`ManagedValue.byGroup(Class, group)`** answers the nested enum's value typed, in an `Optional`.
- **`RunProperty<T>`**: a run property declared once with how its text reads and writes;
  `Runs.get(property)` / `Runs.set(property, value)`.
- **`Held<T, H>`: a call's part the host holds as something the factory does not take**, declared once
  (`Held.as(Activity.class, Step::activity)`, `Held.list(…)`, `Held.map(…)`, which drops a stray entry) and
  written at its place with `held.part()` or `held.part(give)`. The host checks each part it read against its
  kind before anything is built; a part of another kind is not this call. `DeclaredCall.builtFrom(parts ->
  step(parts.get(ACTIVITY), parts.get(BODY)))` builds a value typed from its held parts,
  `with(wither, held, apply)` sets a link the same way, and `builtAs(Supplier)` builds a call with no parts as
  the plugin's own value. The host reads the same parts as before; only the plugin's declaration changes.
- **A conditional parameter**: `ManagedValue.param(…).shown(…).when(scope -> …)` declares a plugin's parameter
  only while its condition holds. The condition reads the bot's other values of the plugin through a host-built
  `ParamScope` (`scope.value(SETTINGS)`), and anything about the computer from the plugin's own code. While it
  does not hold, the host neither writes the field into a bot nor lists it in the Parameters window or the Runner;
  a field already written stays. `ManagedValue.appliesIn(scope)` answers it, a condition that throws counting as
  holding. `PluginValues.open(param)` and `create(param)` now open and write a plugin's own parameter, which is how
  a plugin window sets one.

A plugin built against this contract needs a host on it: a breaking release, **0.9.0**.

### Removed

Every untyped form the operations above replace, with no deprecation period — a plugin built against 0.8 that
calls one fails to link on a 0.9 host, and recompiling names what to change:

- The `String`-id `PluginValues` operations (`open(String)`, `members(String)`, `add(String, String, Object)`, …)
  and their two-`null` forms: pass the `ManagedValue` and a `Member`, or call `voidMethods()` /
  `createVoidMethod(…)`. A host now implements `open(ManagedValue)`; every other operation is a `default` that
  refuses as a host with no source tree does.
- `ValueContext.member(String)` / `writeMember(String, String)`, `ParamShownStep.shown(…, String visibility)`,
  and `ManagedValue.byGroup(String)` answering `Object`.
- `Runs.property` / `setProperty` and `Runs.DEBUG_PROPERTY`: a host implements `get` / `set(RunProperty)`, and the
  debug toggle is `Runs.DEBUG`, a `RunProperty<Boolean>`.
- `DeclaredCall.components` / `build`, `DeclaredCallType.build`, and `DeclaredCall.with(wither, part,
  BiFunction<T, Object, T>)`, which took a call apart into a `List<Object>` and built it back by position: declare
  the part `Held`.

## [0.8.1] — 2026-10-12

No source changes since v0.8.0; re-released for updated upstream pins.

### Added

- **A constant of an open set can be referred to by its name.** `ManagedValue.openSet(id).of(T.class)
  .referredToAs(Owner::byName)` makes a reference to one of the set's constants inside another value
  (`Flows.DAILY` in `Flow.subflow(Flows.DAILY)`) read as what `byName` makes of the constant's name. The
  initialiser is not read, and the host writes a value equal to that back as the reference. Use it for a set
  whose constants are told apart by name, not by value: two flows that both start empty are still two flows.
  Read back as `isReferredByName()` and `byReference(name)`.

- **A class can be written by several factories.** `DeclaredCall.when(predicate)` limits a declaration to the
  values it accepts; `ComponentType.writes(value)` (a `default` answering true) is what the host asks. Declare
  the class once per factory. The host reads a call of any of them, and writes a value with the first
  declaration of its class that accepts it. A link name may also be declared twice with different part types
  (`.whenOff(Class)` and `.whenOff(Flow)`): the host reads it as the one whose part reads.

- **A plugin moves one constant of its open set above another.** `PluginValues.moveBefore(id, member, before)`
  declares `member` just above `before` when it is written below it, so `before`'s initialiser may read it:
  javac refuses a static field read above its declaration. The SDK's flow editor needs it when a flow runs
  another flow declared after it. The declaration moves whole, javadoc and annotations included, and no use
  changes. The host refuses the move when the bot would no longer compile, and always in an enum set, where it
  would change `ordinal()`. Nothing is written when the constant is already above. A `default` (a plugin that
  implements `PluginValues` still compiles), but a plugin that calls it needs a 0.8.0 host: an older one has no
  such method to link.

- **A plugin moves its values to a new type without converting them.** Keep the old class, mark it with the
  standard `@Deprecated(forRemoval = true)`, and end its declaration with `.replacedBy(New.class)`
  (`DeclaredType`/`DeclaredCallType`; read back as `PluginType.replacedBy()`, a `default` answering `null`).
  The step refuses a class without `@Deprecated`. Studio then offers the bot's author to migrate the old values;
  the plugin writes no mapping. `@Migrate(Old.class)` (the author's mapping, a bot method Studio writes and never
  runs: parameters the old type's parts, or for an enum the constant and a `switch`) and `@Migrated` (an open
  set's constant it wrote, on a field) join `com.botmaker.plugin.api.meta`, both `SOURCE`.

- **A plugin declares parameters of its own.** `ManagedValue.param(id).in(holder).startsAs(Owner::first)
  .shown(category, description, visibility).because("…")` declares a `@Param` field of the holder that carries
  the plugin's mark: `@SdkValue(SdkValue.Id.DO_SETUP) @Param(…) public static boolean doSetup = true;`. It is a
  third `ManagedValue.Shape`, `PARAM`. `startsAs` names a no-argument method: its generic return type is the
  field's type (`form()`), and what it returns is the first value. The host writes the field when the holder
  lacks it and keeps its declaration; only the value is edited, in the Parameters window and the Runner. The
  marker's `@Target` must include `ElementType.FIELD`. `ManagedValues.claim` ignores a parameter, since the bot
  reads the field itself. Additive: a plugin built against 0.7 is unaffected.

- **An editor picks a constant by its name.** `ValueContext.member(id)` says which constant of the open set `id`
  the value is written as (`"DAILY"` for `Flows.DAILY`), and `ValueContext.writeMember(id, member)` writes that
  reference. `set(value)` could only write the first constant equal to the value, so of two equal flows the
  second could never be picked. Both are `default`: an older host names no member and refuses the write with a
  sentence to show.

- **An open set of nested enums**: `ManagedValue.openSet(id).ofEnums(Outcome.class, BotConstants::outcome)
  .groupedAs(Activity.class, BotConstants::activity)` declares a holder class whose members are enums nested in
  it, one per group (`Activities { enum Collect implements Outcome { NEXT, WON } }`). `isGrouped()`,
  `byName(group, name)`, `groupType()` and `byGroup(group)` read it. A class literal of one nested enum,
  `Activities.Collect.class`, reads as the plugin's group value.
- `PluginValues.groups`, `addGroup`, `renameGroup` and `removeGroup` work on whole nested enums. A grouped set's
  member is named `"Group.NAME"` in every existing operation.
- `PluginValues.methods(id, group)` lists the bot's `public static` no-argument methods that return a nested
  enum, or `void` when both are null, as `Class::method`. `createMethod(…)` writes one, creating the class when
  it is missing, and answers a `MethodWrite`.
- `@EntryPoint` (palette): a member offered only as a statement directly inside `main`.
  `FacadeEntry.entryPoint(name)` reads it.
- `DeclaredCall.with(wither, part, apply)`: a link whose part the host holds as something its parameter is not —
  a managed enum's class literal (`.whenOff(Activities.Collect.class)`) or a method reference
  (`.home(Gamebot::goHome)`) — taken apart by `part` and set by `apply` instead of by calling the method.

No source changes since v0.7.0; re-released for updated upstream pins.

No source changes since v0.6.1; re-released for updated upstream pins.

### Fixed

- **0.6.0 republished.** The contract is 0.6.0's, unchanged. Tag `v0.6.0` was pushed while JitPack's builders
  could not start Maven (`Could not find or load main class org.codehaus.plexus.classworlds.launcher.Launcher`,
  every build from 2026-10-09 to 2026-10-10), so JitPack serves nothing for it, and a tag that built `Error`
  stays broken. Depend on 0.6.1, never 0.6.0.

## [0.8.0] — 2026-10-12

### Added

- **A constant of an open set can be referred to by its name.** `ManagedValue.openSet(id).of(T.class)
  .referredToAs(Owner::byName)` makes a reference to one of the set's constants inside another value
  (`Flows.DAILY` in `Flow.subflow(Flows.DAILY)`) read as what `byName` makes of the constant's name. The
  initialiser is not read, and the host writes a value equal to that back as the reference. Use it for a set
  whose constants are told apart by name, not by value: two flows that both start empty are still two flows.
  Read back as `isReferredByName()` and `byReference(name)`.

- **A class can be written by several factories.** `DeclaredCall.when(predicate)` limits a declaration to the
  values it accepts; `ComponentType.writes(value)` (a `default` answering true) is what the host asks. Declare
  the class once per factory. The host reads a call of any of them, and writes a value with the first
  declaration of its class that accepts it. A link name may also be declared twice with different part types
  (`.whenOff(Class)` and `.whenOff(Flow)`): the host reads it as the one whose part reads.

- **A plugin moves one constant of its open set above another.** `PluginValues.moveBefore(id, member, before)`
  declares `member` just above `before` when it is written below it, so `before`'s initialiser may read it:
  javac refuses a static field read above its declaration. The SDK's flow editor needs it when a flow runs
  another flow declared after it. The declaration moves whole, javadoc and annotations included, and no use
  changes. The host refuses the move when the bot would no longer compile, and always in an enum set, where it
  would change `ordinal()`. Nothing is written when the constant is already above. A `default` (a plugin that
  implements `PluginValues` still compiles), but a plugin that calls it needs a 0.8.0 host: an older one has no
  such method to link.

- **A plugin moves its values to a new type without converting them.** Keep the old class, mark it with the
  standard `@Deprecated(forRemoval = true)`, and end its declaration with `.replacedBy(New.class)`
  (`DeclaredType`/`DeclaredCallType`; read back as `PluginType.replacedBy()`, a `default` answering `null`).
  The step refuses a class without `@Deprecated`. Studio then offers the bot's author to migrate the old values;
  the plugin writes no mapping. `@Migrate(Old.class)` (the author's mapping, a bot method Studio writes and never
  runs: parameters the old type's parts, or for an enum the constant and a `switch`) and `@Migrated` (an open
  set's constant it wrote, on a field) join `com.botmaker.plugin.api.meta`, both `SOURCE`.

- **A plugin declares parameters of its own.** `ManagedValue.param(id).in(holder).startsAs(Owner::first)
  .shown(category, description, visibility).because("…")` declares a `@Param` field of the holder that carries
  the plugin's mark: `@SdkValue(SdkValue.Id.DO_SETUP) @Param(…) public static boolean doSetup = true;`. It is a
  third `ManagedValue.Shape`, `PARAM`. `startsAs` names a no-argument method: its generic return type is the
  field's type (`form()`), and what it returns is the first value. The host writes the field when the holder
  lacks it and keeps its declaration; only the value is edited, in the Parameters window and the Runner. The
  marker's `@Target` must include `ElementType.FIELD`. `ManagedValues.claim` ignores a parameter, since the bot
  reads the field itself. Additive: a plugin built against 0.7 is unaffected.

- **An editor picks a constant by its name.** `ValueContext.member(id)` says which constant of the open set `id`
  the value is written as (`"DAILY"` for `Flows.DAILY`), and `ValueContext.writeMember(id, member)` writes that
  reference. `set(value)` could only write the first constant equal to the value, so of two equal flows the
  second could never be picked. Both are `default`: an older host names no member and refuses the write with a
  sentence to show.

- **An open set of nested enums**: `ManagedValue.openSet(id).ofEnums(Outcome.class, BotConstants::outcome)
  .groupedAs(Activity.class, BotConstants::activity)` declares a holder class whose members are enums nested in
  it, one per group (`Activities { enum Collect implements Outcome { NEXT, WON } }`). `isGrouped()`,
  `byName(group, name)`, `groupType()` and `byGroup(group)` read it. A class literal of one nested enum,
  `Activities.Collect.class`, reads as the plugin's group value.
- `PluginValues.groups`, `addGroup`, `renameGroup` and `removeGroup` work on whole nested enums. A grouped set's
  member is named `"Group.NAME"` in every existing operation.
- `PluginValues.methods(id, group)` lists the bot's `public static` no-argument methods that return a nested
  enum, or `void` when both are null, as `Class::method`. `createMethod(…)` writes one, creating the class when
  it is missing, and answers a `MethodWrite`.
- `@EntryPoint` (palette): a member offered only as a statement directly inside `main`.
  `FacadeEntry.entryPoint(name)` reads it.
- `DeclaredCall.with(wither, part, apply)`: a link whose part the host holds as something its parameter is not —
  a managed enum's class literal (`.whenOff(Activities.Collect.class)`) or a method reference
  (`.home(Gamebot::goHome)`) — taken apart by `part` and set by `apply` instead of by calling the method.

No source changes since v0.7.0; re-released for updated upstream pins.

No source changes since v0.6.1; re-released for updated upstream pins.

### Fixed

- **0.6.0 republished.** The contract is 0.6.0's, unchanged. Tag `v0.6.0` was pushed while JitPack's builders
  could not start Maven (`Could not find or load main class org.codehaus.plexus.classworlds.launcher.Launcher`,
  every build from 2026-10-09 to 2026-10-10), so JitPack serves nothing for it, and a tag that built `Error`
  stays broken. Depend on 0.6.1, never 0.6.0.

## [0.7.1] — 2026-10-10

No source changes since v0.7.0; re-released for updated upstream pins.

No source changes since v0.6.1; re-released for updated upstream pins.

### Fixed

- **0.6.0 republished.** The contract is 0.6.0's, unchanged. Tag `v0.6.0` was pushed while JitPack's builders
  could not start Maven (`Could not find or load main class org.codehaus.plexus.classworlds.launcher.Launcher`,
  every build from 2026-10-09 to 2026-10-10), so JitPack serves nothing for it, and a tag that built `Error`
  stays broken. Depend on 0.6.1, never 0.6.0.

## [0.7.0] — 2026-10-10

No source changes since v0.6.1; re-released for updated upstream pins.

### Fixed

- **0.6.0 republished.** The contract is 0.6.0's, unchanged. Tag `v0.6.0` was pushed while JitPack's builders
  could not start Maven (`Could not find or load main class org.codehaus.plexus.classworlds.launcher.Launcher`,
  every build from 2026-10-09 to 2026-10-10), so JitPack serves nothing for it, and a tag that built `Error`
  stays broken. Depend on 0.6.1, never 0.6.0.

## [0.6.1] — 2026-10-10

### Fixed

- **0.6.0 republished.** The contract is 0.6.0's, unchanged. Tag `v0.6.0` was pushed while JitPack's builders
  could not start Maven (`Could not find or load main class org.codehaus.plexus.classworlds.launcher.Launcher`,
  every build from 2026-10-09 to 2026-10-10), so JitPack serves nothing for it, and a tag that built `Error`
  stays broken. Depend on 0.6.1, never 0.6.0.

## [0.6.0] — 2026-10-10

### Added

- **Enum open sets.** `ManagedValue.openSet(id).ofEnum(Outcome.class, BotConstants::outcome)` declares a set that
  is an enum of the bot's own implementing the interface `Outcome`, each member a bare constant name. A host adds,
  renames and removes those constants, creates the holder as an empty enum implementing the interface, and reads
  `Outcomes.WON` as what the method reference makes of `"WON"` (`ManagedValue.byName`), because it cannot load
  the bot's enum. `ManagedValue.isEnum()` says which kind a set is. `PluginValues.open(id, member)` answers
  empty for an enum's constant, and `add` only checks the value it is given.
- **Withers: a call's parts written as named links.** `DeclaredCall.with(Task::described, Task::note)` and
  `.flag(Task::goesHome, Task::home)` declare links written after the factory —
  `Task.of("Collect").described("Picks up ore").goesHome()` — each only when its part differs from what the
  factory makes, so a part left at its default is not written. A flag takes no argument and only turns a thing
  on: a setting on by default gets a negative name. Each wither's part follows the factory's in
  `components`/`componentTypes`, so `build(components(v))` still equals `v`, and `build` given the factory's
  parts alone answers what the factory makes. `ComponentType.withers()` (default empty) and `Wither` are what
  a host reads.

- **Typed managed ids.** `@ManagedMarker` makes a plugin's own annotation the marker of its managed values:
  its `value()` is an enum nested in it, one constant per value, so a bot writes
  `@SdkValue(SdkValue.Id.FLOW)` and a misspelt id no longer compiles. `ManagedValue.method(Enum)` and
  `openSet(Enum)` declare one (refused unless the enum sits in such an annotation); its `id()` is
  `ManagedValue.idOf(constant)` — the enum's binary name and the constant — and `marker()` names the
  annotation. `ManagedValues.install` hands a marked method to its claimer.

### Removed

- **`@Managed` and string managed ids** (breaking). `com.botmaker.plugin.api.managed.Managed`,
  `ManagedValue.method(String)`, `ManagedValue.openSet(String)` and the contract-0.3 untyped steps
  (`MethodSteps.notCreated()`, `SetSteps.in(String)`) are gone, and `ManagedValues.install` no longer reads
  `@Managed`. A plugin declares each value by a constant of its own `@ManagedMarker` annotation's enum, and a
  bot marks it with that annotation. `ManagedValue.type()` and `marker()` are never null now.

### Changed

- The pom carries a real version, `-SNAPSHOT` on `main` and the release version on a tag, instead of the
  cosmetic `0.0.0-SNAPSHOT` (umbrella `docs/refactor/43-real-versions.md`).

## [0.5.0] — 2026-10-06

### Changed

- The pom carries a real version, `-SNAPSHOT` on `main` and the release version on a tag, instead of the
  cosmetic `0.0.0-SNAPSHOT` (umbrella `docs/refactor/43-real-versions.md`).

## [0.4.2] — 2026-10-06

### Added

- **An overlay editor surface** (`com.botmaker.plugin.api.overlay`), declared with
  `PluginDeclaration.overlay(() -> PART)` or `StudioPlugin.overlayPart()`. One `OverlayPart.of()` per plugin
  says:
  - `targets(ActivityBody.class, "Activities")`: where blocks go. The host offers every bot method passed by
    reference where that functional interface is expected, read off the compiler's bindings, so no method
    name crosses as text;
  - `watched(…)`: which screen the bot watches, as `Watched.window/region/session`. `changeWatched(…)` opens
    the plugin's own picker for it;
  - `frames(…)`: where the bot's frames come from, an `OverlayPart.FrameSource` that grabs an `OverlayFrame`
    (the image and where it sits in the bot's pixels) off the FX thread. The host's probes, tools and
    assistant then read the bot's own frame, and grab the watched screen only when it answers nothing;
  - `tool(OverlayTool.id(…).named(…).pane(…))`: a pane in the panel's tool tabs. Its
    `OverlayToolContext` offers the frame, region and point picks, `insert(Call::ref, args…)` at the caret
    (`insertVoid` for a `void` call, through the new `Ref.Void0`–`Void4`), and `Marks`;
  - `probe(Call::ref, Param.class…, Probe)`: what a call would answer now, on the live frame, as a `ProbeResult`. Declaring
    one says the call is read-only. For a call that acts, such as a click, wrap the probe in
    `Probe.acting(…)`: the probe then shows what the call would do, and Try never computes a local from it.
  - Every position on these surfaces is in the bot's pixels, the space its clicks land in: the desktop's, or a
    private display session's own when the bot watches the session. The host maps a mark onto the desktop.
- **Tools for the AI assistant** (`com.botmaker.plugin.api.assist`), declared with
  `PluginDeclaration.assistant(() -> ALL)` or `StudioPlugin.assistantTools()`:
  `AssistantTool.named("crop_picture").describedAs(…).takes(Crop.class).handledBy(Owner::crop)`.
  - The parameter record's components are the input schema (`ToolParam`). A component may be `String`,
    `boolean`, `int`, `long`, `double`, an enum or `List<String>`, and `@Describe` says what it means. Any
    other type is refused when the tool is declared.
  - `invoke` builds the record from what the assistant sent. A bad argument comes back as a refusal and
    never throws.
  - A handler gets an `AgentContext` (the watched frame and `Marks`) and answers an `AgentReply`: text, an
    image, or a refusal.
- **A trial entry**: `PluginDeclaration.trial(Bot::trial)` or `StudioPlugin.trialEntry()`. It names the
  public static `(Runnable body, Class<?>... values)` method that Studio's ▶ Try runs one statement through.
- `RunOverlayContext.mode()` (`RUNNING`/`EDITING`): the run overlay's layer also opens while the overlay
  editor is open. The default is `RUNNING`.

### Changed

- Published as `com.github.BotMakerDev:botmaker-studio-api` (was `com.github.LiQiyeDev`). No type changes.
  Tags already built under the old groupId still resolve under it, and Maven treats the two as unrelated
  artifacts, so a plugin should name only the new one.

## [0.4.1] — 2026-10-05

### Added

- **A run overlay surface** (`com.botmaker.plugin.api.run`): `RunOverlayPart.id(…).bar(…)` and/or
  `.layer(…)`, declared with `PluginDeclaration.runOverlay(…)` or `StudioPlugin.runOverlayParts()`. The bar
  part sits in the host's run bar; the layer part is drawn over the desktop in desktop pixels and takes no
  clicks. `RunOverlayContext.onClosed` is where a part closes what it registered.
- **Pausing a run**: `Runs.canPause()`, `pause()`, `resume()`, `isPaused()` — defaults answer "cannot", so
  a plugin built before them keeps loading in a host that has them. A plugin that calls them, or declares a
  run overlay part, needs a Studio with this contract: an older one skips it as built for a newer Studio.

## [0.4.0] — 2026-10-05

**Breaking — cut as 0.4.0.** A plugin that sets `@Palette(order = …)` or puts `@Hidden` on a type no
longer compiles; one already built keeps loading (an annotation element the host never reads is harmless).

### Added

- **Text roles in `StyleClasses`**: `STRONG_TEXT`, `WARNING_TEXT`, `ERROR_TEXT`, `OK_TEXT`, `MUTED_TEXT`,
  `SMALL_TEXT`, `MONO_TEXT`, so a plugin's status and detail lines follow the user's theme instead of a
  hard-coded colour. Constants only: a plugin built with them still loads in an older Studio, unstyled.
- **`ManagedValue.Shape`** (`METHOD`, `OPEN_SET`) and `shape()`: which of the two a value is, said rather
  than inferred from a missing type.

- **`ValueContext.write(Object)`** — `set`, answering whether it happened: empty when written, else the
  sentence saying why not (a value no loaded plugin says how to write, or none). `set` stays, and a host now
  shows its refusal on the status line instead of dropping the value silently. `default`: on an older host it
  calls `set` and answers empty.

### Changed

- **The javadoc says what is true now.** Dated history (*since*, *until*, deleted members' tombstones) is cut,
  `source/package-info` no longer names the deleted `SourceSeed` nor places `@Managed` in basics, and the
  broken `{@link}`s are fixed, so `javadoc` runs clean. What was cut is indexed in
  `docs/refactor/31-umbrella-history.md`.
- **An open set names the class of its constants**: `ManagedValue.openSet(id).of(E.class).in(holder)`, typed
  `ManagedValue<E>`, with `type()` the element class. A host refuses `PluginValues.add` of a value that is
  not an `E`. A primitive element class is refused when the set is declared.
- **`ManagedValue.method(id).openedOnly().holds(T.class)`** declares a value the host opens and never
  creates. `notCreated()` built an untyped `ManagedValue<Void>` that every host took for an open set, so the
  runtime never handed it to its sink.

### Deprecated

- `ManagedValue.openSet(id).in(holder)` and `ManagedValue.method(id).notCreated()`: untyped. Both still link,
  so a plugin built against 0.3 (SDK 1.2.x builds its `Pictures` set this way) loads unchanged; a host
  checks nothing added to such a set, and never claims such a value.
- **`DeclaredCall.constants` and `DeclaredCallType.constants` take `T...`**, not `Object...`: a constant of
  another type is a compile error rather than a refusal when the declaration is built. Binary compatible.
- **`@Palette` means offered; the catalogue is derived.** `PaletteCatalog.of` offers the `@Palette` classes
  and catalogues, not offered, every public type of the same jar their offered members take or return —
  type arguments, supertypes and public fields included, followed transitively, never through a `@Hidden`
  member. A value type needs no annotation any more, and a public class no offered call reaches is not
  catalogued at all.
- **Facades and categories are alphabetical**, by label. `mergedWith` keeps the order, and never turns an
  offered class into a merely reached one.
- **`Gesture.AWAIT` carries its timeout in milliseconds**, the unit of `PAUSE`, so a `Duration` parameter
  fills it. It was whole seconds; a writer taking an `int` of seconds now receives milliseconds.

### Removed

- `@Hidden` on a type: its target is methods and constructors only. Remove `@Palette` from a class instead.
- `@Palette.order()`.

### Added

- **`@Untraced`** on a method or constructor: a host that traces a bot's calls into offered classes leaves
  calls to it out (a member polled in a loop, or an entry point that holds the whole run).
- **`SlotContext.enclosingMethodSource()`** (`default`, empty): the bot method holding a slot as
  `Owner::method`, the text a flow links an activity body by.

- **A running bot's trace, line by line**: `Runs.onTrace(Consumer<TraceLine>)`, a `default` that delivers
  nothing. `TraceLine` is a record the host builds: when, level (`DEBUG`/`INFO`/`WARN`/`ERROR`/`UNKNOWN`,
  with `id()` and a total `fromId`), source, text, a repeat count, the class and method that wrote it
  (`writerClass`, `writerMethod`), the bot's class (`className`) and optionally its source line, and a desktop
  region. An unknown string is `""`. `Runs.DEBUG_PROPERTY` (`botmaker.debug`) is the run property for the host's debug-output
  toggle. See `docs/refactor/40-run-trace.md` for why a log line is a capability and not a vocabulary.

- **Toolbar items are declared by steps**: `ToolbarItem.id(ID).label(…).tooltip(…).in(group, order)`, then
  optionally `.enabledWhen(…)` and `.icon(…)`, then `.onPress(() -> MyWindow::open)`. The tooltip is required
  and may not be blank. The press is a `Pressed` — a supplier of the handler, so building a plugin's toolbar
  list links no window class, the same rule `Drawn` keeps for editors. `DeclaredPlugin.toolbarItems()` is
  `final` now, like every other surface of it.
- **Slot editors are declared by steps too**: `SlotEditor.onParameter(Annotation.class)`,
  `SlotEditor.forType(X.class)` or `SlotEditor.when(predicate)`, then `.draw(() -> E::draw)` (optionally with a
  preview). `onParameter` claims every argument passed to a parameter carrying the annotation — the last
  parameter for a varargs tail — and refuses, when built, an annotation that is not `RUNTIME` or cannot sit on
  a parameter. `SlotContext.parameter()` (default) answers the declared `Parameter` a slot is passed to, so an
  editor reads its settings off the annotation.
- **Declaration steps for every surface a plugin fills**, each offering only the valid next move:
  `StudioPlugin.id(ID).named(NAME).types(…).parts(…).editors(…).values(…).toolbar(…).recorded(…)` handed to
  the new `DeclaredPlugin`; `PluginType.value(X.class)` → `fresh`/`firstConstant`/`filledBy` → `editor` →
  `preview` → `writtenAs`/`writtenAsEach`/`writtenAsRecord`/`writtenAsConstant`/`writtenAsLiteral`/
  `writtenAsParts` (`TypeSteps`, `CallSteps`, `DeclaredType`, `DeclaredCallType`); `ComponentType.part(X.class)`
  (`DeclaredCall`, with `constants(VALUE)`); `ManagedValue.method(id).in(holder).holds(T.class, initial)
  .because(reason)` and `ManagedValue.openSet(id).in(holder).because(reason)`;
  `RecordedValue.of(T.class).at(Finder::find)`. A plugin declares itself with no toolkit.
- **`Ref`**: factories named by method reference (`Ref.Of0`–`Of10`, serializable, read through
  `SerializedLambda`), never by name. The build is derived by invoking the factory on the parts; the accessors'
  types pick an overloaded one. `writtenAs(Ref, Function...)` takes any arity through a plugin's own interface;
  `Ref.member` names the one factory javac cannot reference. **`Drawn`** (was the toolkit's `Types.Drawn`).

- **An open set's constants, changed by binding, on `PluginValues`**: `members(id)`, `open(id, member)`,
  `add(id, member, value)`, `uses(id, member)` (host-built `PluginValues.Use` records), `rename`, `repoint`
  (marks each function it guessed in with `@Refactor(note)`) and `remove` (refused while used). Each is total,
  answers a refusal as the sentence to show, and refuses a change that would stop the bot compiling. All
  `default`, so `PluginValues.NONE` and older hosts answer "no source tree".
- **`StyleClasses`**: the style-class names the host's stylesheet defines for a plugin to wear
  (`PILL`, `CHIP`, `CAPTION`, `DIALOG_HINT`, `PRIMARY_BUTTON`, `UNTHEMED`, …), as constants. They were the
  toolkit's `Styles`, spelled again by hand in Studio, with nothing tying either copy to the stylesheet; the
  host now spells them with these constants and its tests fail when one names a class its stylesheet does not
  define. The toolkit's `Styles` implements this interface, so `Styles.PILL` keeps compiling.

- **`Runs.property(name)` / `Runs.setProperty(name, value)`.** A system property every run of the bot on this
  machine starts with (`-D<name>=<value>`), kept by the host out of the project and out of git — for a fact
  about running here, such as which game this computer launches. `default` keeps nothing.
- **`@Refactor(value, done)`** in `…api.meta`. A host writes it on a bot's function when a refactor guessed
  there (a default value standing in for a removed call, a new parameter filled at a call site); `done = true`
  once reviewed. Replaces the `NeedsReview` annotation Studio used to generate into the bot's own package.
- **`ComponentType.constants()`.** The `public static final` fields a value equal to one is written as,
  before the factory: `ZoneOffset.UTC` rather than `ZoneOffset.ofHoursMinutes(0, 0)`. `default` answers none.
- **`ValueContext.bounds()` and `Bounds`.** A field's `@Param(min, max)` reaches its editor, which stops a
  stepper at the ends and clamps what is typed. `default` answers `Bounds.NONE`; either end may be open.
- **`managed.ManagedValues`**, the bot-side runtime of `@Managed`, moved here from `botmaker-plugin-basics`:
  `claim(ManagedValue<T>, Consumer<? super T>)` hands a plugin's sink a typed value, `install(Class<?>...)`
  runs a bot's values classes. A plugin no longer depends on basics to receive its values.
- **`SlotRun.Element.of(value, source)`**, the way a plugin builds an element. The record's constructor stays
  (a record's must be public), but a plugin that calls it breaks the day the record grows; the factory does not.

### Changed

- **`ToolbarItem` and `ManagedValue` are final classes, not records.** Same accessors; the constructor is
  reachable only through their steps, so a component added later is a new step and never a
  `NoSuchMethodError` in a compiled plugin. A plugin that called either constructor directly no longer
  compiles: declare the value with `ToolbarItem.id(…)` or `ManagedValue.method(…)`/`openSet(…)`.

- **`ManagedValue` is typed: `ManagedValue<T>(id, reason, holder, Class<T> type, T initial)`**, with
  `of(id, holder, type, initial, reason)`, `openSet(id, holder, reason)`, `openOnly(id, reason)`,
  `isOpenSet()` and `cast(Object)`. `valueType()` is `type()`, a `Class` rather than a `Type`, and
  `StudioPlugin.managedValues()` answers `List<ManagedValue<?>>`. Declare each value once as a constant and use
  it everywhere. Breaking: the two old constructors are gone.

- **An instance-method `factory()` may now be written, not only read.** Documentation only: the host writes
  such a chain for a value the owning declaration's own parts do not build back equal (`Combo.of(keys)` has no
  hold, so `Combo.of(…).held(…)`). No signature changes.
- **`editor` moved to `EditableType<T>`.** A type its owner draws implements `EditableType` (`editor`
  abstract, never `null`); a plain `PluginType` says its owner does not draw it — another plugin does, or the
  host's fallback. Breaking: every plugin recompiles. `botmaker plugin validate` fails a type nobody draws.

### Removed

- **`ToolbarItem.of` and `ToolbarItem.whenStopped`**, the positional factories taking three strings in a row.
  Use `ToolbarItem.id(…)`; the record's constructor stays.
- **`SlotEditor.of`, `forType(type, create[, preview])`, `forCall`, `onCall`, `calls` and `declaredOn`.**
  `calls(Owner.class, "method", …)` named methods by string and `forCall` arguments by position; the parameter
  says what it takes now. Use `onParameter`/`forType`/`when` above.
- **`ManagedValue.of(id, holder, type, initial, reason)`, `openSet(id, holder, reason)` and
  `openOnly(id, reason)`**: five and three positional arguments, two strings side by side. Use the steps above
  (`notCreated()` is what `openOnly` was).
- **`Sources` and `StudioServices.sources()`.** A find-and-replace over token needles a plugin built from how
  it guessed its names were spelled: it renamed a picture's uses and left its declaration, so the bot stopped
  compiling, and missed a static import or a renamed class. Its one user, the SDK's picture library, uses the
  open-set operations on `PluginValues` below. Breaking: a plugin calling `sources()` recompiles onto them.
- **`…api.parameters` (`ParameterRow`) and `value.Visibility`.** No plugin built or read either once the
  parameter-data surface went (2026-09-22); both are Studio's now.
- **`ActionContext.openProjectName()` and `pinnedVersion()`.** No plugin read them, and the host always
  answered `""` for the pin. The open project is `services().projectDir()`.
- **`Runs.withPid(LongConsumer)`**, a convenience over `pid()` nothing called.

## [0.3.1] — 2026-10-01

**Breaking — cut as 0.4.0.** A plugin that sets `@Palette(order = …)` or puts `@Hidden` on a type no
longer compiles; one already built keeps loading (an annotation element the host never reads is harmless).

### Changed

- **`@Palette` means offered; the catalogue is derived.** `PaletteCatalog.of` offers the `@Palette` classes
  and catalogues, not offered, every public type of the same jar their offered members take or return —
  type arguments, supertypes and public fields included, followed transitively, never through a `@Hidden`
  member. A value type needs no annotation any more, and a public class no offered call reaches is not
  catalogued at all.
- **Facades and categories are alphabetical**, by label. `mergedWith` keeps the order, and never turns an
  offered class into a merely reached one.
- **`Gesture.AWAIT` carries its timeout in milliseconds**, the unit of `PAUSE`, so a `Duration` parameter
  fills it. It was whole seconds; a writer taking an `int` of seconds now receives milliseconds.

### Removed

- `@Hidden` on a type: its target is methods and constructors only. Remove `@Palette` from a class instead.
- `@Palette.order()`.

### Added

- **`@Untraced`** on a method or constructor: a host that traces a bot's calls into offered classes leaves
  calls to it out (a member polled in a loop, or an entry point that holds the whole run).
- **`SlotContext.enclosingMethodSource()`** (`default`, empty): the bot method holding a slot as
  `Owner::method`, the text a flow links an activity body by.

- **A running bot's trace, line by line**: `Runs.onTrace(Consumer<TraceLine>)`, a `default` that delivers
  nothing. `TraceLine` is a record the host builds: when, level (`DEBUG`/`INFO`/`WARN`/`ERROR`/`UNKNOWN`,
  with `id()` and a total `fromId`), source, text, a repeat count, the class and method that wrote it
  (`writerClass`, `writerMethod`), the bot's class (`className`) and optionally its source line, and a desktop
  region. An unknown string is `""`. `Runs.DEBUG_PROPERTY` (`botmaker.debug`) is the run property for the host's debug-output
  toggle. See `docs/refactor/40-run-trace.md` for why a log line is a capability and not a vocabulary.

- **Toolbar items are declared by steps**: `ToolbarItem.id(ID).label(…).tooltip(…).in(group, order)`, then
  optionally `.enabledWhen(…)` and `.icon(…)`, then `.onPress(() -> MyWindow::open)`. The tooltip is required
  and may not be blank. The press is a `Pressed` — a supplier of the handler, so building a plugin's toolbar
  list links no window class, the same rule `Drawn` keeps for editors. `DeclaredPlugin.toolbarItems()` is
  `final` now, like every other surface of it.
- **Slot editors are declared by steps too**: `SlotEditor.onParameter(Annotation.class)`,
  `SlotEditor.forType(X.class)` or `SlotEditor.when(predicate)`, then `.draw(() -> E::draw)` (optionally with a
  preview). `onParameter` claims every argument passed to a parameter carrying the annotation — the last
  parameter for a varargs tail — and refuses, when built, an annotation that is not `RUNTIME` or cannot sit on
  a parameter. `SlotContext.parameter()` (default) answers the declared `Parameter` a slot is passed to, so an
  editor reads its settings off the annotation.
- **Declaration steps for every surface a plugin fills**, each offering only the valid next move:
  `StudioPlugin.id(ID).named(NAME).types(…).parts(…).editors(…).values(…).toolbar(…).recorded(…)` handed to
  the new `DeclaredPlugin`; `PluginType.value(X.class)` → `fresh`/`firstConstant`/`filledBy` → `editor` →
  `preview` → `writtenAs`/`writtenAsEach`/`writtenAsRecord`/`writtenAsConstant`/`writtenAsLiteral`/
  `writtenAsParts` (`TypeSteps`, `CallSteps`, `DeclaredType`, `DeclaredCallType`); `ComponentType.part(X.class)`
  (`DeclaredCall`, with `constants(VALUE)`); `ManagedValue.method(id).in(holder).holds(T.class, initial)
  .because(reason)` and `ManagedValue.openSet(id).in(holder).because(reason)`;
  `RecordedValue.of(T.class).at(Finder::find)`. A plugin declares itself with no toolkit.
- **`Ref`**: factories named by method reference (`Ref.Of0`–`Of10`, serializable, read through
  `SerializedLambda`), never by name. The build is derived by invoking the factory on the parts; the accessors'
  types pick an overloaded one. `writtenAs(Ref, Function...)` takes any arity through a plugin's own interface;
  `Ref.member` names the one factory javac cannot reference. **`Drawn`** (was the toolkit's `Types.Drawn`).

- **An open set's constants, changed by binding, on `PluginValues`**: `members(id)`, `open(id, member)`,
  `add(id, member, value)`, `uses(id, member)` (host-built `PluginValues.Use` records), `rename`, `repoint`
  (marks each function it guessed in with `@Refactor(note)`) and `remove` (refused while used). Each is total,
  answers a refusal as the sentence to show, and refuses a change that would stop the bot compiling. All
  `default`, so `PluginValues.NONE` and older hosts answer "no source tree".
- **`StyleClasses`**: the style-class names the host's stylesheet defines for a plugin to wear
  (`PILL`, `CHIP`, `CAPTION`, `DIALOG_HINT`, `PRIMARY_BUTTON`, `UNTHEMED`, …), as constants. They were the
  toolkit's `Styles`, spelled again by hand in Studio, with nothing tying either copy to the stylesheet; the
  host now spells them with these constants and its tests fail when one names a class its stylesheet does not
  define. The toolkit's `Styles` implements this interface, so `Styles.PILL` keeps compiling.

- **`Runs.property(name)` / `Runs.setProperty(name, value)`.** A system property every run of the bot on this
  machine starts with (`-D<name>=<value>`), kept by the host out of the project and out of git — for a fact
  about running here, such as which game this computer launches. `default` keeps nothing.
- **`@Refactor(value, done)`** in `…api.meta`. A host writes it on a bot's function when a refactor guessed
  there (a default value standing in for a removed call, a new parameter filled at a call site); `done = true`
  once reviewed. Replaces the `NeedsReview` annotation Studio used to generate into the bot's own package.
- **`ComponentType.constants()`.** The `public static final` fields a value equal to one is written as,
  before the factory: `ZoneOffset.UTC` rather than `ZoneOffset.ofHoursMinutes(0, 0)`. `default` answers none.
- **`ValueContext.bounds()` and `Bounds`.** A field's `@Param(min, max)` reaches its editor, which stops a
  stepper at the ends and clamps what is typed. `default` answers `Bounds.NONE`; either end may be open.
- **`managed.ManagedValues`**, the bot-side runtime of `@Managed`, moved here from `botmaker-plugin-basics`:
  `claim(ManagedValue<T>, Consumer<? super T>)` hands a plugin's sink a typed value, `install(Class<?>...)`
  runs a bot's values classes. A plugin no longer depends on basics to receive its values.
- **`SlotRun.Element.of(value, source)`**, the way a plugin builds an element. The record's constructor stays
  (a record's must be public), but a plugin that calls it breaks the day the record grows; the factory does not.

### Changed

- **`ToolbarItem` and `ManagedValue` are final classes, not records.** Same accessors; the constructor is
  reachable only through their steps, so a component added later is a new step and never a
  `NoSuchMethodError` in a compiled plugin. A plugin that called either constructor directly no longer
  compiles: declare the value with `ToolbarItem.id(…)` or `ManagedValue.method(…)`/`openSet(…)`.

- **`ManagedValue` is typed: `ManagedValue<T>(id, reason, holder, Class<T> type, T initial)`**, with
  `of(id, holder, type, initial, reason)`, `openSet(id, holder, reason)`, `openOnly(id, reason)`,
  `isOpenSet()` and `cast(Object)`. `valueType()` is `type()`, a `Class` rather than a `Type`, and
  `StudioPlugin.managedValues()` answers `List<ManagedValue<?>>`. Declare each value once as a constant and use
  it everywhere. Breaking: the two old constructors are gone.

- **An instance-method `factory()` may now be written, not only read.** Documentation only: the host writes
  such a chain for a value the owning declaration's own parts do not build back equal (`Combo.of(keys)` has no
  hold, so `Combo.of(…).held(…)`). No signature changes.
- **`editor` moved to `EditableType<T>`.** A type its owner draws implements `EditableType` (`editor`
  abstract, never `null`); a plain `PluginType` says its owner does not draw it — another plugin does, or the
  host's fallback. Breaking: every plugin recompiles. `botmaker plugin validate` fails a type nobody draws.

### Removed

- **`ToolbarItem.of` and `ToolbarItem.whenStopped`**, the positional factories taking three strings in a row.
  Use `ToolbarItem.id(…)`; the record's constructor stays.
- **`SlotEditor.of`, `forType(type, create[, preview])`, `forCall`, `onCall`, `calls` and `declaredOn`.**
  `calls(Owner.class, "method", …)` named methods by string and `forCall` arguments by position; the parameter
  says what it takes now. Use `onParameter`/`forType`/`when` above.
- **`ManagedValue.of(id, holder, type, initial, reason)`, `openSet(id, holder, reason)` and
  `openOnly(id, reason)`**: five and three positional arguments, two strings side by side. Use the steps above
  (`notCreated()` is what `openOnly` was).
- **`Sources` and `StudioServices.sources()`.** A find-and-replace over token needles a plugin built from how
  it guessed its names were spelled: it renamed a picture's uses and left its declaration, so the bot stopped
  compiling, and missed a static import or a renamed class. Its one user, the SDK's picture library, uses the
  open-set operations on `PluginValues` below. Breaking: a plugin calling `sources()` recompiles onto them.
- **`…api.parameters` (`ParameterRow`) and `value.Visibility`.** No plugin built or read either once the
  parameter-data surface went (2026-09-22); both are Studio's now.
- **`ActionContext.openProjectName()` and `pinnedVersion()`.** No plugin read them, and the host always
  answered `""` for the pin. The open project is `services().projectDir()`.
- **`Runs.withPid(LongConsumer)`**, a convenience over `pid()` nothing called.

## [0.3.0] — 2026-09-29

### Added

- **A running bot's trace, line by line**: `Runs.onTrace(Consumer<TraceLine>)`, a `default` that delivers
  nothing. `TraceLine` is a record the host builds: when, level (`DEBUG`/`INFO`/`WARN`/`ERROR`/`UNKNOWN`,
  with `id()` and a total `fromId`), source, text, a repeat count, the class and method that wrote it
  (`writerClass`, `writerMethod`), the bot's class (`className`) and optionally its source line, and a desktop
  region. An unknown string is `""`. `Runs.DEBUG_PROPERTY` (`botmaker.debug`) is the run property for the host's debug-output
  toggle. See `docs/refactor/40-run-trace.md` for why a log line is a capability and not a vocabulary.

- **Toolbar items are declared by steps**: `ToolbarItem.id(ID).label(…).tooltip(…).in(group, order)`, then
  optionally `.enabledWhen(…)` and `.icon(…)`, then `.onPress(() -> MyWindow::open)`. The tooltip is required
  and may not be blank. The press is a `Pressed` — a supplier of the handler, so building a plugin's toolbar
  list links no window class, the same rule `Drawn` keeps for editors. `DeclaredPlugin.toolbarItems()` is
  `final` now, like every other surface of it.
- **Slot editors are declared by steps too**: `SlotEditor.onParameter(Annotation.class)`,
  `SlotEditor.forType(X.class)` or `SlotEditor.when(predicate)`, then `.draw(() -> E::draw)` (optionally with a
  preview). `onParameter` claims every argument passed to a parameter carrying the annotation — the last
  parameter for a varargs tail — and refuses, when built, an annotation that is not `RUNTIME` or cannot sit on
  a parameter. `SlotContext.parameter()` (default) answers the declared `Parameter` a slot is passed to, so an
  editor reads its settings off the annotation.
- **Declaration steps for every surface a plugin fills**, each offering only the valid next move:
  `StudioPlugin.id(ID).named(NAME).types(…).parts(…).editors(…).values(…).toolbar(…).recorded(…)` handed to
  the new `DeclaredPlugin`; `PluginType.value(X.class)` → `fresh`/`firstConstant`/`filledBy` → `editor` →
  `preview` → `writtenAs`/`writtenAsEach`/`writtenAsRecord`/`writtenAsConstant`/`writtenAsLiteral`/
  `writtenAsParts` (`TypeSteps`, `CallSteps`, `DeclaredType`, `DeclaredCallType`); `ComponentType.part(X.class)`
  (`DeclaredCall`, with `constants(VALUE)`); `ManagedValue.method(id).in(holder).holds(T.class, initial)
  .because(reason)` and `ManagedValue.openSet(id).in(holder).because(reason)`;
  `RecordedValue.of(T.class).at(Finder::find)`. A plugin declares itself with no toolkit.
- **`Ref`**: factories named by method reference (`Ref.Of0`–`Of10`, serializable, read through
  `SerializedLambda`), never by name. The build is derived by invoking the factory on the parts; the accessors'
  types pick an overloaded one. `writtenAs(Ref, Function...)` takes any arity through a plugin's own interface;
  `Ref.member` names the one factory javac cannot reference. **`Drawn`** (was the toolkit's `Types.Drawn`).

- **An open set's constants, changed by binding, on `PluginValues`**: `members(id)`, `open(id, member)`,
  `add(id, member, value)`, `uses(id, member)` (host-built `PluginValues.Use` records), `rename`, `repoint`
  (marks each function it guessed in with `@Refactor(note)`) and `remove` (refused while used). Each is total,
  answers a refusal as the sentence to show, and refuses a change that would stop the bot compiling. All
  `default`, so `PluginValues.NONE` and older hosts answer "no source tree".
- **`StyleClasses`**: the style-class names the host's stylesheet defines for a plugin to wear
  (`PILL`, `CHIP`, `CAPTION`, `DIALOG_HINT`, `PRIMARY_BUTTON`, `UNTHEMED`, …), as constants. They were the
  toolkit's `Styles`, spelled again by hand in Studio, with nothing tying either copy to the stylesheet; the
  host now spells them with these constants and its tests fail when one names a class its stylesheet does not
  define. The toolkit's `Styles` implements this interface, so `Styles.PILL` keeps compiling.

- **`Runs.property(name)` / `Runs.setProperty(name, value)`.** A system property every run of the bot on this
  machine starts with (`-D<name>=<value>`), kept by the host out of the project and out of git — for a fact
  about running here, such as which game this computer launches. `default` keeps nothing.
- **`@Refactor(value, done)`** in `…api.meta`. A host writes it on a bot's function when a refactor guessed
  there (a default value standing in for a removed call, a new parameter filled at a call site); `done = true`
  once reviewed. Replaces the `NeedsReview` annotation Studio used to generate into the bot's own package.
- **`ComponentType.constants()`.** The `public static final` fields a value equal to one is written as,
  before the factory: `ZoneOffset.UTC` rather than `ZoneOffset.ofHoursMinutes(0, 0)`. `default` answers none.
- **`ValueContext.bounds()` and `Bounds`.** A field's `@Param(min, max)` reaches its editor, which stops a
  stepper at the ends and clamps what is typed. `default` answers `Bounds.NONE`; either end may be open.
- **`managed.ManagedValues`**, the bot-side runtime of `@Managed`, moved here from `botmaker-plugin-basics`:
  `claim(ManagedValue<T>, Consumer<? super T>)` hands a plugin's sink a typed value, `install(Class<?>...)`
  runs a bot's values classes. A plugin no longer depends on basics to receive its values.
- **`SlotRun.Element.of(value, source)`**, the way a plugin builds an element. The record's constructor stays
  (a record's must be public), but a plugin that calls it breaks the day the record grows; the factory does not.

### Changed

- **`ToolbarItem` and `ManagedValue` are final classes, not records.** Same accessors; the constructor is
  reachable only through their steps, so a component added later is a new step and never a
  `NoSuchMethodError` in a compiled plugin. A plugin that called either constructor directly no longer
  compiles: declare the value with `ToolbarItem.id(…)` or `ManagedValue.method(…)`/`openSet(…)`.

- **`ManagedValue` is typed: `ManagedValue<T>(id, reason, holder, Class<T> type, T initial)`**, with
  `of(id, holder, type, initial, reason)`, `openSet(id, holder, reason)`, `openOnly(id, reason)`,
  `isOpenSet()` and `cast(Object)`. `valueType()` is `type()`, a `Class` rather than a `Type`, and
  `StudioPlugin.managedValues()` answers `List<ManagedValue<?>>`. Declare each value once as a constant and use
  it everywhere. Breaking: the two old constructors are gone.

- **An instance-method `factory()` may now be written, not only read.** Documentation only: the host writes
  such a chain for a value the owning declaration's own parts do not build back equal (`Combo.of(keys)` has no
  hold, so `Combo.of(…).held(…)`). No signature changes.
- **`editor` moved to `EditableType<T>`.** A type its owner draws implements `EditableType` (`editor`
  abstract, never `null`); a plain `PluginType` says its owner does not draw it — another plugin does, or the
  host's fallback. Breaking: every plugin recompiles. `botmaker plugin validate` fails a type nobody draws.

### Removed

- **`ToolbarItem.of` and `ToolbarItem.whenStopped`**, the positional factories taking three strings in a row.
  Use `ToolbarItem.id(…)`; the record's constructor stays.
- **`SlotEditor.of`, `forType(type, create[, preview])`, `forCall`, `onCall`, `calls` and `declaredOn`.**
  `calls(Owner.class, "method", …)` named methods by string and `forCall` arguments by position; the parameter
  says what it takes now. Use `onParameter`/`forType`/`when` above.
- **`ManagedValue.of(id, holder, type, initial, reason)`, `openSet(id, holder, reason)` and
  `openOnly(id, reason)`**: five and three positional arguments, two strings side by side. Use the steps above
  (`notCreated()` is what `openOnly` was).
- **`Sources` and `StudioServices.sources()`.** A find-and-replace over token needles a plugin built from how
  it guessed its names were spelled: it renamed a picture's uses and left its declaration, so the bot stopped
  compiling, and missed a static import or a renamed class. Its one user, the SDK's picture library, uses the
  open-set operations on `PluginValues` below. Breaking: a plugin calling `sources()` recompiles onto them.
- **`…api.parameters` (`ParameterRow`) and `value.Visibility`.** No plugin built or read either once the
  parameter-data surface went (2026-09-22); both are Studio's now.
- **`ActionContext.openProjectName()` and `pinnedVersion()`.** No plugin read them, and the host always
  answered `""` for the pin. The open project is `services().projectDir()`.
- **`Runs.withPid(LongConsumer)`**, a convenience over `pid()` nothing called.

## [0.2.2] — 2026-09-27

### Added

- **`SlotContext.argumentValue(index, type)`**: another argument of the slot's call, read as a value, empty when
  the host cannot read it. Read-only, and a `default`, so a plugin built against `0.2.1` is unaffected. For an
  editor that depends on its neighbour (a `Precision` beside its `Color`).

## [0.2.1] — 2026-09-26

**Release this as `0.3.0`.** Everything below breaks a plugin compiled against `0.2.0`, which in `0.x` is
the minor digit. `botmaker.japicmp.baseline` is pinned to `v0.3.0` already, so the gate reports the
missing tag and passes until it exists — the move `v0.1.6` and `v0.2.0` used. It forces toolkit, host, cli,
basics and the SDK (and so Studio and the dashboard).

### Changed

- **`TypeRef` answers questions about a class; it hands over no name.** `is(Class)` and the new
  `isSubtypeOf(Class)` compare binary names, `isResolved()` stays, and `displayName()` is for a label only.
  `simpleName()`, `qualifiedName()` and `isNamed(String)` are deleted: every editor that used them accepted
  `"Duration"` or `"java.time.Duration"`, so a bot's own class called `Duration` was claimed by the SDK's
  wait editor. An unresolved type answers `false` to both questions rather than being guessed from its
  spelling. `TypeRef.of(Class)` and `TypeRef.unresolved(String)` build one — for a host that holds the
  class, and for a test.
- **`SlotContext.enclosingExecutable()` replaces `enclosingClassName()` and `enclosingMethodName()`.** The
  host resolves the call's binding and loads the declaration on the plugin's classloader, so an editor sees
  the exact overload — declaring class, parameters, varargs — instead of the name the source wrote before
  the dot. Empty for a call that did not resolve, or one on a class the plugin cannot load (the bot's own).
- **`SlotEditor.forCall(Predicate<Executable>, index, create)` and `onCall(ctx, Predicate<Executable>,
  index)`** replace the forms that took an owner class and method names as strings and matched the class by
  simple name. `SlotEditor.calls(Class, String...)` builds the predicate and **throws when the class
  declares no public method of a given name**, so a rename fails the plugin's tests instead of hiding an
  editor; `SlotEditor.declaredOn(Class)` is every method a class declares, for a predicate that filters
  names itself.

### Added

- **A host creates a plugin's missing `@Managed` holder, once.** `PluginValues.create(id)` writes
  `plugins/<last id segment>/<holder>.java` when the project has no value called `id`, and never overwrites
  a file. It answers empty on success, or the sentence to show. `ManagedValue` grows `holder` (the class's
  simple name), `valueType` (what the method returns; null for a type-level open set, created as an empty
  annotated class) and `initial` (what the method first returns; null for the type's fresh value). The two-
  and four-argument constructors keep a plugin that declares none of it compiling; the default `create`
  refuses.

## [0.2.0] — 2026-09-23

No source changes since v0.1.7; re-released for updated upstream pins.

**Release this as `0.2.0`.** Everything under *Removed* below came after `v0.1.6`, which was cut and
pushed on 2026-09-21 and still holds `ValueCodec`, `ValueType`, `ValueCatalog`, `SourceSeed`,
`PluginSource` and `ParameterGroup`. By this module's own rule above that is a breaking release, and in
`0.x` the minor digit is the breaking one. `botmaker.japicmp.baseline` is pinned to `v0.2.0` already, so
the gate reports the missing tag and passes until it exists — the same move `v0.1.6` used.

### Added

- **Recording is the host's, and a plugin annotates** (`com.botmaker.plugin.api.record`). `Gesture` is what
  the host recognises — clicks, a drag, the wheel, typing, a key, a combo, a pause, and a pause that ends on
  something nameable. `@Records(Gesture, rank)` on a public static method says that method writes the gesture
  down; the host finds it on the plugin's `@Palette` classes and fills its parameters by type.
  `RecordedValue<T>` answers a parameter type only the plugin understands (a picture under the pointer), and
  `StudioPlugin.recordedValues()` lists them.
- **`PluginType<T>` and `ComponentType<T>`** (`com.botmaker.plugin.api.value`), replacing four declarations
  per type with one class whose every method is abstract. `PluginType` is the class a plugin owns, a
  `fresh()` that returns a real `T` rather than a Java expression as text, and the editor for it;
  `ComponentType` sits beside it for a type whose Java is a call, and says what goes in the brackets as
  *values*. `build(components(v))` equals `v` is the law, and `botmaker plugin validate` checks it.
- **`StudioPlugin.types()`**, the one surface that replaces `valueTypes()` and `sourceSeeds()`.
- **`StudioPlugin.componentTypes()`**, for a `ComponentType` that is not also a `PluginType` — the parts of
  a value, never picked on their own. The SDK's `Flow` is written as calls to `Flow.activity`, `Flow.edge`,
  `Flow.preset` and `Flow.limits` inside `Flow.of`, and those four declarations had no way to reach the
  host, so a flow could not be decoded at all.
- **`ValueContext.value(Class<T>)` and `set(Object)`** — a value crosses as a value. Every plugin used to
  parse the Java source itself, which produced three numeric-literal strippers, two argument splitters and
  one string unescaper across two modules, none of them agreeing.
- **`PluginType.freshCall()`**, `default null`, for a type whose fresh form is a *call the bot
  re-evaluates* rather than a constant. The SDK's `MatchResult` starts as `Vision.lastMatch()` — the last
  match the bot actually found. Freezing it into a value changes what the declaration means, and calling
  `Vision.lastMatch()` to obtain one would run the vision stack inside a headless validator. It answers a
  `java.lang.reflect.Method` — public, static, no parameters, returning `type()` — and the host writes the
  call and its import, so no Java text crosses; `botmaker plugin validate` checks the shape.
  It is the one thing the deleted `SourceSeed` said that `fresh()` cannot, and answering it is what makes a
  type declarable without making it editable — `editor(ctx)` may answer `null`, and the host then shows the
  expression read-only exactly as it does for a type no plugin declares.

### Changed

- **An empty `StudioPlugin.catalog()` means "the host discovers the palette"**: the host catalogues every
  `@Palette` class in the plugin's own jar. A plugin no longer lists its palette classes; overriding
  `catalog()` remains the way to build one by hand.
- **`SlotRun` crosses values.** `elements()` answers `SlotRun.Element(value, source)` — the value the host
  read, `null` when it could not, and the source for display — `allowed()` answers values, and
  `replace(List<?>)` takes values, or an `Element` to keep as written. Every element was Java text the plugin
  split and wrote itself.
- **`SlotEditor.forType(Class, …)` and `SlotEditor.forCall(Class, int, …, String…)`**, which is the
  toolkit's `CallSites` moved onto the contract: *which slot an editor claims* is contract vocabulary, and
  the helper was predicate construction with no UI in it.
- **`@Param` (`…api.params`) and `@Managed` (`…api.managed`)**, moved from `botmaker-plugin-basics`. They
  sit on a **bot's** own declarations and were kept out only because this module was `provided` on the SDK
  and so absent from a bot's classpath; that scope is `compile` now. `PluginLoader` stays parent-first for
  `com.botmaker.plugin.api.**`, so a plugin still links against the host's copy.

### Changed

- **`ComponentType.factory()` is an `Executable`**: a constructor (the default, found from
  `componentTypes()`), a public static method, or an instance method on part 0 — a chain such as
  `Precision.TIGHT.minArea(400)`, which the host reads and never writes. `factoryOwner()` is removed; it is
  the executable's declaring class. The last string naming Java in the value vocabulary is gone, so a
  renamed factory fails where the plugin builds its declaration rather than in a bot's file.
- **`@Param`'s `min` and `max` are `double`**, defaulting to negative and positive infinity. They were
  strings so a duration bound could be written `"30s"` and a codec would parse it — and no plugin parses
  anything now. `ParameterRow.bounds()` becomes `min()`/`max()`/`isBounded()` for the same reason.
- **`ParameterRow` carries the type as written** (`typeName()`), not a `ValueForm`. A form is how the host
  walks `Map<String, List<Point>>`; nothing outside the host ever walked one. A row's consumers use the
  spelling.
- **`StudioPlugin.catalog(String pinnedVersion)` → `catalog()`.** No implementation ever read the argument:
  the toolkit's base class memoised the answer ignoring it, and the one plugin in existence recorded its
  per-version curation ending on 2026-08-26.

### Removed

- **`ValueContext.setSource(String, Class<?>...)`, `SlotContext.enclosingCall()` and
  `SlotContext.replaceEnclosingCall(String, String...)`** — a plugin writing Java text, and reading the call
  around a slot as text to split. A value is written with `set(Object)`. The one user of the pair was the
  SDK's duration picker turning `Wait.time(x)` into `Wait.between(a, b)`, and that toggle went with them.
  What still crosses as text is `ValueContext.source()`, for showing what the host could not read, and
  nothing else: a fresh call is a `Method` (`PluginType.freshCall()`).
- **`ActionContext.insertAtCursor(String...)`** — Java as text from a plugin's recorder. Its one caller was
  the SDK's recorder, and recording is the host's now: the host writes the call from a `@Records` method.
- **`ValueCodec`, `ValueType`, `ValueCatalog`, `ValueForm`, `ValueContainer`, `HostContainers`, `Range`,
  `SourceSeed`, `StudioPlugin.valueTypes()`, `StudioPlugin.sourceSeeds()` and `ValueContext.form()`** — the
  whole codec and grammar layer. The codec half was dead: storage stopped being text when a parameter
  became a `@Param` field and a plugin's values became `@Managed` methods, so `parse`, `store` and
  `defaultWire` had no caller outside their own plumbing. What was still wired was wrong — a leaf
  round-tripped Java through wire text through `literal(parse(java))`, and a `java.awt.Color` parameter
  opened and closed with no edit came back rewritten. The grammar was never a plugin's to read and is
  `botmaker-studio`'s `com.botmaker.studio.plugin.grammar` now.

- **`StudioPlugin.pluginSources()` and `PluginSource`**, one day after they landed. A plugin handed the host
  a class's whole text and the host copied it into the project on every bind. What they were *for* survives
  untouched — a bot holds a plugin's values as `@Managed` methods in its own source, and the host rewrites
  nothing but the expression one returns — but a project gets that file from the template it was created
  from, and the skeleton the SDK was shipping shrank to two `@Managed` methods once
  `Bot.run(anchor, goHome, Sdk.class)` made a hand-written `install()` unnecessary. Two methods is not worth
  a contract surface, a copy on every `PluginHost.bind` and a `${package}` rewriter.
  **A plugin that wants to add its file to an existing project writes it from its own window**; nothing in
  the contract is needed for that, and nothing here replaces the removed pair.
  **A removal after `v0.1.6`**, which was cut and pushed on 2026-09-21 and still contains `PluginSource` —
  see the note on japicmp at the top of this section.

- **The whole parameter-data surface: `ParameterGroup`, `ParameterEdit`, `StudioPlugin.parameters(String)`,
  `parameterRows(String)` and `parameterEdited(ParameterEdit)`.** A plugin declared a section and the host
  asked it for that section's rows. **Nothing ever declared one** — the SDK's group was the only
  implementation in existence and it declared no rows, and `botmaker-plugin-basics`' `ParameterStore.declare`
  had no caller anywhere — so `parameterRows` answered out of a pre-2026-09-17 project's JSON and empty for
  every project created since. A second reader of a format nothing writes is the thing the umbrella
  `CLAUDE.md` forbids by name.
  What replaced it had already replaced it: a parameter is a `@Param` static field in the bot's own Java
  (2026-09-17), read and written off the syntax tree. **A plugin that wants a row of its own puts a `@Param`
  field in the file it ships**, and the host's ordinary walk of the bot's sources finds it — so the surface
  is not replaced by a smaller one, it is not needed.
  **`ParameterRow` stays**: it is still the shape one row crosses in, and the window still draws its value
  with the slot editor the canvas uses. It no longer refers to a group, and its category is documented as the
  free text it always was.
  **A removal after `v0.1.6`**, like the one above.

## [0.1.7] — 2026-09-23

**Release this as `0.2.0`.** Everything under *Removed* below came after `v0.1.6`, which was cut and
pushed on 2026-09-21 and still holds `ValueCodec`, `ValueType`, `ValueCatalog`, `SourceSeed`,
`PluginSource` and `ParameterGroup`. By this module's own rule above that is a breaking release, and in
`0.x` the minor digit is the breaking one. `botmaker.japicmp.baseline` is pinned to `v0.2.0` already, so
the gate reports the missing tag and passes until it exists — the same move `v0.1.6` used.

### Added

- **Recording is the host's, and a plugin annotates** (`com.botmaker.plugin.api.record`). `Gesture` is what
  the host recognises — clicks, a drag, the wheel, typing, a key, a combo, a pause, and a pause that ends on
  something nameable. `@Records(Gesture, rank)` on a public static method says that method writes the gesture
  down; the host finds it on the plugin's `@Palette` classes and fills its parameters by type.
  `RecordedValue<T>` answers a parameter type only the plugin understands (a picture under the pointer), and
  `StudioPlugin.recordedValues()` lists them.
- **`PluginType<T>` and `ComponentType<T>`** (`com.botmaker.plugin.api.value`), replacing four declarations
  per type with one class whose every method is abstract. `PluginType` is the class a plugin owns, a
  `fresh()` that returns a real `T` rather than a Java expression as text, and the editor for it;
  `ComponentType` sits beside it for a type whose Java is a call, and says what goes in the brackets as
  *values*. `build(components(v))` equals `v` is the law, and `botmaker plugin validate` checks it.
- **`StudioPlugin.types()`**, the one surface that replaces `valueTypes()` and `sourceSeeds()`.
- **`StudioPlugin.componentTypes()`**, for a `ComponentType` that is not also a `PluginType` — the parts of
  a value, never picked on their own. The SDK's `Flow` is written as calls to `Flow.activity`, `Flow.edge`,
  `Flow.preset` and `Flow.limits` inside `Flow.of`, and those four declarations had no way to reach the
  host, so a flow could not be decoded at all.
- **`ValueContext.value(Class<T>)` and `set(Object)`** — a value crosses as a value. Every plugin used to
  parse the Java source itself, which produced three numeric-literal strippers, two argument splitters and
  one string unescaper across two modules, none of them agreeing.
- **`PluginType.freshCall()`**, `default null`, for a type whose fresh form is a *call the bot
  re-evaluates* rather than a constant. The SDK's `MatchResult` starts as `Vision.lastMatch()` — the last
  match the bot actually found. Freezing it into a value changes what the declaration means, and calling
  `Vision.lastMatch()` to obtain one would run the vision stack inside a headless validator. It answers a
  `java.lang.reflect.Method` — public, static, no parameters, returning `type()` — and the host writes the
  call and its import, so no Java text crosses; `botmaker plugin validate` checks the shape.
  It is the one thing the deleted `SourceSeed` said that `fresh()` cannot, and answering it is what makes a
  type declarable without making it editable — `editor(ctx)` may answer `null`, and the host then shows the
  expression read-only exactly as it does for a type no plugin declares.

### Changed

- **An empty `StudioPlugin.catalog()` means "the host discovers the palette"**: the host catalogues every
  `@Palette` class in the plugin's own jar. A plugin no longer lists its palette classes; overriding
  `catalog()` remains the way to build one by hand.
- **`SlotRun` crosses values.** `elements()` answers `SlotRun.Element(value, source)` — the value the host
  read, `null` when it could not, and the source for display — `allowed()` answers values, and
  `replace(List<?>)` takes values, or an `Element` to keep as written. Every element was Java text the plugin
  split and wrote itself.
- **`SlotEditor.forType(Class, …)` and `SlotEditor.forCall(Class, int, …, String…)`**, which is the
  toolkit's `CallSites` moved onto the contract: *which slot an editor claims* is contract vocabulary, and
  the helper was predicate construction with no UI in it.
- **`@Param` (`…api.params`) and `@Managed` (`…api.managed`)**, moved from `botmaker-plugin-basics`. They
  sit on a **bot's** own declarations and were kept out only because this module was `provided` on the SDK
  and so absent from a bot's classpath; that scope is `compile` now. `PluginLoader` stays parent-first for
  `com.botmaker.plugin.api.**`, so a plugin still links against the host's copy.

### Changed

- **`ComponentType.factory()` is an `Executable`**: a constructor (the default, found from
  `componentTypes()`), a public static method, or an instance method on part 0 — a chain such as
  `Precision.TIGHT.minArea(400)`, which the host reads and never writes. `factoryOwner()` is removed; it is
  the executable's declaring class. The last string naming Java in the value vocabulary is gone, so a
  renamed factory fails where the plugin builds its declaration rather than in a bot's file.
- **`@Param`'s `min` and `max` are `double`**, defaulting to negative and positive infinity. They were
  strings so a duration bound could be written `"30s"` and a codec would parse it — and no plugin parses
  anything now. `ParameterRow.bounds()` becomes `min()`/`max()`/`isBounded()` for the same reason.
- **`ParameterRow` carries the type as written** (`typeName()`), not a `ValueForm`. A form is how the host
  walks `Map<String, List<Point>>`; nothing outside the host ever walked one. A row's consumers use the
  spelling.
- **`StudioPlugin.catalog(String pinnedVersion)` → `catalog()`.** No implementation ever read the argument:
  the toolkit's base class memoised the answer ignoring it, and the one plugin in existence recorded its
  per-version curation ending on 2026-08-26.

### Removed

- **`ValueContext.setSource(String, Class<?>...)`, `SlotContext.enclosingCall()` and
  `SlotContext.replaceEnclosingCall(String, String...)`** — a plugin writing Java text, and reading the call
  around a slot as text to split. A value is written with `set(Object)`. The one user of the pair was the
  SDK's duration picker turning `Wait.time(x)` into `Wait.between(a, b)`, and that toggle went with them.
  What still crosses as text is `ValueContext.source()`, for showing what the host could not read, and
  nothing else: a fresh call is a `Method` (`PluginType.freshCall()`).
- **`ActionContext.insertAtCursor(String...)`** — Java as text from a plugin's recorder. Its one caller was
  the SDK's recorder, and recording is the host's now: the host writes the call from a `@Records` method.
- **`ValueCodec`, `ValueType`, `ValueCatalog`, `ValueForm`, `ValueContainer`, `HostContainers`, `Range`,
  `SourceSeed`, `StudioPlugin.valueTypes()`, `StudioPlugin.sourceSeeds()` and `ValueContext.form()`** — the
  whole codec and grammar layer. The codec half was dead: storage stopped being text when a parameter
  became a `@Param` field and a plugin's values became `@Managed` methods, so `parse`, `store` and
  `defaultWire` had no caller outside their own plumbing. What was still wired was wrong — a leaf
  round-tripped Java through wire text through `literal(parse(java))`, and a `java.awt.Color` parameter
  opened and closed with no edit came back rewritten. The grammar was never a plugin's to read and is
  `botmaker-studio`'s `com.botmaker.studio.plugin.grammar` now.

- **`StudioPlugin.pluginSources()` and `PluginSource`**, one day after they landed. A plugin handed the host
  a class's whole text and the host copied it into the project on every bind. What they were *for* survives
  untouched — a bot holds a plugin's values as `@Managed` methods in its own source, and the host rewrites
  nothing but the expression one returns — but a project gets that file from the template it was created
  from, and the skeleton the SDK was shipping shrank to two `@Managed` methods once
  `Bot.run(anchor, goHome, Sdk.class)` made a hand-written `install()` unnecessary. Two methods is not worth
  a contract surface, a copy on every `PluginHost.bind` and a `${package}` rewriter.
  **A plugin that wants to add its file to an existing project writes it from its own window**; nothing in
  the contract is needed for that, and nothing here replaces the removed pair.
  **A removal after `v0.1.6`**, which was cut and pushed on 2026-09-21 and still contains `PluginSource` —
  see the note on japicmp at the top of this section.

- **The whole parameter-data surface: `ParameterGroup`, `ParameterEdit`, `StudioPlugin.parameters(String)`,
  `parameterRows(String)` and `parameterEdited(ParameterEdit)`.** A plugin declared a section and the host
  asked it for that section's rows. **Nothing ever declared one** — the SDK's group was the only
  implementation in existence and it declared no rows, and `botmaker-plugin-basics`' `ParameterStore.declare`
  had no caller anywhere — so `parameterRows` answered out of a pre-2026-09-17 project's JSON and empty for
  every project created since. A second reader of a format nothing writes is the thing the umbrella
  `CLAUDE.md` forbids by name.
  What replaced it had already replaced it: a parameter is a `@Param` static field in the bot's own Java
  (2026-09-17), read and written off the syntax tree. **A plugin that wants a row of its own puts a `@Param`
  field in the file it ships**, and the host's ordinary walk of the bot's sources finds it — so the surface
  is not replaced by a smaller one, it is not needed.
  **`ParameterRow` stays**: it is still the shape one row crosses in, and the window still draws its value
  with the slot editor the canvas uses. It no longer refers to a group, and its category is documented as the
  free text it always was.
  **A removal after `v0.1.6`**, like the one above.

## [0.1.6] — 2026-09-21

### Changed

- **The contract has a package per contribution surface.** The root package held 22 types while `catalog`,
  `palette`, `value` and `meta` were tidy, so the root had become the place every new type landed. Sixteen
  moved; repoint an import with the table below and nothing else changes — no type, method or component was
  renamed, added or removed.

  | Type | Was | Is |
  |---|---|---|
  | `SlotEditor`, `SlotContext`, `SlotRun`, `ValueContext`, `TypeRef` | `com.botmaker.plugin.api` | `com.botmaker.plugin.api.slot` |
  | `ParameterGroup`, `ParameterRow`, `ParameterEdit` | `com.botmaker.plugin.api` | `com.botmaker.plugin.api.parameters` |
  | `ToolbarItem`, `ToolbarGroup`, `EnabledWhen`, `ActionContext` | `com.botmaker.plugin.api` | `com.botmaker.plugin.api.toolbar` |
  | `PluginSource`, `SourceSeed`, `ManagedValue`, `PluginValues` | `com.botmaker.plugin.api` | `com.botmaker.plugin.api.source` |

  `StudioPlugin`, `StudioServices`, `Dialogs`, `Theme`, `Runs` and `Sources` stay at the root: they are what
  `StudioServices` hands back, which a plugin reads as one facility rather than four surfaces. `catalog`,
  `palette`, `value` and `meta` are untouched.

- **This is a binary-incompatible break, taken deliberately and once.** A package move is a removal to
  japicmp and to a classloader alike, so a plugin compiled against v0.1.5 will not load against this one. It
  was allowed because the only implementors are the SDK and plugin-basics, both in this repository and both
  recompiled the same day; the window closes the day a third-party plugin exists.
  `docs/refactor/25-compatibility.md` §2 carries the dated reasoning. The gate was not weakened:
  `botmaker.japicmp.baseline` is pinned to `v0.1.6`, the tag this is released as, so the comparison resumes
  from the first build after it.

## [0.1.5] — 2026-09-21

No source changes since v0.1.4; re-released for updated upstream pins.

### Added

- **A `ValueContainer` may have arity zero — a fixed shape.** `arity()` had to be at least one, so a record
  with named components and no type arguments could only be registered as an opaque leaf, which is a string,
  which is what `ValueForm` exists to leave behind. A zero-arity container answers a fixed list from
  `partForms` and ignores the (empty) arguments; everything else works unchanged, because every other method
  already asked `partForms` rather than counting arguments. `ValueForm.Of.sourceName()` writes `Flow` rather
  than `Flow<>` for one, and `Of.last()` answers `null` instead of throwing. The SDK's `Flow`, `Activity`,
  `Edge` and `Limits` are the first four.

- **`ManagedValue(String id, String reason)` and `StudioPlugin.managedValues()`** — which of a plugin's
  values the code canvas may not edit, and the sentence to show when it refuses. A plugin declares the ids
  it answers to; the bot's own Java carries them on a `@Managed("id")` method or class
  (`com.botmaker.plugin.basics.managed.Managed`), and the host matches the two without knowing what either
  means. These are also the ids `PluginValues.open` will answer for.

- **`PluginValues`, off `StudioServices.pluginValues()`, and `PluginSource`** — a plugin's own values, kept
  as **compiled Java in the bot's own source** instead of JSON. The plugin ships one file
  (`StudioPlugin.pluginSources()`), the host copies it into the project once when the plugin is added, and
  from then on rewrites nothing but the expression a `@Managed` method returns. `ids()` and
  `open(String id)` are the whole capability: `open` hands back a `ValueContext`, which is the interface a
  slot on the canvas and a row of the Parameters window are already edited through, so a plugin's own window
  reads and writes its value with no second way to edit a value existing. A value the user has hand-edited
  into something that is not a single `return <expression>;` answers empty and is shown read-only with the
  reason. `default`, answering `PluginValues.NONE`, so a host with no source tree behind it — the `botmaker`
  CLI's validator — is unaffected. Design: `docs/refactor/33-plugin-java.md`.
- **`ValueContext.form()`, `source()` and `set(String, String...)`** — a value crosses as the **Java that
  writes it**, everywhere. A `ValueContext` spoke a `List<String>` wire form until now, which could say a
  leaf and a flat list of leaves and nothing else, so an editor could never be handed `Map<String,
  List<Point>>` even though a bot may declare such a field; and it was a second encoding of a value beside
  the Java one, kept in step by hand. `form()` is the whole `ValueForm` tree, so an editor may claim a
  composite rather than a leaf.
- **`ValueForm`** — the type of a value as a tree: a catalogued `Leaf`, an `Of` over a `ValueContainer`, or a
  `Declared` class the bot itself writes. Nested to any depth, so a field declared `Map<String, List<Point>>`
  is something the vocabulary can now say at all. It **replaces `ValueChoice` and `ValueShape`**, which are
  deleted below. `ValueForm.leaf()` is the one question that survived them: the single type a form's values
  are typed as, which is what a declared set of choices and a declared range are asked of, and `null` for a
  form with more than one. Design: `docs/refactor/32-generic-values.md`.
- **`ValueContainer<C>`** — a composite a value may be built out of, registered in a `ValueCatalog` exactly
  as a `ValueType` and its `ValueCodec` are. **A plugin may now contribute its own** — `Set`, `Optional`,
  an `Either<L, R>` — with no contract change. A container takes a composite apart into typed parts
  (`parts`) and puts it back together from typed parts (`build`), and declares the static factory's name;
  **the host owns every character of syntax**, written once for all containers as `Owner.factory(p₁, …, pₙ)`.
  Nothing about a container is a string function, which is the rule `docs/refactor/33-plugin-java.md` sets
  for the whole design. `arity()` counts *type* arguments and `parts` counts *values*, with `partForms`
  carrying the static type of each part so the recursion stays typed.
- **`ValueCatalog.initializer(ValueForm, Object)`, `valueOf(ValueForm, String)` and `imports(ValueForm)`** —
  one writer and one reader over the whole type tree, both total, both over **live values** rather than a
  wire encoding. A composite's canonical form is its Java initialiser and nothing else, so there is no second
  spelling to keep in step. The flat `initializer(ValueChoice, List<String>)` and `valueOfInitializer` now
  delegate to them and keep their signatures and their behaviour exactly, which is what pins the new
  implementation against the old tests.
- **Three containers seeded into every catalog** — `java.util.List` (`of`), `java.util.Map` (`ofEntries`)
  and `java.util.Map.Entry` (`entry`) — so a project with no plugin installed still has a list and a map.
  They are ordinary registrations with no privilege, which is what keeps the built-ins honest about the
  interface a plugin's container will use. **A map is always written `Map.ofEntries(Map.entry(k, v), …)`**,
  never `Map.of`: one spelling means one rule for the writer and one for the reader, and no behaviour change
  at the eleventh entry.

### Changed

- **`ParameterRow` carries a `ValueForm`, and its value is one source string.** `named(String, ValueForm)`
  is the only way a row is built and `form()` is what it holds. `value()` was a `List<String>` of wires — one entry for an ordinary row,
  one per item for a list-shaped one — and that list was only ever there to carry the *list*: a form says
  `Map<String, List<Duration>>`, which no flat list of wires can encode. It crosses as the Java initialiser
  a field of that form takes, which is what `ValueCatalog.initializer` writes and `valueOf` reads back.
  `ParameterEdit.value()` changes the same way and for the same reason, so one spelling crosses in both
  directions. `singleValue()` is gone from both. `32-generic-values.md` decision 6, breaking, taken while no
  third-party plugin exists.

- **`ValueCatalog.partsOfInitializer`, `initializerOfParts` and `itemOfLiteral`** — the grammar as an
  *editor* needs it. `valueOf` answers a composite as one live object, which a generator wants and a value
  cell cannot use: a cell edits one part at a time, and a part its codec refuses must be drawn as written
  rather than dropped from the answer. So a composite is taken apart one level at a time into parts that are
  themselves source, each with its own form, and composed back through the container's own factory. A blank
  part or a count the container cannot hold declines, exactly as everything else here declines rather than
  guesses. `itemOfLiteral` is `literal` read backwards for one leaf — the only place a second spelling of a
  value still exists, because a leaf's own control has text where a composite has none.

- **`ValueCatalog.containerForJava(String)` and `defaultValue(ValueForm)`** — the container a written type
  *name* means (the counterpart of `forJava(String)`, for a host reading a bot's source with no bindings),
  and the value a fresh field of a form starts with: the leaf's own default, or an **empty** composite. A
  container a user has not filled in has no parts, so seeding one item is not the default a list should get.

- **`ValueCodec.wireOfLiteral(String)` is replaced by `valueOfLiteral(String) → Optional<T>`, and it is
  abstract.** The old method answered the *stored text* a literal came from and was a `default` returning
  empty, so a type could be registered with no reader and nothing said so — nine of the seventeen shipped
  types implemented it and eight silently did not, which is a value the editor writes into a user's Java and
  thereafter refuses to edit. The new one answers the **value** directly, which removes the wire as a
  way-station now that a composite's canonical form is its Java initialiser; and it has no default, so the
  inverse is something the compiler asks for at the one moment the author has the literal in front of them.
  Declining a *particular* source is unchanged and still the honest answer for an initialiser a plugin never
  emits. This is a breaking change to the contract, taken while no third-party plugin exists.

- **`StudioPlugin.managedFields()` and `ManagedField`** — a plugin says which `static final` constants it
  keeps in step through its own window (its type, and the sentence to show instead). The host draws them,
  gives their value the plugin's `SlotEditor.preview`, and refuses a canvas edit; a class holding nothing but
  such constants is refused whole. It is what lets a picture class be read-only without the host knowing what
  a picture is. A `default` returning nothing, so an older plugin manages nothing and every field stays as
  editable as it was.

### Removed

- **`ManagedField` and `StudioPlugin.managedFields()`**, replaced by `ManagedValue` above. A managed field
  claimed every `static final` field whose declared *type* matched, which cannot tell two same-typed classes
  apart, and the host inferred from it that a class of nothing but such constants was managed whole. Both
  were guesses about shape: a bot keeping one picture beside ordinary code was locked out of it, and a
  second class of pictures could not be told from the first. An annotation is a statement.

- **`ValueChoice` and `ValueShape`.** A choice was a `ValueType` plus a four-constant shape, and it could
  not say `Map<String, Duration>`, `List<List<Point>>` or anything else with two type arguments or two
  levels — a field javac accepts perfectly well, read as unknown and refused. The shape also answered two
  unrelated questions at once, *how many* and *out of what set*, and the second was never a property of a
  type: it is what the declaration wrote down, which is `ParameterRow.options()` and has been all along.
  `ValueForm` says the first and nothing says the second twice. `ParameterRow.type()` and
  `named(String, ValueChoice)` go with them, as does `ValueForm.asChoice(boolean)`, the one-directional
  bridge that existed so callers could move across one at a time.

- **`ValueCatalog.imports(ValueChoice)`**, replaced by `imports(ValueForm)`, which walks the whole tree.
  The flat writer and reader are **renamed rather than deleted**: `initializer(ValueChoice, List<String>)`
  and `valueOfInitializer(ValueChoice, String)` are now `initializerOfWires(ValueForm, List<String>)` and
  `wiresOfInitializer(ValueForm, String)`. They compose nothing of their own — each delegates to
  `initializer`/`valueOf` — and exist for the one kind of caller that still holds a value as one string per
  item, a plugin whose own JSON file keeps it that way. They are named for the wire so that nothing reaches
  for them by accident, and they go when those files do.

- **`ValueContext.value()` and `set(List<String>)`**, replaced by `source()` and
  `set(String, String...)` above. With them go **`SlotContext.currentSource()`, `replaceWith`,
  `enclosingClass()`, `enclosingMethod()` and `enclosingSource()`** — the first two are now what every value
  answers rather than only a slot, and the last three are the nullable halves of
  `enclosingClassName()`/`enclosingMethodName()`/`enclosingCall()`, which become abstract.
  **`SlotContext.asSlot()`, `run()`, `SlotRun.allowed()`, `ActionContext.projectName()` and
  `Dialogs.owner()`** go the same way: each was a nullable member kept beside the `Optional` sibling that
  replaced it, and a deprecated member in an unreleased API is a second spelling nobody has yet written
  against.

- **`Models`, `StudioServices.models()`, `StudioPlugin.modelCalls()` and the whole
  `com.botmaker.plugin.api.model` package** — `ModelCall`, `ModelStatement`, `MethodRef`. Shipped earlier the
  same day and **withdrawn before any host implemented it**: a model as a sequence of statements made the
  host the author of a compilation unit, which forces it to own the package, the class name, the imports and
  the ordering. `PluginValues` above is the replacement, and the difference is that the plugin writes the
  file and the host rewrites one expression inside it.

  Breaking, like everything above, and taken while no third-party plugin exists.

## [0.1.4] — 2026-09-19

### Added

- **`StudioPlugin.managedFields()` and `ManagedField`** — a plugin says which `static final` constants it
  keeps in step through its own window (its type, and the sentence to show instead). The host draws them,
  gives their value the plugin's `SlotEditor.preview`, and refuses a canvas edit; a class holding nothing but
  such constants is refused whole. It is what lets a picture class be read-only without the host knowing what
  a picture is. A `default` returning nothing, so an older plugin manages nothing and every field stays as
  editable as it was.

## [0.1.3] — 2026-09-19

No source changes since v0.1.2; re-released for updated upstream pins.

No source changes since v0.1.1; re-released for updated upstream pins.

### Added

- **`ValueCodec.wireOfLiteral(String)`**, `default` and declining by default — `literal` read backwards.
  A user parameter is a field in the bot's own Java now (`@Param` in `botmaker-plugin-basics`), so its
  value *is* that field's initialiser: an editor that can write one but not read one can only offer to
  overwrite. `literal` writes the parsed value structurally (`java.time.Duration.ofMillis(3000L)`,
  `new java.awt.Color(255, 0, 0)`) so a bot cannot throw while starting, and nothing but the codec can undo
  that spelling. Empty means *not recognised*, and the host then shows the source read-only rather than
  guessing — which is also the right answer for a hand-written initialiser no plugin would emit.
  The round trip is the contract: `wireOfLiteral(literal(parse(wire)))` equals `store(parse(wire))`.
- **`ValueCatalog.valueOfInitializer(ValueChoice, String)`** — the shape-aware composition of it, mirroring
  `initializer` in the other direction. A `java.util.List.of(…)` source answers one wire per item, and an
  item the codec declines makes the whole answer empty: half a list is not a value.

### Removed

- **`StudioPlugin.parameterDeclared(ParameterDeclaration)` and the `ParameterDeclaration` record.** They
  shipped on 2026-09-10 and are gone eight days later, for the reason they existed: a user parameter is not
  a row a plugin stores any more, it is a `@Param` static field in the bot's own Java, and the host adds,
  renames, retypes, refiles and removes one by editing the syntax tree. A plugin's rows are the plugin's own
  — an activity's enable flag, a capture target — and a plugin declares those in its own code, where a wire
  form for *here is the row I want* buys nothing. `parameterRows(String)`, `parameterEdited(ParameterEdit)`,
  `ParameterRow`, `ParameterEdit` and `ParameterGroup` are unchanged: read the rows, change a value.
- **This is a breaking change**, and it is allowed here only because there are no third-party plugins yet
  (umbrella `CLAUDE.md`, *Compatibility §2 is suspended*). A plugin that overrode the method fails to
  compile, which is the honest outcome — a `default` kept as a courtesy would have been a surface the host
  no longer calls, and a plugin writing user parameters nobody reads.

## [0.1.2] — 2026-09-18

No source changes since v0.1.1; re-released for updated upstream pins.

### Added

- **`ValueCodec.wireOfLiteral(String)`**, `default` and declining by default — `literal` read backwards.
  A user parameter is a field in the bot's own Java now (`@Param` in `botmaker-plugin-basics`), so its
  value *is* that field's initialiser: an editor that can write one but not read one can only offer to
  overwrite. `literal` writes the parsed value structurally (`java.time.Duration.ofMillis(3000L)`,
  `new java.awt.Color(255, 0, 0)`) so a bot cannot throw while starting, and nothing but the codec can undo
  that spelling. Empty means *not recognised*, and the host then shows the source read-only rather than
  guessing — which is also the right answer for a hand-written initialiser no plugin would emit.
  The round trip is the contract: `wireOfLiteral(literal(parse(wire)))` equals `store(parse(wire))`.
- **`ValueCatalog.valueOfInitializer(ValueChoice, String)`** — the shape-aware composition of it, mirroring
  `initializer` in the other direction. A `java.util.List.of(…)` source answers one wire per item, and an
  item the codec declines makes the whole answer empty: half a list is not a value.

### Removed

- **`StudioPlugin.parameterDeclared(ParameterDeclaration)` and the `ParameterDeclaration` record.** They
  shipped on 2026-09-10 and are gone eight days later, for the reason they existed: a user parameter is not
  a row a plugin stores any more, it is a `@Param` static field in the bot's own Java, and the host adds,
  renames, retypes, refiles and removes one by editing the syntax tree. A plugin's rows are the plugin's own
  — an activity's enable flag, a capture target — and a plugin declares those in its own code, where a wire
  form for *here is the row I want* buys nothing. `parameterRows(String)`, `parameterEdited(ParameterEdit)`,
  `ParameterRow`, `ParameterEdit` and `ParameterGroup` are unchanged: read the rows, change a value.
- **This is a breaking change**, and it is allowed here only because there are no third-party plugins yet
  (umbrella `CLAUDE.md`, *Compatibility §2 is suspended*). A plugin that overrode the method fails to
  compile, which is the honest outcome — a `default` kept as a courtesy would have been a surface the host
  no longer calls, and a plugin writing user parameters nobody reads.

## [0.1.1] — 2026-09-17

### Added

- **`ValueCodec.wireOfLiteral(String)`**, `default` and declining by default — `literal` read backwards.
  A user parameter is a field in the bot's own Java now (`@Param` in `botmaker-plugin-basics`), so its
  value *is* that field's initialiser: an editor that can write one but not read one can only offer to
  overwrite. `literal` writes the parsed value structurally (`java.time.Duration.ofMillis(3000L)`,
  `new java.awt.Color(255, 0, 0)`) so a bot cannot throw while starting, and nothing but the codec can undo
  that spelling. Empty means *not recognised*, and the host then shows the source read-only rather than
  guessing — which is also the right answer for a hand-written initialiser no plugin would emit.
  The round trip is the contract: `wireOfLiteral(literal(parse(wire)))` equals `store(parse(wire))`.
- **`ValueCatalog.valueOfInitializer(ValueChoice, String)`** — the shape-aware composition of it, mirroring
  `initializer` in the other direction. A `java.util.List.of(…)` source answers one wire per item, and an
  item the codec declines makes the whole answer empty: half a list is not a value.

### Removed

- **`StudioPlugin.parameterDeclared(ParameterDeclaration)` and the `ParameterDeclaration` record.** They
  shipped on 2026-09-10 and are gone eight days later, for the reason they existed: a user parameter is not
  a row a plugin stores any more, it is a `@Param` static field in the bot's own Java, and the host adds,
  renames, retypes, refiles and removes one by editing the syntax tree. A plugin's rows are the plugin's own
  — an activity's enable flag, a capture target — and a plugin declares those in its own code, where a wire
  form for *here is the row I want* buys nothing. `parameterRows(String)`, `parameterEdited(ParameterEdit)`,
  `ParameterRow`, `ParameterEdit` and `ParameterGroup` are unchanged: read the rows, change a value.
- **This is a breaking change**, and it is allowed here only because there are no third-party plugins yet
  (umbrella `CLAUDE.md`, *Compatibility §2 is suspended*). A plugin that overrode the method fails to
  compile, which is the honest outcome — a `default` kept as a courtesy would have been a surface the host
  no longer calls, and a plugin writing user parameters nobody reads.

## [0.1.0] — 2026-09-16

### Added

- `ToolbarGroup.OVERLAY` — the overlay editor's own item row. A plugin contributes to it through the
  `toolbarItems()` it already has; the host filters by group, so there is no second surface.
- `ActionContext.overWindowTitle()`, `overBounds()` and `insertAtCursor(String...)`, all `default`. The only
  host facts an overlay action cannot get for itself: which window the HUD is drawn over, where it is, and the
  editor's insertion cursor. `insertAtCursor` closes the loss recorded when the macro recorder became a
  plugin — recorded actions could no longer land at the overlay's cursor.
- `ActionContext.Area` — four ints, for `overBounds()`.

- **The declaration half — `StudioPlugin.parameterDeclared(ParameterDeclaration)`.** The host says *here is
  the row I want under this name*, and the owner answers with the row as it stored it. That one call is
  adding a parameter, deleting one, renaming it, retyping it, changing its declared choices, its range, its
  category, its note or who it is offered to — nine things a window does, and no verb the contract has to
  learn. A verb would have made this module know what retyping means, which is a rule about a plugin's own
  value types; a `kind` enum would have frozen today's list of verbs. `ParameterDeclaration` is a record the
  **host** constructs, so it may grow a component, exactly like `ParameterEdit` and `Sources.Use`.
  `Optional.empty()` covers a removal, a group the plugin does not own and a refusal alike — the host redraws
  the section from `parameterRows` afterwards either way.

- **Parameter data — `StudioPlugin.parameterRows(String)` and `StudioPlugin.parameterEdited(ParameterEdit)`,
  with `ParameterRow` and `ParameterEdit`.** The seventh contribution surface, and the first where a plugin
  hands over *project data* rather than something it decided at build time. `ParameterGroup` already said
  that a plugin declares the section and a user declares the values in it; what was missing was a way for
  the values to reach the window without the host parsing one plugin's file. Both methods are `default` and
  answer nothing, so a plugin compiled against an earlier release contributes no rows and is asked for
  nothing.
- **`StudioPlugin.projectOpened(StudioServices)`** — the mirror of `projectClosing()`, and what makes the
  data surfaces answerable. `parameterRows` takes a group id and nothing else, deliberately: rows are asked
  for every time a window is drawn, and a surface handed the host on every call would make every future one
  take it too. So the host says *here is the project* once per bind, and the plugin reads its own file from
  `projectDir()`/`resourcesDir()` when it is asked. A capability rather than a surface, for the reason
  `projectClosing()` already gives from the other end: a plugin is constructed once and then serves whatever
  is bound to it, so which project it has is the one fact it cannot establish for itself. `default`, and
  nothing expensive belongs in it — a project open must not pay for a window nobody has looked at.
- **`ParameterRow`** — one row as its owner hands it over: a name, a `ValueChoice`, the stored
  `List<String>`, a description, a category out of the group's declared set, a `Visibility`, the declared
  options and a `Range`. Every component is vocabulary this module already owns, the value is text exactly
  as `ValueCodec` stores it, and no `Class<?>` crosses. **A final class with a builder, not a record**: a
  plugin constructs it, so a component added later would throw `NoSuchMethodError` in every plugin already
  compiled (compatibility trap #2).
- **`ParameterEdit`** — the group, the name and the new stored text, on the way back. **A record, and it may
  grow**: the *host* constructs it and a plugin only reads it, which is the same call `Use` makes.
  `parameterEdited` answers the row as stored, or `Optional.empty()` for a row it does not own — one return
  type that carries a clamp, a normalisation and a refusal without the host modelling any of them.

- **`ValueCatalog.forJava(Class<?>)` — a type is asked for by the Java class it is.** `forJava(Duration.class)`
  answers the `DURATION` registration; `forJava(String)` does the same from a type name. The id stays the
  persisted identity and stays what a project file holds; what changes is that nobody outside the plugin
  registering a type has to write it down. A wrapper finds its primitive, so `Integer.class` and `int.class`
  are one type — which is how a list of them is asked for. The class is read and never loaded: only its names
  are taken off the object the caller already holds, because two classloaders make a `Class` comparison
  meaningless.
- **`ValueType.javaName()`** — the import when there is one, the source spelling otherwise. What the index
  above is keyed on.
- **`ValueCatalog.javaClashesWith(ValueCatalog)`** — the Java types two plugins both claim, reported the way
  `clashesWith` reports two claims on one id. Merging still never throws and drops no registration: the loser
  keeps its id, so a project that stored values of it still reads them.

### Changed

- **`ValueCatalog.Builder.add` refuses two types claiming one Java type**, exactly as it already refuses one
  id registered twice. It was true of the SDK's seventeen types by accident rather than by construction, and
  an index built on an accident answers whichever registration happened to come first.

- **An `Optional` sibling for every nullable member a plugin receives**, and the old member is deprecated
  with a `@ReplacedBy` pointing at it. Nothing changes behaviour and the host still implements the original
  in every case — the siblings are `default` views over them, so an older host and a newer one answer the
  same thing.

  | was | now | `null` meant |
  |---|---|---|
  | `SlotRun.allowed()` | `allowedSources()` | **anything goes** — while `List.of()` means *nothing allowed* |
  | `ValueContext.asSlot()` | `slot()` | a Parameters row, not a slot |
  | `SlotContext.run()` | `siblingRun()` | the slot stands alone |
  | `SlotContext.enclosingSource()` | `enclosingCall()` | not an argument of a call |
  | `SlotContext.enclosingClass()` | `enclosingClassName()` | the host could not resolve the call |
  | `SlotContext.enclosingMethod()` | `enclosingMethodName()` | as above |
  | `ActionContext.projectName()` | `openProjectName()` | no project is open |
  | `Dialogs.owner()` | `ownerWindow()` | the editor is not yet in a scene |

  **`allowed()` is the one that earned the change.** Two opposite absences shared one `List` type there and
  the javadoc named the `null` as the ordinary case, so `for (String s : run.allowed())` — the shape an
  author writes without thinking — throws on nearly every slot, and the one shape that does *not* throw is
  the one that must offer nothing. An `Optional` cannot be iterated by accident.

  Every other entry is the same hazard at lower stakes: each `null` is a state that never occurs while the
  editor is being written (against a slot, in a resolved call, with a project open, attached to a scene) and
  is ordinary afterwards.

- `OptionalSiblingsTest` holds the delegation. The interesting half of each case is the **present** one — a
  broken delegation is silent, and shows up as an editor that never sees a value the host did supply.

### Changed

- `ValueContext.single()`'s javadoc says why it null-checks `value()`, which the same interface documents as
  never null: this method's whole promise is that it is total, so it must not be where a broken host
  implementation surfaces as a `NullPointerException` inside somebody's editor. `value()`'s rule is
  unchanged.

### Removed

- **`com.botmaker.plugin.api.authoring` is gone — 880 lines, 20% of this module.** `ProjectModel`,
  `ActivityModel`, `VariableModel`, `FlowModel`, `FlowNodeModel`, `FlowEdgeModel` and `PresetModel` are
  `com.botmaker.sdk.authoring` again, which is where they were until 2026-08-31. `ProjectModel`'s first line
  is *"This is `activities.json`, as a value"* — the SDK's file. A plugin that is not the SDK has no
  activities, no flow and no presets, and could never construct one meaningfully; they were plugin #1's
  concepts wearing the contract's name, which is what `Assets` and `SourceChoice` were deleted for on
  2026-08-27. The commit that brought them here also added `jackson-annotations` to this pom, the one
  dependency the module must not have; that was pulled back out within the day and the records stayed.
- **It also removes a trap in every bot ever built.** `ProjectData` runs inside a running bot and read four
  constants off `FlowModel` and `FlowEdgeModel` — and **this module is not on a bot's classpath**, because
  the SDK declares it `provided`. It did not crash only because all four are `public static final`
  `int`/`String` with literal initialisers, which javac copies into the calling class file (JLS §13.1);
  disassembly confirmed `ProjectData.class` held zero references to `plugin/api/authoring`. Changing any one
  of them to a computed value would have given every bot a `NoClassDefFoundError`. Five of the seven records
  name no contract type at all, so they link in a bot cleanly now.

- **`Region` is no longer in the contract.** It moved to `com.botmaker.plugin.toolkit.Region`, unchanged. It
  arrived here for `Capture`, a host capability deleted on 2026-08-31; with that producer gone **no contract
  signature takes or returns it**, and its only remaining producer is the toolkit's own `ScreenPicks`. A
  record that travels only between a plugin and the widget kit does not belong in the artifact both sides
  must agree on for ever. A plugin using it changes one import.
- **`Category`'s eight constants** — `VISION`, `INTERACTION`, `CAPTURE`, `LAUNCH`, `EMULATOR`, `GEOMETRY`,
  `BOT`, `UTIL`. Nothing could reference them: `@Palette(category = …)` takes a `String`, so a facade names
  its group as text. They were the default plugin's menu sitting in the contract. The record and both `of`
  overloads are untouched; a plugin joining an existing group writes the id, which is what the annotation
  makes it write anyway.

## [0.0.4] — 2026-09-04

### Fixed

- **The pin `0.0.3` added was itself unbuildable on JitPack**, which is why that tag is missing too. It
  named `maven-compiler-plugin` **3.13.0**, and the plugin raised its own Maven prerequisite from 3.2.5 to
  3.6.3 in 3.12.0 — JitPack's Maven is older than that, so the build stopped one line further down than
  before:

  ```
  [ERROR] The plugin org.apache.maven.plugins:maven-compiler-plugin:3.13.0 requires Maven version 3.6.3
  ```

  Pinned to **3.11.0**, the newest version that builds there and the one `botmaker-shared` — the module
  that never broke — has always used. Use `0.0.4`; `0.0.3` was never published.

## [0.0.3] — 2026-09-04

### Fixed

- **This module is resolvable from JitPack again.** `v0.0.2` was published and could not be built: the pom
  did not pin `maven-compiler-plugin`, and JitPack's Maven defaults it to **3.1** — a version that predates
  `maven.compiler.release` (added in 3.6), ignores it, and falls back to `source 5`:

  ```
  [ERROR] Source option 5 is no longer supported. Use 8 or later.
  ```

  It broke on 2026-09-02, the day the platform moved to Java 25, and nothing downstream of the contract
  could resolve it for two days — the toolkit, `botmaker-plugin-host`, `botmaker-cli` and the SDK all
  failed with `Could not find artifact com.github.LiQiyeDev:botmaker-studio-api`. Nothing on this side
  changed: the artifact this tag publishes is what `v0.0.2` was meant to be.

## [0.0.2] — 2026-09-02

### Changed

- **Compiled for Java 25 (LTS), against JavaFX 25.0.4.** A plugin compiling against this contract needs a
  JDK 25 or newer; a host loading one needs a 25 runtime. This is a floor rather than a feature — nothing in
  the contract changed shape — but it is the kind of floor that produces `UnsupportedClassVersionError` at
  load rather than a compile error, so it is worth reading before upgrading. The poms say
  `maven.compiler.release` now instead of `source`/`target`, which is what makes the platform API checked
  rather than merely the bytecode level.

## [0.0.1] — 2026-09-02

First release. **`0.x` on purpose**: the contract is still in development, there are no third-party plugins,
and the one implementor — the SDK — is rebuilt from the same reactor on every change. The never-grow-a-record
rule that protects already-compiled plugins is suspended until a second plugin exists, and a `1.0.0` would
claim a stability this does not yet have.

### The contract

- **`StudioPlugin`** — what a plugin implements. **Every method but `id()` is `default`**, which is the whole
  versioning strategy of the module: a plugin built against an older contract keeps loading, and a host
  meeting an older plugin gets the declined value rather than an `AbstractMethodError`.

  Eight surfaces: `id`, `displayName`, `catalog(pinnedVersion)`, `slotEditors`, `sourceSeeds`, `valueTypes`,
  `parameters(pinnedVersion)`, `toolbarItems`, and the lifecycle callback `projectClosing`.

- **`StudioServices`** — what the host offers back: `projectDir`, `resourcesDir`, `theme`, `dialogs`, and the
  three `default` ones — `runs()`, `sources()` and `status(String)`.

  **The rule for what may ever go here is that the host must be the *only possible* source of it.** Not that
  the host happened to write it first, and not that a real editor needed it — that was the earlier test, and
  it is what let the contract grow a vocabulary belonging to one plugin. An `Assets` service and a
  `Capture.SourceChoice`/`Frame`/`Sample` family were built during development and **deleted before this
  release**: they named one plugin's concepts (a *named picture*, a *capture source*) in the contract's own
  package, which no second plugin could have done. Everything a plugin might otherwise ask the host for it
  can do itself, because `botmaker-shared` is published and any plugin may depend on it — enumerating
  monitors, windows and emulator instances, grabbing their pixels, reading an installed game library. **The
  contract grows capabilities, never vocabularies.**

### The palette

- **`PaletteCatalog`, built by reflection** — `PaletteCatalog.of(Mouse.class, Keyboard.class, …)`. One class
  literal per facade, so the class list is javac-checked; the members are discovered from the type's own
  `getDeclaredMethods()`. `FacadeEntry`, `MemberEntry`, `MemberId`, `Category` and `SourceOrder` describe
  the result.
- **Curation is opt-out and its unit is the member *name*, not the overload** — every public declared method
  is offered, as one menu entry per name with a lead shape and a submenu. The exceptions travel with the
  member they annotate, in `com.botmaker.plugin.api.palette`: **`@Palette`** on the type (this type is
  catalogued), **`@Hidden`** on a type or member (not offered), **`@PaletteLabel`** and **`@PaletteDefault`**.
  All four are `RUNTIME`, because the plugin reflects on them itself.
- **Two bits, not three states.** `@Palette` says *catalogued* — the recognition set, which answers imports
  and *does `Point` mean this plugin's or `java.awt`'s*. `@Hidden` says *not offered*. A value type being
  recognised but never proposed is the ordinary case, and it needs no third state to express.
- **A malformed catalog is collected, never thrown.** `PaletteCatalog.problems()` reports a bad category, two
  leads on one name or a label on a hidden member. `ValueCatalog.merge` is the precedent and the rule behind
  both is the same: **no malformed catalog may be why a project will not open.**
- **Present means curated.** A type in a catalog offers exactly the members it lists; a type absent from it is
  not offered. An entry with an empty member list is a verdict, not an omission.

### The value vocabulary — open, and the contract's rather than any plugin's

- **`com.botmaker.plugin.api.value`**: `ValueType`, `ValueShape`, `ValueChoice`, `Visibility`, `Range`,
  `ValueCodec<T>` and `ValueCatalog`.
- **`ValueType` is not an enum.** Its identity is the persisted `id()`; it is built through `ValueType.of(id)`
  and registered in a `ValueCatalog`. A closed enum is right for one plugin and wrong for two — a plugin
  wanting a `Channel` variable would need a constant granted in somebody else's enum, which is the back door
  the platform exists to close. **Never compare a `ValueType` by object identity**: two plugin classloaders
  make that meaningless, and the id is what the file holds anyway.
- **`ValueType.unknown(id)` is what makes an open vocabulary safe.** An id nothing registered keeps its raw
  text, renders read-only and declines to emit. That state was unreachable while the set was closed; it is
  the ordinary state of a project opened without one of its plugins.
- **`ValueCodec<T>` is per *item*, not per value** — `parse(String)` / `store(T)` / `literal(T)`. Shape is
  composed above it by `ValueCatalog.initializer`, so one codec serves all four shapes without knowing they
  exist, and `T` never crosses to the host: only `literal(parse(wire))`, behind a wildcard capture. **The
  host never loads a plugin's value class.**
- **`ValueCatalog.types()` answers in registration order**, and a merge appends rather than reshuffling, so
  installing a second plugin does not reorder the first's types. (It held a `Map.copyOf` during development,
  whose iteration order is unspecified *and randomised per JVM run* — every "what type is this variable"
  dropdown came out different each time the host started.)
- **No JSON annotations, deliberately.** The contract declares the wire *form*; whoever owns the file supplies
  the parser. Adding a JSON library here would impose it on every plugin.

### Editing a value

- **`SlotEditor`** — `matches(TypeRef)` / `create(SlotContext)`, plus `preview(ValueContext)` (`default null`)
  for the one place the host *shows* a value without editing it: beside a declared choice, in the list an
  author picks from. Plain text is wrong there whenever the stored string is a reference rather than the
  value — a template name is not a picture.
- **`SlotContext`** carries `enclosingClass()`, `enclosingMethod()` and `argIndex()`, so an editor can be
  chosen by the **call** rather than by the type — the only way to tell a Steam app id from a window title
  when both are `String`.
- **`SlotContext.enclosingSource()` and `replaceEnclosingCall(String, String...)`** — an editor may rewrite the
  whole call its slot sits in, not only the slot, for when the choice is a **shape** rather than a value:
  *"wait somewhere between 800ms and 2s"* is not a different duration from *"2s"*, it is a two-argument call
  where there was a one-argument one. Source text in, source text out, exactly like `replaceWith`.
- **`SlotRun`, reached through `SlotContext.run()`** — several sibling slots edited as one, for a value the
  author writes as a *run* of arguments (three pictures to match any of). `elements()` are the run's Java
  expressions in order; `replace(List<String>, String...)` writes the whole run, because an editor confined
  to one argument can change an element and never add or remove one. `minimum()` and `allowed()` are the
  host's two narrowings — how few elements the surrounding code still compiles with, and the only element
  sources it will still accept — and **both are opaque Java source**: the host says these arguments are one
  list and what the code around them permits, and the plugin, which knows what the strings mean, decodes
  them itself. `null` for a slot that stands alone, which is nearly every slot.
- **`ValueContext`** is the same value seen from the Parameters window, where there is no call and no syntax
  tree. One editor serves both.

### Rewriting the user's Java

- **`Sources`, reached through `StudioServices.sources()`.** `find(List<String>)` answers where a needle
  occurs; `replace(Map, historyLabel, reviewNote)` rewrites it in the open buffer *and* on disk and says which
  files changed. `Sources.NONE` is the total no-op a host with no project answers with, so a plugin never
  null-checks and never asks whether rewriting is supported.
- **Needles are matched as tokens, never as text**: `Templates.ORE` matches `Templates . ORE` and does not
  match `Templates.OREX` or `MyTemplates.ORE`; `"images/ore.png"` matches that whole string literal and
  nothing inside a longer one. **Tokens rather than a regex on purpose** — a regex would hand every plugin the
  power to corrupt a user's source with a bad pattern, and would pin one flavour of regex semantics into a
  surface only a major release may break. **Text rather than an AST, equally on purpose**: the file that most
  needs a rename to reach it is the one the user has open and half-edited, which does not parse.
- It passes the host-only test on every part — the open buffers are editor state, the walk knows which files
  the bot owns, and the review mark and the history snapshot are the host's own undo model — while what to
  search for stays entirely with whoever owns the thing being renamed. **`Use` is host-constructed only**, so
  it may grow a component later without the `NoSuchMethodError` every already-compiled plugin would take from
  a changed canonical constructor; for the same reason replacements are a `Map<String,String>` rather than a
  record a plugin would call a constructor on.
- **`SourceSeed`** — the starting expression for a type the host is asked to write down and knows nothing
  about, so the host carries no arm per plugin type.

### The toolbar — the one surface where a plugin contributes data

- **`StudioPlugin.toolbarItems()`**, with `ToolbarItem`, `ToolbarGroup`, `EnabledWhen` and `ActionContext`.
  **The plugin contributes data and the host builds the node**, deliberately unlike `SlotEditor`, which hands
  back a `Node`. The difference is expressiveness, not consistency: a bespoke image picker cannot be described
  as data and a button can, and describing it as data is what lets the host keep what a *shared* bar has to
  own — grouping, ordering, packing, the overflow menu, the icon box and the theme. Two plugins returning
  nodes would produce a bar with two button heights.
- **The label and the icon are `Supplier`s**, because the host's own bar already had two buttons that relabel
  from project state and a third that resolves a game's real title and cover art on a background thread. A
  record of `String` would have described a toolbar nobody has. The obligation is stated where it will be
  read: cheap and pure, called during layout.
- **`ToolbarGroup` is a closed enum the host owns**, and `ToolbarGroup.STUDIO` is **refused** with the plugin
  named — quietly re-homing it would put a plugin's button where a user reads the application rather than
  their project. A plugin picks a group and an order within it; it cannot open a section, because a bar whose
  shape depends on install order is a bar nobody can predict.
- **`EnabledWhen` is a closed set, not a `BooleanSupplier`** — four states the host already broadcasts, so
  enablement is a switch rather than somebody else's code run once per item per plugin inside a layout pass.

### Parameters, the project model, and the lifecycle

- **`ParameterGroup`** — a plugin declares the sections of the Parameters window it owns fields of, and the
  **categories** those fields may be filed under. The host had been deriving its own rail headings by reading
  two files one plugin owns, which is the mirror image of the vocabulary leak: not the host spelling a
  plugin's types, but the host reading a plugin's data to decide its own UI.
- **`com.botmaker.plugin.api.authoring`** — `ProjectModel`, `ActivityModel`, `VariableModel`, `FlowModel`,
  `FlowNodeModel`, `FlowEdgeModel`, `PresetModel`: the shape of a project a plugin may be handed.
- **`StudioPlugin.projectClosing()`** — the open project is closing; release anything held on its behalf.
  Called once per bind, on the plugins that were serving the project being left and **before** their
  classloader is closed, so a plugin can still run its own code. It is not a contribution surface — it
  contributes nothing — and it is the one thing a plugin cannot find out for itself: that the project it
  opened a port, a nested display or a child process for is gone. Anything releasable by garbage collection
  needs no implementation. The instance is reused across projects, so this says *this project is over*, never
  *you are being discarded*.
- **`Runs`, reached through `StudioServices.runs()`** — the open project's bot as a running process: `start`,
  `stop`, `isRunning`, `pid`, and listeners for run state and for telemetry. Host-only for the plainest
  reason on the interface: the host compiled the project, holds its resolved classpath and owns the process.
  **Telemetry crosses as one encoded frame, not a decoded shape** — the format belongs to whichever runtime
  the bot is built on, and that runtime decodes its own wire, exactly as `SlotContext` passes Java source
  rather than a syntax tree. Bytes rather than text because the wire already is bytes and has one definition;
  a text rendering invented for the contract would be owned by neither end.

### Compatibility

- **`com.botmaker.plugin.api.meta.@ReplacedBy`** — the one redirect annotation, and it is the contract's
  rather than the SDK's because it says how *any* library keeps faith with the code that calls it. Its value
  is `fqn`, `fqn#member` or `fqn#<init>`, and **`{}` means "nothing takes my place"** — an explicit statement
  rather than an omission. It also carries `note()` (the author's own sentence, shown verbatim), a
  `behaviourChanged()` flag for the one break a host cannot see by construction, and a parallel `whens()` so a
  member that became **two** is expressible: which candidate a call meant is a property of *that call*.
- `@Retention(CLASS)`, read out of a jar the host never loads, and with no business in a running bot's
  reflection data. (The four palette annotations are `RUNTIME` for the opposite reason.)

### Deliberately absent

- **Any dependency but `javafx-controls`**, at a literal version, at `provided` scope, because a slot editor
  returns a `javafx.scene.Node`. **No BotMaker upstream at all** — which is the only shape in which this
  module can version more slowly than the SDK, and is why it needs neither a flatten nor a `.deps.env`. If a
  BotMaker dependency ever appears here, that is the thing to refuse.
- **No parsing library.** A plugin writes back Java source as text.
- **A panel or view surface.** Out of scope, and recorded as such in `docs/refactor/24-plugin-platform.md`.
- **A scaffold surface.** `com.botmaker.plugin.api.scaffold` existed during development and was deleted
  before this release: a plugin no longer contributes files to a user's project at all. **A project's
  structure belongs to the user, and a plugin contributes methods a user calls.** A file a plugin owns inside
  somebody's source tree is a file its user cannot freely edit, rename or delete, and the ledger, reconciler
  and rename engine that kept such a file owned were all cost paid to work around that.
- **A `SwitchHandler`, or anything else taking a JDT type.** Declined: the contract needs no JDT, and the
  host's AST never becomes plugin surface. A language construct the host would compose on a plugin's behalf
  is a vocabulary, not a capability.

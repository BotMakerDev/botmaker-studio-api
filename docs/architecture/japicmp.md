# japicmp, and why it is legitimate here

`mvn verify` compares this build against `botmaker.japicmp.baseline` and **fails on any binary- or
source-incompatible change**, with no ignore list and no exemption annotation. It catches the trap
`../docs/refactor/25-compatibility.md` lists: adding a component to a public record changes its canonical
constructor descriptor and throws `NoSuchMethodError` in every already-compiled plugin.

The SDK's August japicmp gate was deleted because CI cannot tell an intended break from an accident. Here
the rule is unconditional — only a Studio major release may break a plugin, and that release edits this
block — so there is nothing to distinguish. The baseline is set to the previous tag in every release commit
(`Japicmp.bump`, never backwards).

**The baseline is pinned ahead to `v0.25.0`** (2026-12-26): `SlotContext.enclosingMethodSource()` went. Until that
version is released nothing is compared. Before it, `v0.24.0` (2026-12-21, the last release): `value.Held` and
`builtFrom` went for `builtBy`. Before it, `v0.23.0` (2026-11-30, released):
`PluginPool.parameter()` answers an `Optional` (a pool may fill a type). Before it, `v0.22.0`
(2026-11-29, released): `params.Param`, `Pools`, `Pool` and `Claims` moved to `botmaker-bot-api`
(`com.botmaker.bot.params`, `com.botmaker.bot.pools`) and `Pool.fills` takes `Params.Of`. And `v0.20.0` (2026-11-22,
released):
`Param.visibility`, `Param.EDITOR`, `Param.PUBLIC`, `Param.Visibility` and `Param.Shown.visibility` went. A break is pinned ahead to the next
minor's tag, as was done for `v0.2.0`, `v0.3.0`, `v0.4.0`, `v0.6.0`, `v0.9.0`, `v0.10.0`, `v0.11.0`, `v0.13.0`,
`v0.14.0`, `v0.15.0` and `v0.24.0`. An absent
baseline tag reports and passes. **When a baseline "passes", look at the first line of `target/japicmp/japicmp.diff`**:
`against` followed by nothing means nothing was compared.

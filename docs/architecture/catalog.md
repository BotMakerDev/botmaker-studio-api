# The catalog, and why it is reflection

**The plugin offers the classes, by steps** (2026-12-19, plugin engine phase 4): its `palette(MyPalette.class)`
step's `PaletteSteps` names each offered class (`offer`), and `PaletteCatalog.of(steps)` reads them. The library
offered names no BotMaker type; the palette annotations were deleted. No plugin lists a value type: what an
offered member takes or returns from the same jar (by code source; the JDK's classes have none) is catalogued, not
offered, transitively. **Members are discovered; the few exceptions are named by method reference**: every public
declared method of an offered class is offered unless a step says otherwise, grouped by name, lead shape chosen by
`byDefault` or else fewest parameters, labels from `label`, whole name dropped by `hidden`.

- **It degrades, never throws.** Steps that contradict another (two leads of one name, a label on a hidden
  name) throw when the plugin declares them, and `PluginDeclaration.catalog()` turns that, or a library class the
  host cannot link, into the catalog's one problem; a facade whose members cannot be read (`LinkageError` from an
  optional dependency the host did not resolve) is collected into **`problems()`** and the rest of the catalog
  is built. **No malformed catalog may be the reason a project will not open.**
  `mergedWith` keeps the problems of both sides, and a host logs each plugin's once.
- **Member order is the class file's, not `getDeclaredMethods()`'s.** `SourceOrder` parses the constant pool
  and methods table to recover the author's ordering; every failure path returns an empty list and the
  caller sorts alphabetically. **Reflection promises no order** — where order matters to a human, recover the
  author's; where a thing is addressed by key, sort it.
- **Constructors are not catalogued**: a palette entry inserts a call. `MemberId` keeps `of(Constructor)` for
  a plugin that wants one.

**A project's structure belongs to the user; a plugin contributes methods a user calls.** No surface here
writes files into a user's source tree (the scaffold/seed surface that did was deleted on 2026-08-29), and a
file a plugin ships is copied once, from its template, and is the user's from then on.

# Easy CRUD Add-on — Specification Review

Review of [`SPECIFICATIONS.md`](SPECIFICATIONS.md) against the **actual implementations** of the two
add-ons it composes. Nothing here is based on the sibling specs alone — every API claim was checked
against source.

**Date:** 2026-09-10
**Updated:** 2026-09-14 — [§3](SPECIFICATIONS.md#3-api-design) has been rewritten against the real downstream APIs, so the
invented-API table, the reinvention items **R1**–**R3**, the underspecified items **U1**–**U5** and
the consistency items **C1**–**C6** are all applied and no longer carried here. Decisions **D1**
(separate, required filter object), **D2** (no `ID` type parameter), **D3** (no export in v1) and
**D5** (dynamic delete confirmation, upstream) are folded in, as is **D4** — BackendCore support is
an **optional** integration ([§3.13](SPECIFICATIONS.md#313-backendcore-integration-optional)), not a dependency of the core API. Blocker **B1**
was withdrawn, not solved — it rested on the spec's "fields are never required" line, which was never
a requirement; **B2** is answered by dropping `ID`. **No blockers and no open decisions remain.**

**Reviewed against:**

| Add-on | Path | Version | Vaadin | State |
|---|---|---|---|---|
| Easy Grid | `../EasyGridAddon` | `1.0.1-SNAPSHOT` (1.0.0 released) | 24.10.7 | Mature — 31 classes, row actions, config hierarchy |
| Easy Form | `../EasyFormAddon` | `1.0.0-SNAPSHOT` (unreleased) | 24.10.8 | Early — one class, moving fast |
| Easy CRUD | this repo | `1.0.0-SNAPSHOT` | 24.9.1 | Not started — still the AddonStarter24 skeleton |

**Bottom line:** the specification now names APIs that exist, and every design question is settled.
What is left is release mechanics.

---

## Contents

- [Release constraints](#release-constraints)
- [Repository context](#repository-context-for-whoever-picks-this-up)

---

## Release constraints

**BackendCore gates [§3.13](SPECIFICATIONS.md#313-backendcore-integration-optional) only — not the add-on.** Since BackendCore support is optional and
non-transitive, none of the following blocks building, testing or releasing Easy CRUD; they block
the optional integration being *usable*. Verified against the remote branch tip `9babdd8` on
2026-09-14:

1. **#115 is unmerged.** `BaseFilter` exists only on the `base-filter` branch
   ([PR #115](https://github.com/FlowingCode/backend-core/pull/115), `1.2.0-SNAPSHOT`) and is absent
   from `master`, whose `QueryDao` still has only the `QuerySpec` methods #115 deprecates.
2. **`BaseFilter` does not implement `Serializable`.** [§5](SPECIFICATIONS.md#5-serialization) needs the component graph to
   serialize for session persistence, and `EasyCrud` holds a filter instance as field state — so
   the BackendCore path cannot be shipped as session-safe until this lands.
3. **`QueryDao.filter(BaseFilter)` / `count(BaseFilter)` throw.** Both are `default` methods raising
   `UnsupportedOperationException` on #115, so [§3.13](SPECIFICATIONS.md#313-backendcore-integration-optional)'s base class does not yet work against
   every DAO.

Items 2 and 3 are small and independent of whatever else #115 is waiting on, and worth raising now.

**Vaadin pins diverge and Easy CRUD was the lowest:**

| Add-on | `vaadin.version` |
|---|---|
| Easy Grid | 24.10.7 |
| Easy Form | 24.10.8 |
| **Easy CRUD** | **24.10.8** ← bumped 2026-09-14; `mvn package` green |

Easy CRUD must be ≥ both of its dependencies. Done. The `easy-grid-addon`, `easy-form-addon` and
`backend-core-model` dependencies are still not declared in `pom.xml`.

**Easy Form is on the critical path, but only by being unreleased.** It is `1.0.0-SNAPSHOT`, so
Easy CRUD cannot cut a release until Easy Form does. That is the whole of the dependency: no Easy
Form API change is required for Easy CRUD to be finished.

**Easy Grid needs 1.0.1.** `withConfirmation(ValueProvider<T, String>)`
([EasyGridAddon#18](https://github.com/FlowingCode/EasyGridAddon/issues/18)) has **landed** — it is
in `1.0.1-SNAPSHOT` (`actions/EasyRowAction.java:217`, plus the `(String, ValueProvider)` and
`(ValueProvider, ValueProvider)` overloads at `:230` and `:246`) but not in the released 1.0.0. So
[§3.8](SPECIFICATIONS.md#38-actions)'s per-entity delete message needs Easy Grid 1.0.1 cut. Everything else in the spec
compiles against 1.0.0.

**Upstream gaps in Easy Form** (its own spec documents them; the implementation does not have
them). Re-checked against `EasyForm.java` on 2026-09-14 — Easy Form has moved since this review was
first written, so every line number in the original is stale, but these are all still absent:

- `getSaveButton()` — Easy Form spec §3.5. Only `setSaveButtonVisible(boolean)` exists.
- `getCancelButton()` — Easy Form spec §3.5. Only `setCancelButtonVisible(boolean)` exists.
- `getBean()` — Easy Form spec §3.8 refers to it. Only `getValidBean()` exists, which validates.
- `getBinder()` — documented as public in the original review; it is **gone** from the current
  implementation. Easy CRUD does not need it, but anything relying on it will not compile.

Easy CRUD works around all four. They should still be raised as issues on `EasyFormAddon`.

## Suggested order of work

1. **Declare the dependencies** in `pom.xml`: `easy-grid-addon`, `easy-form-addon`, and
   `backend-core-model` / `backend-core-data` as `<optional>true</optional>`. Nothing compiles
   until this is done. The Vaadin bump is already in.
2. **Start implementing.** Neither the spec nor any open decision is a blocker.
3. **Raise the two `backend-core` issues** in parallel — `BaseFilter implements Serializable`, and
   `QueryDao`'s `BaseFilter` overloads. They gate [§3.13](SPECIFICATIONS.md#313-backendcore-integration-optional), not the add-on.
4. **Raise the Easy Form issues** — the missing accessors.

---

## Repository context for whoever picks this up

The branch `claude/sync-addonstarter24-7fa87e` contains a full re-sync against
[AddonStarter24](https://github.com/FlowingCode/AddonStarter24) that landed immediately before this
review. Background: the original bootstrap commit was taken from a **~Nov 2023 snapshot** of the
starter (`8d37921` / `37107f5`), not from its HEAD, leaving this repo roughly two years and 40+
upstream commits behind. Notably the pom still pointed publishing at the shut-down
`s01.oss.sonatype.org` OSSRH endpoint.

After the sync the tree is byte-identical to AddonStarter24 HEAD (`dbcac0a`) modulo the Easy CRUD
identity, except for: `SPECIFICATIONS.md` and this file (local), two extra `.gitignore` lines
(`.vaadin`, `.DS_Store`), and the starter-only `adapt-addon-starter` skill which was deliberately
not copied.

Verified green at the time of writing: `mvn package` on the default profile and on `-Pv25`,
`mvn package -Pdirectory,demo-jar` (all four jars), and `mvn license:check-file-header`.

Two judgment calls in that sync worth a second opinion:

- README badge slugs now follow the convention in the starter's own `adapt-addon-starter` skill —
  Vaadin Directory slug keeps the dash (`easy-crud-add-on`) and the Jenkins job is repo-stem +
  `-addon` (`EasyCRUD-addon`). Both differed from what the original bootstrap wrote. If a Jenkins
  job already exists under a different name, fix line 3 of `README.md`.
- Two machine-local files that had been committed were removed: an empty `.!86231!.DS_Store` and
  `.vaadin/copilot/vaadin-copilot.properties` (which contained a localhost port and UUID from an
  Eclipse session).

Still placeholder, unrelated to the sync and unrelated to this review: `README.md:9` still reads
*"This is a template project for building new Vaadin 24 add-ons"*, the Features and Getting-started
sections are empty, and `EasyCrudAddon` is still the starter's `paper-input` stub.
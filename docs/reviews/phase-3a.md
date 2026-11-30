# Phase-3a review — classic Home + Libraries (reviewer seat: IQ3_XXS)

**Verdict: PASS.** Range reviewed: fb2ccc6..0ebf3df (2 features + 2 fix-forwards + notes).

## Verification
- 5090 pulled to 0ebf3df; APK regenerated 03:21 (170,748,990 B) — build claim verified on the build box, not from the report.
- Diff since 31aa7cb confined to ui-classic + notes, with ONE exception: the stray `shared/src/jvmTest/resources/earlier-release/v25/plezy_downloads.db-shm` got committed despite instruction — reviewer untracked it (this commit). It is test-run litter in every future build: implementers must never stage it.
- Notes placeholders `a?`/`9?` corrected by reviewer to `811d241`/`fd54040`.

## Code review (read in full)
- `ClassicHome.kt`: store-driven (`app.home(route)` with RouteContent fallback when null), keyed lazy items + contentType, skeleton shelves, Error/Empty via load state, toast acknowledged through the store. Zero new primitives; ClassicHubRow shared with Libraries. Fidelity notes in KDoc cite the 2.26 source honestly (hero carousel deviation documented in-file, not hidden).
- `ClassicLibraries.kt`: correct paging pattern (visibleRange via snapshotFlow + ensureIndexLoaded) matching 3.0's own browse usage; folder-tree EMPTY branch handled.

## Rulings
1. Hero carousel: accepted deviation (CW-as-top-shelf = 2.26 hero-off). Product may re-add later; not in current scope.
2. Libraries detail bits (filter/sort chips, alphabet bar, in-header search, shuffle, folder Play/Shuffle) move to the P3b tail as flagged — P3b itself splits for agent-budget reasons: **P3b = Explore + Search + Downloads**, **P3c = LiveTV chrome + Libraries details**, **P3d = player**. Same green-gate + revert-if-stuck rule each.
3. Stray-file rule restated for P3b prompt.

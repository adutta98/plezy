# Phase-3c review — classic Live TV + Libraries details (reviewer seat: IQ3_XXS)

**Verdict: PASS.** Range: aceb8ff..d3f27da (2 features + 3 fix-forwards + notes).

## Verification
- Remote HEAD d3f27da; 5090 pulled same, APK rebuilt 03:49 local, junit XML: ClassicTabsTest tests=10 failures=0 errors=0 at 08:49Z — verified from artifacts.
- `git diff aceb8ff..d3f27da --name-only` outside ui-classic/docs: empty. +1530/−47 across 6 files, all under ui-classic. Zero shared/ changes; db-shm correctly left unstaged.
- No TODO/FIXME stubs added in the diff.

## Process note (for the pair)
P3c needed two runs: first pass wrote the LiveTV trio without wiring/compiling (third consecutive budget overrun on a first pass). Finisher pattern with banked recon worked cleanly. For P3d (player, largest surface): implementer should scope P3d1 = minimal green classic player FIRST, polish second.

## Rulings
1. Accepted deviations: `PagedItemsGrid` internal → ClassicItemsGrid replicates 3.0's screenGeometry formula (no AlphaJumper easing — polish ticket); filter editor flattened to one PlezySheet; LiveTV kept prior-run design with compile fixes only.
2. All 7 classic bar destinations now render classic. P3d is the last major phase; companion-remote remains P4/GAP.
3. P3d constraint: ui-compose `PlayerScreen` is public (PlayerScreen.kt:168). Implement the 2.26-style chrome over the 3.0 player stores; if the video surface plumbing is not reusable outside `PlayerScreen` without touching ui-compose, committing the fallback (classic shell routes straight to 3.0 `PlayerScreen`) is ACCEPTED for P3d1 with the classic chrome as P3d2 — never leave the branch red.

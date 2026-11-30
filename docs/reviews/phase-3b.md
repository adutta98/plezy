# Phase-3b review — classic Explore, Search, Downloads (reviewer seat: IQ3_XXS)

**Verdict: PASS.** Range: 8982f9a..7c43a92 (2 features + 4 fix-forwards + notes).

## Verification
- Remote and 5090 both at 7c43a92; APK regenerated 03:35 local; junit XML on the build box: ClassicTabsTest tests=10 failures=0 errors=0 at 08:35Z — build/test claims verified from artifacts, not the report.
- `git diff a0fe178..HEAD --name-only` outside ui-classic/docs: empty. shared/ and ui-compose remain untouched; API map held, only imports needed fixing.
- db-shm litter correctly left unstaged this time (standing rule obeyed).

## Code review
- `ClassicDownloads.kt` (360 lines): store-driven throughout (`app.downloadsStore()`, `store.options[tab]`, `perform`/`performFolder` with ItemMenu entries marked destructive appropriately, filter reset wired). Reuses 3.0's public DownloadTreeView for Manage instead of duplicating — good restraint.
- Fix-forwards are trivial import/typing corrections, no assertion or behavior weakening.

## Rulings
1. Accepted deviations: always-grid Downloads, flat filter dropdown (library-exclusion unreachable in classic until MenuChoice gains children — log as polish, not blocker), private classicDownloadedScreen copy (ui-compose internals).
2. P3c scope: LiveTV chrome (guide/table per mapping) + the Libraries deferred bits (filter/sort chips, alphabet bar, in-header search, shuffle, folder Play/Shuffle menu). Player remains P3d.
3. Five of seven destinations now render classic; P3c makes the bar fully classic except player.

# Phase-2 review — P2 skeleton (reviewer seat: IQ3_XXS)

**Verdict: PASS. P3 greenlit.** Range reviewed: 941a561..24766cf (feature + 5 fix commits + notes).

## Independent verification
- 5090 build box at a4c98bf with `app-android-debug.apk` (167,640,389 B) freshly produced 03:12 — build claim verified externally, not just reported.
- Stray `plezy_downloads.db-shm` confirmed never committed.
- Feature commit is 561 insertions across 15 files; shared/ diff is additive-only (UiMode enum, uiMode setting, AppearancePage row, i18n) as ruled in phase-1.

## Fix-commit review
- `highlighted()` signature change (tabs→destinations) is consistent across ClassicTabs/ClassicShell/tests; test edits move call sites to the real signature without weakening any assertion (HOME-presence assertion preserved).
- `withHostTest {}`, lint-plugin `apply()`, `NavEntry` wrapper: all match ui-compose precedent in this repo; documented in p2-implementation-notes.md — good institutional memory.
- `uiModeRead` anti-flash flag + `product != null` gating of the choice locals: sensible; dev launches keep 3.0 chrome.

## P3 rulings
1. Classic screens replace `RouteContent` delegation only for the six top-level destinations + their classic list/detail chrome per the mapping doc; deeper routes may keep 3.0 screens until their row is scheduled.
2. One screen per commit, `:app-android:packageDebug` green after each; if budget runs out mid-screen, revert to last green commit rather than leave red.
3. Reuse the `ui/components` entries named in the mapping doc's component table; no new primitive unless the doc lists none for that role.
4. P3a = Home + Libraries; P3b = Explore + Search + Downloads + LiveTV; P3c = player chrome. Do not cross these boundaries.

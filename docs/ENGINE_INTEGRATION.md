# LANG CLIENT — Engine Integration Notes (Stage 10)

- Target ABI: `arm64-v8a` (verified from device audit).
- Staging archive: `~/lc_stage/ro.alyn_sampmobile.game.zip` (SHA-256 verified in Stage 8).
- Rule: Do not overwrite existing working `.so` libraries or game assets until ABI and symbol compatibility are tested.
- Build path: Termux has no local Android SDK/NDK/build-tools; use GitHub Actions (`LANG-CLIENT-NEXT` or synced workflow) to compile `assembleDebug` and inspect `app-debug.apk` metadata.

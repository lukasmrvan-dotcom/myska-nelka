# Myška Nelka – notes for Claude

Kids' English vocabulary app (Slovak UI). Owner talks in Slovak; answer in Slovak.

## Layout
- `docs/index.html` – the whole app UI (single self-contained file). Served by GitHub Pages at
  https://lukasmrvan-dotcom.github.io/myska-nelka/index.html. The Android app downloads it on start
  (and on resume, max every 10 min) and shows it once the child is back on the home screen.
- `android/` – native shell (package `sk.firstfriends.app`, kept for install continuity).
  `MainActivity.java` exposes the `AndroidApp` JS bridge: speak(text, acc, rate), load(), save(json),
  applyUpdate(), justUpdated(), nativeVersion().

## Content updates (no reinstall)
1. Edit `docs/index.html`.
2. **Increment** `<meta name="ff2-version" content="N">` – the app only takes a higher version.
3. If the page needs a newer bridge, raise `ff2-min-native` (old apps then ignore the update).
4. Commit + push to `main`; Pages redeploys in ~1 min.
Keep `appBack()`, `appUpdateReady()` and the `AndroidApp` bridge calls working – the native shell relies on them.

## Native changes (need a new APK + reinstall)
Icon, app name, bridge/Java changes: bump `versionCode`/`versionName` in `android/app/AndroidManifest.xml`
and `NATIVE_VERSION` in `MainActivity.java`, then `android/build.sh`.
Build tools: `apt-get install aapt zipalign apksigner dalvik-exchange android-sdk-platform-23`
(dl.google.com is not reachable from the cloud environment).
The signing key `release.keystore` is NOT in the repo – the owner keeps it in the project backup zip;
ask them to upload it. Never commit it.

## Device approvals
`docs/index.html` gates the app until the device is approved (`AUTH_API`, `gate()`, `authorized()`).
Backend: the owner's own Google Apps Script web app (script + Sheet live in the owner's Google account;
the approval secret is only in that script, never in this repo). API: `?action=request&id=&name=`,
`?action=status&id=` → `{status: "čaká"|"schválené"|"zamietnuté"|"none"}`. Owner approves via e-mail links.
Devices with progress from before the gate (`S.legacy`) stay unlocked and register as "Pôvodné zariadenie".
script.google.com is not reachable from the cloud environment – test against a mocked route.

## Parked: Google Play
Publishing to Google Play is postponed by the owner. The full plan (fee, 12 testers/14 days, AAB,
targetSdk, privacy policy, Families policy) is in `GOOGLE-PLAY.md` – don't redo the research, start from it.

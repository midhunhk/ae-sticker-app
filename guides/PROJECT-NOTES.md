# ae-sticker-app — Project Notes

A short reference for picking up work on this app. Why the work is done and the phases are in
[MODERNIZATION-PLAN.md](MODERNIZATION-PLAN.md); this page is the *how* and the gotchas.
Last updated 2026-12-08.

## Status

| Phase | Version | State |
|---|---|---|
| 1. Remove ads, edge-to-edge, review fix | 1.12.0 | **Live on Play.** PR #29 merged. |
| 2. Kotlin, AGP 9 build, tests, CI | 1.13.0 | PR #31 merged; not yet released on Play. |
| 3. Content: more and animated packs | 2.0.0 | Not started. Depends on how much new art is possible. |
| 4. Compose UI, Coil, minSdk decision | 2.x | Not started. |
| 5. Optional tip jar / premium packs | – | Not started. |

Before releasing 1.13.0: check edge-to-edge on an Android 15/16 device (only checked on API 33).

## Layout of the code

All Kotlin, in `app/src/main/java/com/ae/apps/stickerapp/`:

| File | Role |
|---|---|
| `StickerContentProvider` | Serves packs to WhatsApp. **Its contract must not change** (see below). |
| `ContentFileParser` | Reads `assets/contents.json` (kotlinx.serialization JSON tree, no compiler plugin). Rejects unknown top-level and sticker fields; ignores unknown pack fields. |
| `StickerPackValidator` | WhatsApp's rules: 3–30 stickers, 512×512 WebP ≤ 100 KB, static only, tray 24–512 px ≤ 50 KB, ≤ 3 emojis. Pure Kotlin. |
| `ImageInfo` | Reads width/height/animated from WebP (VP8X, VP8L, VP8) and PNG headers, no decoding. |
| `StickerPackRepository` | Loads packs from assets once and caches them; whitelist check. One instance: `StickerApp.repository`. Validates on debug builds only. |
| `StickerApp` | Application: Fresco, night mode, analytics app start, review launch counter. |
| `BaseActivity` | Edge-to-edge insets for every screen, *Add to WhatsApp* (Activity Result API), WhatsApp intent extras. |
| `StickerPackViewModels.kt` | `ScreenState`, list and details ViewModels; screens call `refresh()` in `onResume`. |
| `EntryActivity` → `StickerPackListActivity` → `StickerPackDetailsActivity` → `StickerPackInfoActivity` | Screens pass the pack **identifier** (`EXTRA_STICKER_PACK_ID`), never the pack. |

Packs live in `app/src/main/assets/<identifier>/` and are listed in `contents.json`.

## WhatsApp contract (do not change)

Changing any of these breaks packs that users already added:
- Provider authority `com.ae.apps.stickerapp.stickercontentprovider` and the `com.whatsapp.sticker.READ` read permission.
- Provider paths `metadata`, `metadata/*`, `stickers/*`, `stickers_asset/<id>/<file>`, their MIME types, and the cursor column names.
- `com.whatsapp.intent.action.ENABLE_STICKER_PACK` and its extras `sticker_pack_id`, `sticker_pack_authority`, `sticker_pack_name`; WhatsApp answers with `validation_error` on rejection.
- Pack identifiers. Bump `image_data_version` when a pack's images change so WhatsApp re-fetches them.

`StickerContentProviderTest` (instrumented) checks the paths, columns and MIME types.

## Build and test

```
./gradlew testDevDebugUnitTest          # 25 JVM tests, incl. StickerAssetsTest on the real packs
./gradlew connectedDevDebugAndroidTest  # 6 provider tests, needs a device/emulator (not in CI)
./gradlew lintDevDebug                  # fails on new errors; old ones are in app/lint-baseline.xml
./gradlew bundleProdRelease             # Play release; needs app/google-services.json
python update_versions.py --minor       # bumps versionCode/versionName and strings.xml app_version
```

- Versions of everything: `gradle/libs.versions.toml`. AGP, Gradle and Kotlin follow lib-aeapps.
- AGP 9 runs with its defaults (built-in Kotlin, new DSL). Do **not** add the AGP upgrade
  assistant's compatibility flags (`android.builtInKotlin=false`, `android.newDsl=false`, …) to
  `gradle.properties`: with `builtInKotlin=false` the Kotlin sources are not compiled.
- Flavors: `dev` uses the committed `app/src/dev/google-services.json` (CI builds it); `prod` uses
  the git-ignored `app/google-services.json`.
- CI: `.github/workflows/ci.yml` runs unit tests, lint, `assembleDevDebug`, `bundleDevRelease`.
- The `app_version` string duplicates `versionName`; `update_versions.py` keeps them in step.

## Gotchas found along the way

- **Play advertising ID declaration.** The manifest removes `com.google.android.gms.permission.AD_ID`
  (Firebase would merge it in). Play Console → App content → Advertising ID must stay **No**, and
  Data safety must not list advertising. Don't add the permission back.
- **Squash merges.** `main` gets PRs as squash commits, so a branch started from an unmerged
  branch conflicts with `main` on every file it touched again. Branch new work from `main` after
  the previous PR merges, or expect to resolve those conflicts in favor of the newer branch.
- **Windows `gradlew clean`** can fail with "Unable to delete directory app/build" while Android
  Studio or a daemon holds files; build without `clean`, or close the holder.
- **Testing the provider from adb** is not possible: `adb shell content query` lacks
  `com.whatsapp.sticker.READ`, and `run-as` lacks `ACCESS_CONTENT_PROVIDERS_EXTERNALLY`. Use the
  instrumented test, which runs in the app's process.
- **Testing a minified build on a device:** `assembleDevRelease`, then sign
  `app-dev-release-unsigned.apk` with `apksigner` and `~/.android/debug.keystore` (password `android`).
- **Emulator:** AVD `Medium_Phone_API_33`. Edge-to-edge is enabled on all versions, so API 33
  exercises the inset code, but Android 15+ behavior still needs a real check.
- **List preview spacing** depends on the row width; the activity measures it and passes it to
  `StickerPackListAdapter.setPreviewRow(count, width)`. Reading `measuredWidth` during bind gave
  tight spacing because rows are bound before they are measured.
- **`ContentResolver.openAssetFileDescriptor`** returns `null` (no exception) when the provider
  refuses a file.
- `update_versions.py` prints emoji; it reconfigures stdout to UTF-8 for the Windows console.

## Open items

- `assets/7/05.webp` (Holidays) ships but is not in `contents.json`: list it or delete it.
- Animated packs (issue #11) need code first: the validator rejects animated stickers, and the parser and
  provider need WhatsApp's `animated_sticker_pack` field. `accessibility_text` needs parser support too.
- The info screen's tray icon is tinted by `app:drawableTint` in `activity_sticker_pack_info.xml`
  (it shows as a cyan silhouette). The attribute predates the Kotlin rewrite; not compared on device.
- `SimpleDraweeView` is deprecated in Fresco 3.6; Phase 4 replaces Fresco with Coil.
- Decisions waiting on the owner: how much new artwork is possible (sizes Phase 3), `minSdk`
  (23 today; 28 simplifies animated WebP), keep Firebase Analytics or drop it, monetization.

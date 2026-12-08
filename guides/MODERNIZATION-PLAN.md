# ae-sticker-app — Analysis and Modernization Plan

Status: **Phase 1 live (1.12.0), Phase 2 merged (PR #31, 1.13.0 not yet released)** · Written 2026-12-08 · Baseline: `ae-sticker-app` at `842982e` (1.11.2, versionCode 27)

This page reviews the WhatsApp sticker app (`com.ae.apps.stickerapp`) after the AdMob
*"More ads or paid promotional material than publisher-content"* complaints. It covers why
the complaints keep coming back, what is outdated in the codebase, and a phased plan to make
the app worth installing again. Like lib-aeapps' [RELEASE-PLAN-v6.md](https://github.com/midhunhk/lib-aeapps/blob/main/guides/RELEASE-PLAN-v6.md), items are graded
**A** (must have), **B** (should have) and **C** (nice to have). Nothing in either repository was
changed while producing this page.

---

## 1. Summary

The app is a lightly customised copy of the 2018 WhatsApp sample
([WhatsApp/stickers](https://github.com/WhatsApp/stickers/tree/main/Android)). Dependencies have
been bumped regularly, but the code and the content have not moved since 2020:

- **Very little content.** 6 packs, 37 stickers, ~450 KB of assets. One pack (Mythical Creatures)
  sits at WhatsApp's minimum of 3 stickers. No animated packs, nothing new since the 2018 Holidays pack.
- **Ads were never fully removed.** 1.11.2 says *"Disable All Ads"*, but the sticker preview dialog
  still loads a banner (details below). That is very likely the screen AdMob keeps flagging.
- **2018-era Android.** All Java, `AsyncTask`, `startActivityForResult`, `onBackPressed`, an
  `Intent`-parcelled data model, Fresco, multidex, Jetifier, a Groovy build with a custom
  `-Pbuild=dev` variant filter.
- **Unverified on current Android.** `targetSdk 36` forces edge-to-edge, but no layout handles
  window insets.

The policy problem is a ratio: the app shows a handful of small images and then ads. Moving the ads
around will not fix that. **Fix it by removing ads for good and adding content.** If revenue
matters, use an optional tip or premium packs through Play Billing (lib-aeapps already has a
`billing-client` module) rather than AdMob.

---

## 2. Why AdMob keeps flagging the app

### 2.1 An ad is still served (A)

`StickerPreviewAdapter` initializes the Mobile Ads SDK in its constructor, and every tap on a sticker
opens `sticker_dialog.xml`, which contains a 320×50 `AdView` that gets loaded:

```java
// StickerPreviewAdapter.java (constructor)
MobileAds.initialize(context, initializationStatus -> { });
...
// onBindViewHolder -> click listener
AdView mAdView = dialogView.findViewById(R.id.adView);
...
mAdView.loadAd(new AdRequest.Builder().build());
```

From a reviewer's point of view, this dialog is the worst screen in the app: **one sticker image
plus a banner the same size, next to a close button.** It is "more ads than content" by
definition, and the closeness to the close button also invites accidental clicks.

Commits #19–#28 removed the banners from the list and details screens, which explains why each
disable fixed nothing.

### 2.2 Thin content overall

Even with banners only on the list and details screens, a 3–10 sticker pack is a small amount of
publisher content per ad. Review teams judge the whole app, so more packs and bigger packs are
what changes that outcome.

### 2.3 Other ad-related gaps (only matters if ads come back)

- No **UMP consent** flow (User Messaging Platform). AdMob requires it for EEA/UK/CH traffic.
- `checkRelease` only guards two of the four ad unit IDs, and real IDs are swapped into
  `admob.xml` by hand before release (`admob_ids.txt` is git-ignored), which is easy to get wrong.
- `AdResources` / `AdLoadedCallback` / interstitial code is kept "for reference" behind
  `interstitialAdsEnabled = false`.

### 2.4 Recommendation

| Option | Effort | Policy risk | Revenue |
|---|---|---|---|
| **Remove AdMob entirely** (recommended) | Low | None | None |
| Tip jar / "Supporter" one-time purchase via `billing-client` | Medium | None | Small, opt-in |
| Premium sticker packs (in-app products) | Medium–High | None | Depends on art output |
| Bring back one adaptive banner on the pack list only, with UMP | Medium | Medium. Only after content grows | Small |

Removing the SDK also simplifies the **Play Data safety** form and the privacy policy, removes
the `AD_ID` permission that `play-services-ads` merges in, and cuts APK size.

---

## 3. Codebase findings

### 3.1 Bugs and correctness

| # | Finding | Grade |
|---|---|---|
| 1 | Preview dialog still loads a banner ad (§2.1). | A |
| 2 | `AppReview.launchReviewFlow()` throws `IllegalStateException` if `init()` never ran. `init()` runs only in `StickerPackListActivity`, so a build with **one** pack (Entry → Details directly) crashes on launch. | B |
| 3 | `launchReviewFlow()` can pass a `null` `ReviewInfo` because `requestReviewFlow()` is async and may not have finished yet. It also increments `timesPrompted` on every details visit, even when no prompt is shown. | B |
| 4 | `targetSdk 36` forces edge-to-edge. No `WindowInsets` / `fitsSystemWindows` handling, so toolbars and the *Add to WhatsApp* button may sit under the system bars on Android 15+. Check on a device. | A |
| 5 | Unit tests use JUnit Jupiter 6, but `app/build.gradle` does not call `useJUnitPlatform()`, so `AnalyticsTest` probably **never runs**. | B |
| 6 | `lint { abortOnError false }` hides real issues. | B |
| 7 | `WhitelistCheck.isWhitelisted` returns `consumer && smb`. That is correct per the sample, but the UI shows only one "added" state. With both WhatsApp apps installed, the user can't tell which one is missing the pack. | C |
| 8 | `tasks.configureEach { println(task.name) }` prints every task on every build and slows configuration. | C |
| 9 | `StickerPackValidator` used `ONE_KIBIBYTE = 8 * 1024` (from the WhatsApp sample), so its limits were 800 KB per sticker and 400 KB per tray icon instead of 100 KB and 50 KB. Fixed in Phase 2. | B |
| 10 | Fresco was initialized in `EntryActivity` only, so a screen restored after Android stopped the app could start without it. Fixed in Phase 2 (`StickerApp`). | B |

### 3.2 Outdated APIs

| Today | Replace with |
|---|---|
| `AsyncTask` (deprecated since API 30) in 3 places | `ViewModel` + coroutines / `Flow` |
| `startActivityForResult` / `onActivityResult` | Activity Result API (`registerForActivityResult`) |
| `onBackPressed()` in `onSupportNavigateUp` | `OnBackPressedDispatcher`, predictive back |
| `getParcelableExtra` / passing the whole pack list through `Intent`s | A `StickerRepository` singleton; pass only the pack id |
| Manual `Parcelable` models | Kotlin `data class` (+ `@Parcelize` only if still needed) |
| `ContentFileParser` (hand-written `JsonReader`) | `kotlinx.serialization` |
| Fresco 3.6 (native libs, `.so` excludes, `Fresco.initialize` in an Activity) | Coil 3. Static WebP decodes natively. Animated WebP needs `AnimatedImageDecoder` (API 28+), or keep Fresco only for animated packs. |
| `multiDexEnabled` + `androidx.multidex` | Remove (not needed with minSdk ≥ 21) |
| `android.enableJetifier=true`, `nonTransitiveRClass=false`, `nonFinalResIds=false` | Remove Jetifier, set both to `true` |
| `com.google.firebase:firebase-core` (deprecated) | Remove Firebase, or `firebase-analytics` via the BoM |
| `com.google.android.play:app-update` | Remove: it is still a dependency but unused since #20 |
| Downloadable `open_sans` font + `preloaded_fonts` | Bundle the font or use the Material 3 type scale |

### 3.3 Build and project setup

- **Groovy DSL, no version catalog.** lib-aeapps already uses Kotlin DSL, `libs.versions.toml` and
  convention plugins. Use the same layout so dependency bumps happen in one place.
- **Kotlin plugin 1.9.0 applied, but there is no Kotlin code.** Move to the Kotlin version
  lib-aeapps uses (2.x) once the code is migrated.
- **Gradle 8.14.3 / AGP 8.13.** Move to the versions lib-aeapps uses.
- **`dev` build type + `-Pbuild=dev` variant filter.** Builds fail without the property, and the
  setup is hard to understand. Replace it with a `dev` *product flavor* (own
  `google-services.json` if Firebase stays) or drop it.
- **Release outputs.** The APK rename and `app/release/` suggest APK-based releases. Play needs an
  **AAB**. Keep baseline profiles, but generate them with the Baseline Profile Gradle plugin.
- **`app/src/dev/google-services.json` is tracked in git** (since 2019), although `.gitignore`
  lists it. Firebase client keys are not secrets. Since Phase 2 CI builds the `dev` flavor with
  this file, so it stays committed on purpose.
- **No CI.** Add a GitHub Actions workflow like lib-aeapps: build, lint, unit tests, and
  sticker-pack validation (§4.2) on every PR.
- `.aistudio/instructions.md` says *"The app displays ads"*. Update it with the code.

### 3.4 What is fine and should stay

- `StickerContentProvider` contract, `contents.json` format, and the
  `com.whatsapp.intent.action.ENABLE_STICKER_PACK` intent. These are WhatsApp's interface.
  **Do not change the authority, pack identifiers or the extras' key names**, or installed packs
  will break for existing users.
- `StickerPackValidator`: keep it, and run it at build time (§4.2) as well as at runtime.
- `allowBackup="false"`, `minifyEnabled` + `shrinkResources` on release.

---

## 4. Content: the actual fix

### 4.1 Targets

WhatsApp limits per pack: **3–30 stickers**, 512×512 WebP, ≤100 KB static / ≤500 KB animated,
96×96 tray icon ≤50 KB, 1–3 emojis per sticker, and animated and static stickers can't be
mixed in one pack.

| Goal | Today | Target for 2.0 |
|---|---|---|
| Packs | 6 | 10–12 |
| Stickers per pack | 3–10 | 15–30 (fill all existing packs to ≥12) |
| Animated packs | 0 | 1–2 |
| Accessibility text per sticker | none | every sticker (`accessibility_text`, newer sample format) |
| Pack descriptions / artist notes | none | short description shown in details |

Source art lives in [midhunhk/artwork/Stickers](https://github.com/midhunhk/artwork/tree/master/Stickers/).
Bump `image_data_version` in `contents.json` when a pack's images change so WhatsApp re-fetches them.

### 4.2 Content tooling (B)

- A Gradle task (or a unit test) that runs `StickerPackValidator` rules against `assets/` and fails
  the build on bad size, dimensions, count, emoji or tray-icon problems. Problems then show up in CI
  instead of at the user's "Add to WhatsApp" tap.
- A small script that converts PNG source art to 512×512 WebP within the size budget
  (`cwebp` / `img2webp`), next to the existing `update_versions.py`.

### 4.3 Remote packs (C)

All packs ship inside the APK, so new art requires a release. Options, from simplest:
1. Keep packs in the APK and release often (fine at this scale).
2. **Play Asset Delivery** (on-demand asset packs) for seasonal or large animated packs.
3. Download packs from GitHub Pages into `filesDir` and serve them through the content provider.
   This is the most flexible but needs integrity checks and an offline story. Only worth it if
   packs are added monthly.

---

## 5. UX modernization

Target: a single-activity **Jetpack Compose + Material 3** app with dynamic color, dark mode
(already supported via the theme), and edge-to-edge.

- **Home**: grid of pack cards (tray icon, name, count, "Added" / "New" / "Animated" chips)
  instead of the list with preview rows that is recalculated in a `GlobalLayoutListener`.
- **Pack details**: large sticker grid, pack description, *Add to WhatsApp* button that reflects
  consumer and business WhatsApp state separately. Tap a sticker for an ad-free full-size
  preview with its emoji tags.
- **Search / filter** by pack name and emoji tag.
- **"What's new"** badge driven by `image_data_version` or a `since` field.
- **WhatsApp not installed**: a clear empty state with a Play Store link instead of a toast.
- **About screen**: version, privacy policy, source code link, artwork credits, optional
  "Support the developer" (billing).
- **In-app review**: ask after the user has successfully added a pack (meaningful action), not on
  every details visit.
- Accessibility: content descriptions from `accessibility_text`, 48 dp touch targets, TalkBack pass.
- Per-app language support (`locales_config`) if strings get translated.

---

## 6. Reuse from lib-aeapps

| Need | Module |
|---|---|
| Tip jar / premium packs | `billing-client` (Play Billing 9.x) |
| Shared Gradle setup, version catalog, ktlint/lint config | `build-logic` convention plugins (consume or copy) |
| Common helpers (intents, Play Store link, etc.) | `utilities`, `core`: check what applies after the 6.0 split |

Adding the sticker app to the lib-aeapps README "Implementations" list makes sense once it
depends on a module.

---

## 7. Phased plan

Each phase ends in a releasable build.

### Phase 1: Stop the policy bleeding (1.12.0) · A

Code work is done on the `sticker-2027` branch. Items marked *(you)* happen outside the repository.

1. ✅ Delete `play-services-ads`, all `AdView`s, `admob.xml`, `ads/` package, `checkRelease`, the
   `APPLICATION_ID` meta-data. The `AD_ID` permission that Firebase merges in is removed with
   `tools:node="remove"`; the merged release manifest has no ads entries left.
2. *(you)* Unlink the app in AdMob (or set the ad units to inactive) and reply to the policy notice
   once the release is live.
3. ✅ Fix the `AppReview` crash/null paths (§3.1 #2–3).
4. ✅ Edge-to-edge on all versions, handled once in `BaseActivity.onContentChanged()`. Checked on
   an API 33 emulator; still to check on an Android 15/16 device.
5. ✅ Remove `app-update`, multidex, Jetifier. Enable `useJUnitPlatform()`. The one unit test then
   ran for the first time and failed; it now mocks Firebase and passes.
   The Kotlin plugin moved from 1.9.0 to 2.4.21 (as in lib-aeapps), because 1.9.0 cannot build
   with JDK 21.
6. *(you)* Update Play **Data safety**, the privacy policy page and the store listing ("No ads").
7. ✅ `bundleRelease` builds an AAB. *(you)* Sign and upload it.

### Phase 2: Build and code modernization (1.13.0) · B

Done in code on `dev/phase2-modernization`, which branches from Phase 1's `sticker-2027`.

1. ✅ Kotlin DSL + version catalog (`gradle/libs.versions.toml`); Gradle 9.6.0, AGP 9.5.2 and
   Kotlin 2.4.21 as in lib-aeapps, with AGP's built-in Kotlin. `compileSdk` 37; `targetSdk` (36)
   and `minSdk` (23) unchanged. `dev`/`prod` flavors replace the `-Pbuild=dev` variant filter;
   Play releases are `bundleProdRelease`. `abortOnError true` with `app/lint-baseline.xml`
   (82 existing issues). Non-transitive R classes, configuration cache.
2. ✅ All code converted to Kotlin. `StickerPackRepository` (one per app, in `StickerApp`) loads
   and caches packs; list and details screens use `ViewModel`s with coroutines and `StateFlow`.
   No `AsyncTask` left. ViewBinding replaces `findViewById`. Parsing uses kotlinx.serialization's
   JSON tree, so no compiler plugin is needed.
3. ✅ Activity Result API for *Add to WhatsApp* (one copy in `BaseActivity` instead of two),
   back dispatcher, and screens pass a pack identifier instead of `Parcelable` packs.
4. ✅ 25 JVM unit tests: parser, validator, a WebP/PNG header reader, and `StickerAssetsTest`,
   which checks every real pack against WhatsApp's rules on every build. 6 instrumented tests
   check the content provider contract (`connectedDevDebugAndroidTest`; not run in CI, which has
   no emulator). GitHub Actions CI runs unit tests, lint and the `dev` builds.
5. ✅ Firebase kept and moved to `firebase-analytics` through the BoM. `logAppStart` and the review
   launch counter now run once per app start (`StickerApp`) instead of per list screen. New events
   such as `pack_added` are left for Phase 4, with the new UI.

### Phase 3: Content (2.0.0) · A for the policy goal

1. Grow existing packs to ≥12 stickers. Add 4–6 new packs, including at least one animated pack.
   Animated packs need code first: `StickerPackValidator` rejects animated stickers, and the
   provider and parser need WhatsApp's `animated_sticker_pack` field. Tracked in issue #11; the
   reverted `origin/animated` branch (PR #12, 2022 Java) is a reference, not something to merge.
2. Add `accessibility_text` and pack descriptions. Bump `image_data_version` where art changed.
   `ContentFileParser` rejects unknown sticker fields, so new fields need parser support first.
3. `assets/7/05.webp` (Holidays) is in the APK but not listed in `contents.json`: list it or delete it.
4. New store screenshots and feature graphic.

### Phase 4: Compose UI (2.x) · B

1. Compose + Material 3 single activity (home grid, details, preview sheet, about).
2. Image loading via Coil 3 (or Fresco kept only for animated packs if minSdk stays < 28).
3. Search/filter, "New" badges, better WhatsApp-not-installed state.
4. Raise `minSdk` (26 or 28). Check the Play Console device catalog for how many current
   installs that would drop.

### Phase 5: Optional monetization and delivery · C

1. "Support the developer" one-time purchase via `billing-client`, no features locked.
2. Premium seasonal packs as in-app products, if art output supports it.
3. Play Asset Delivery for large animated packs.

---

## 8. Open questions

1. Is any revenue needed from this app, or is ad-free + optional tip enough?
2. How much new artwork can realistically be produced for Phase 3? This decides whether 2.0 is
   viable or the app should be kept in maintenance mode.
3. Keep Firebase Analytics at all? It currently logs only `app_start` and `view_item`.
4. Acceptable `minSdk`? 23 today. Raising to 28 simplifies animated WebP and image loading.

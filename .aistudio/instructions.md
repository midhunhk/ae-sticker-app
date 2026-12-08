# ae-sticker-app Project Instructions

This document provides guidance for the AI assistant working on the `ae-sticker-app` project.

## Project Overview

- **Project Name:** ae-sticker-app
- **Package Name:** com.ae.apps.stickerapp
- **Description:** This is a sticker pack application for WhatsApp. The main functionality is to allow users to browse and install sticker packs.

## Key Components

All code is Kotlin, in `app/src/main/java/com/ae/apps/stickerapp`.

- **Sticker Packs:** Defined in `app/src/main/assets/contents.json`, with one asset folder per pack identifier.
- **WhatsApp interface:** `StickerContentProvider` serves packs to WhatsApp. Its authority, paths, column names and the `ENABLE_STICKER_PACK` intent extras in `BaseActivity` must not change: packs users already added would break.
- **Data:** `ContentFileParser` reads contents.json, `StickerPackValidator` checks WhatsApp's rules, `StickerPackRepository` (from `StickerApp.repository`) loads and caches packs. Screens pass pack identifiers, never pack objects.
- **Screens:** `EntryActivity` (launcher, routes to the list or the only pack), `StickerPackListActivity`, `StickerPackDetailsActivity`, `StickerPackInfoActivity`, all extending `BaseActivity` (edge-to-edge insets, add-to-WhatsApp). List and details use ViewModels in `StickerPackViewModels.kt`, and ViewBinding.
- **Features:**
    - **No advertisements:** AdMob was removed in 1.12.0 after policy complaints. Do not add ads back; see `guides/MODERNIZATION-PLAN.md`.
    - **In-App Reviews:** See `reviews/AppReview.kt`.

## Development Guidelines

- When adding a new sticker pack, make sure to update `contents.json` with the correct information. `StickerAssetsTest` fails the build when a pack breaks WhatsApp's rules.
- Versions go in `gradle/libs.versions.toml`; bump the app version with `update_versions.py`.
- Follow the existing coding style and conventions.
- Make sure to test the app on different Android versions.

# ae-sticker-app
<img src="https://github.com/midhunhk/artwork/blob/master/apps/Stickers/00_app_icon/exp/feature_graphic.png" alt="ae sticker app" />

[![Release](https://img.shields.io/github/release/midhunhk/ae-sticker-app.svg)](https://github.com/midhunhk/ae-sticker-app/releases)
[![](https://img.shields.io/badge/wiki-FF9800.svg)](https://github.com/midhunhk/ae-sticker-app/wiki) 
[![Issues](https://img.shields.io/github/issues/midhunhk/ae-sticker-app.svg)](https://github.com/midhunhk/ae-sticker-app/issues)  

An open source Android app that includes custom stickers for whatsapp brought to you by ae app labs.

To know more about the sticker packs included, see [this](https://github.com/midhunhk/ae-sticker-app/wiki/Sticker-Packs)

This project is based on: https://github.com/WhatsApp/stickers/tree/main/Android

The source for the stickers are at available at: https://github.com/midhunhk/artwork/tree/master/Stickers/

### Support the Project
If this project has helped you out in anyway, kindly support us by starring and or sharing the repository. This would help the project reach others in the community.

### Source Code
Clone this repo and checkout the latest development branch.

```
git clone https://github.com/midhunhk/ae-sticker-app.git  

Open the project in Android Studio  
```
See [guides/MODERNIZATION-PLAN.md](guides/MODERNIZATION-PLAN.md) for the modernization plan.

The app has two flavors:
- **dev** uses the Firebase project in `app/src/dev/google-services.json`, which is committed. Use it for
  development; CI builds it.
- **prod** is the Play Store build. Place its `google-services.json` under the `app` folder (git-ignored).

```
./gradlew testDevDebugUnitTest          # unit tests, including WhatsApp's rules for every sticker pack
./gradlew connectedDevDebugAndroidTest  # content provider tests, on a device or emulator
./gradlew lintDevDebug
./gradlew bundleProdRelease             # release bundle for Play
python update_versions.py --minor       # bump versionCode and versionName
```

Versions of every dependency and plugin are in `gradle/libs.versions.toml`.

## Play Store

<a href="https://play.google.com/store/apps/details?id=com.ae.apps.stickerapp">
 <img alt="Get it on Google Play" width="200px" src="https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png">
</a>

Licenced under BSD license

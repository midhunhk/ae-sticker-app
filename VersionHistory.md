## Ae Stickers App Changelog

### Version 1.13.0 [Dec 2026]
 - Rewrite the app in Kotlin with ViewModels and coroutines (no more AsyncTask)
 - Screens pass a pack id instead of the whole pack; restoring a screen after Android
   stopped the app no longer depends on the first screen
 - Check sticker packs against WhatsApp's rules in unit tests on every build, and fix the
   size limits (100 KB per sticker, 50 KB per tray icon; they were 8 times too large)
 - Gradle 9.6, AGP 9.5, Kotlin DSL and a version catalog, aligned with lib-aeapps
 - dev and prod flavors replace the -Pbuild=dev switch; GitHub Actions CI
 - Firebase Analytics through the Firebase BoM

### Version 1.12.0 [Dec 2026]
 - Remove the AdMob SDK and the last ad (sticker preview dialog); the app is now ad-free
 - Remove the advertising ID permission
 - Support edge-to-edge on Android 15+
 - Fix in-app review crashing or misfiring when its request was not ready
 - Remove unused in-app update, multidex and Jetifier
 - Run unit tests on the JUnit Platform

### Version 1.11.2 [Nov 2025]
- Disable All Ads, to please Google Policies

### Version 1.11.1 [Oct 2025]
 - Disable Ads on Main screen
 - Upgrade junit plugin versions

### Version 1.11.0 [Sep 2025]
 - Upgrade play-services-ads to 24.5.0
 - Upgrade gradle plugin to 8.14
 - Support 16kb page size #25

### Version 1.10.1 [Jul 2025]
 - Upgrade play-services-ads to 24.4.0

### Version 1.10.0 [Jul 2024]
 - Upgrade play-services to 23.2.0 #22
 - Remove in-app update library #20
 - Upgrade gradle plugin to 8.7

### Version 1.9.1 [Sep 2023]
 - Migrate play-services-ads to v22 #18

### Version 1.9.0 [Aug 2023]
 - Update Target version
 - Update dependencies

### Version 1.7.0 [Nov 2020]
 - Layout improvements
 - Option to see larger icon

### Version 1.6.3 [Oct 2020]
 - Layout improvements
 - App level Privacy Policy

### Version 1.6.2 [July 2020]
 - Layout improvements

### Version 1.6.1 [July 2020]
 - Layout improvements

### Version 1.6.0 [July 2020]
 - Support Dark Mode

### Version 1.5.1 [June 2020]
  - Test Android In-App Update feature

### Version 1.5.0 [June 2020]
 - Implement Android In-App Update feature

### Version 1.4.0 [May 2020]
 - Improved layouts
 - Migrate to AndroidX
 - Migrate to Fresco 2.2.0

### Version 1.3.0 [Apr 2019]
 - Added Firebase Analytics
 - Improved and added few icons

### Version 1.2.0 [Apr 2019]
 - Remove Interstitial Ads
 - Country Flags
 - New App Icon

### Version 1.1.0 [Dec 2018]
 - Interstitial Ads
 - Square-emojis
 - Updated Halloween Pumpkins
 - Holidays

### Version 1.0.0 [Nov 2018]
 - Initial Release Version
 - Halloween Pumpkins
 - Mythical Creatures
 - City Landmarks
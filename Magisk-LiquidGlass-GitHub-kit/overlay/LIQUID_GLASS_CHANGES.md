# Liquid Glass redesign – what changed

This version changes only the app's look. All Magisk functions (root, modules, Superuser,
Zygisk, DenyList, install/patch, logs, settings) still use the original code.

## Design
- Colourful glass background behind every screen.
- Cards, lists and settings are translucent glass with a bright edge and a top shine.
- Floating capsule tab bar with a sliding glass bubble on the selected tab, and a round glass "+" button.
- Home: big glass badge with the custom logo, status pill and full-width Install / Reinstall button.
- "Support Us" (Patreon / PayPal) removed.
- "Follow Us" shows only Telegram: https://t.me/AbidAkbar
- App icon and splash screen use the custom logo.
- New setting: Settings → Customization → **Glass style** (Glass / Extra glass).

## Files
New:
- `app/apk/src/main/java/com/topjohnwu/magisk/ui/component/Glass.kt` – glass background, glass cards, glass effects
- `app/apk/src/main/res/drawable/ic_telegram.xml`
- `app/core/src/main/res/drawable-nodpi/custom_logo.jpg`
- `app/core/src/main/res/drawable/custom_logo_inset.xml`

Changed:
- `ui/MainScreen.kt` – floating glass tab bar instead of the standard navigation bar
- `ui/MagiskTheme.kt` – translucent colours, rounder shapes, bigger titles, glass style
- `ui/MainActivity.kt` – glass background
- `ui/home/HomeScreen.kt` – logo hero, Support Us removed, Telegram link
- `ui/settings/SettingsScreen.kt` – Glass style option
- Module, Superuser, Logs, DenyList, Flash, Action, Install screens – glass cards / background
- `core/.../Config.kt` – saves the Glass style choice
- `core/res/values/strings.xml`, `resources.xml`, `themes.xml`, `drawable-v26/ic_launcher.xml` – texts, icon, splash

## Build
From this folder (needs Android SDK + NDK, see Magisk docs/build.md):

    ./build.py ndk      # first time only
    ./build.py all

The APK is written to `out/`.

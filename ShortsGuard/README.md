# ShortsGuard

An Android app that limits YouTube Shorts, Instagram Reels, TikTok and other short-video feeds.

## How a day works (all values adjustable in Settings)

1. From 00:00 you get 5 minutes of free short-video time. The clock only runs while a short-video screen is visible.
2. When the 5 minutes are used up you get a buzzing notification: "Still scrolling? Are you sure?"
3. After 10 more minutes of scrolling, the ShortsGuard window pops up: Shorts are blocked for 2 h 30 min.
4. While blocked, tapping a Shorts/Reels icon walks you straight back out.
5. When the block ends a fresh round starts. At 00:00 everything resets.

## Get an APK

### Option A - Android Studio (easiest)
1. Install Android Studio and choose **Open** on this folder. Let Gradle sync.
2. Plug in your phone (USB debugging on) and press **Run**, or use **Build > Build APK(s)**.
   The file is at `app/build/outputs/apk/debug/app-debug.apk`.

### Option B - GitHub Actions (no installs)
1. Create a new GitHub repository and upload this folder.
2. Open the **Actions** tab > **Build APK** > **Run workflow**.
3. When it finishes, download the `ShortsGuard-debug-apk` artifact and unzip it.

## First launch on your phone

1. Install the APK (allow "Install unknown apps" if asked).
2. Open ShortsGuard and follow **Finish setup**:
   - **Accessibility**: Settings > Accessibility > ShortsGuard > On.
     On Android 13+ the switch is greyed out for apps installed from a file. Open
     **App info > (three dots) > Allow restricted settings**, then try again.
   - **Notifications**: tap Allow.
   - **Battery**: set ShortsGuard to Not optimised.
3. Go to **Settings > Demo timers** (20 s free, 30 s warning, 2 min block), open YouTube Shorts, and watch the whole flow in about a minute.
   Switch Demo timers off afterwards.

## Good to know

- Short-video screens are recognised from view ids / the selected tab. Apps rename these now and then,
  so if a future update stops being detected, edit `data/SupportedApps.kt` (one file). The "Last short-video
  screen seen" line in Settings shows what the app detected, which helps when adjusting.
- TikTok, Likee, Kwai and Triller are blocked as whole apps. Facebook Reels detection is experimental.
- The accessibility service reads the screen only to detect short-video screens. Nothing is stored or sent anywhere (the app has no internet permission).

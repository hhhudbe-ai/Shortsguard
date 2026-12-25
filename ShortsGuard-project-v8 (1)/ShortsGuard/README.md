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

## v2 changes

- Protected-app switches and the "Reset today" button are gone.
- While blocked, the block window offers "Read a book" (opens an installed reader, e.g. Play Books or Kindle)
  and "Play Blackjack" (opens Blackjack 21 by Kama Games, package `com.kamagames.blackjack`, showing its real icon).
- Uninstall / switch-off gate: opening ShortsGuard's uninstall dialog, its App info page or its Accessibility
  service page sends you to a questionnaire (a "why" question + 15 answers of at least 100 characters, no pasting).
  Completing it unlocks those screens for 10 minutes. Wording of system screens differs per phone, so detection
  is best effort (English / Russian / Uzbek keywords). Edit `service/GateGuard.kt` to add more.

## v3 change

- Check-in popup: after every 30 minutes of active screen time (a screen-off gap of 5+ minutes counts as a break
  and restarts the count) a full-screen popup asks "What the fuck are we doing right now?" with a 5-second pause
  before you can answer. It waits if you are on a call or on the lock screen. Wording is one line in `ui/CheckInActivity.kt`.
  Demo timers shrink the interval to 1 minute for testing.

## v4 changes

- Gate no longer fires on battery / notification pages (only on uninstall / stop / switch-off wording).
- Battery button now opens the small "always run in background" dialog.
- Fixed signing key (app/debug.keystore): new builds install over old ones without uninstalling.

## v5 changes

- Settings screens never trigger anything. Only the system uninstall confirmation opens the questionnaire (installing updates is not blocked).
- Free scrolling is fixed at 10 min per round and the extra time after the warning at 5 min.

## v6 change

- The check-in popup is always every 30 minutes of active use; Demo timers no longer shorten it.

## v7 changes

- Check-in popup now needs you to type what you are doing (10+ characters, no pasting). Answers are stored only on the phone
  and shown in the "Check-in journal" card on the Today screen. Leaving the popup without answering is logged too.
- YouTube: 40 minutes in a row in the app (outside Shorts) blocks the whole app for 4 hours. A 2-minute break resets the count.
- Privacy hardening: no INTERNET permission (explicitly removed in the manifest), cleartext traffic off, cloud backup and
  device-transfer excluded. The app contains no network code, no analytics and no logging.

## v8 changes

- Settings no longer has any limit controls. Fixed: free scrolling 5 min per round, extra time after the warning 5 min,
  Shorts/Reels block 2 h 30 min. Strict mode, demo timers and the buzz toggle are gone.
- Sleep mode, every night 23:00 to 06:30:
  - Warnings at 30, 20, 10 and 5 minutes before 23:00 (shown while the screen is on).
  - At 23:00 the app blocks YouTube, Instagram, Facebook, TikTok and similar, X, Snapchat, Reddit, Pinterest,
    Blackjack, the Google app, Chrome and Samsung Internet. Edit `data/Sleep.kt` (`SleepRules.BLOCKED`) to change the list.
  - After 3 minutes of phone use in sleep mode a "STOP." screen locks the phone for 15 minutes.
  - Alarm clocks (Samsung / Google), phone calls, emergency screens and the system bar are never blocked.
  - At 06:30 everything is restored: colours, the lock, and every block. The app never plays an alarm of its own.
- Colour inversion needs a one-time permission from a computer:
  1. Phone: Settings -> About phone -> Software information -> tap "Build number" 7 times, then
     Settings -> Developer options -> turn on USB debugging.
  2. Install Android "platform-tools" on the computer, plug in the phone, allow the debugging prompt.
  3. Run: `adb shell pm grant com.shortsguard.app android.permission.WRITE_SECURE_SETTINGS`
  Without this, sleep mode works but the colours do not invert.

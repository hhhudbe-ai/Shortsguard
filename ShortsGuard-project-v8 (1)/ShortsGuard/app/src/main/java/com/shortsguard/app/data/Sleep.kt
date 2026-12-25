package com.shortsguard.app.data

import java.util.Calendar

/** The fixed nightly schedule: sleep mode runs from 23:00 until 06:30. */
object SleepSchedule {
    const val BED_MIN = 23 * 60
    const val WAKE_MIN = 6 * 60 + 30

    /** Length of the full "STOP" lock. */
    const val LOCK_MS = 15 * 60_000L

    /** Seconds of phone use during sleep mode before the STOP lock starts. */
    const val STOP_AFTER_USE_SEC = 180

    /** Warnings come this many minutes before bedtime. */
    val WARN_LEVELS = intArrayOf(30, 20, 10, 5)

    fun minuteOfDay(now: Long): Int {
        val c = Calendar.getInstance()
        c.timeInMillis = now
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    fun isNight(now: Long): Boolean {
        val m = minuteOfDay(now)
        return m >= BED_MIN || m < WAKE_MIN
    }

    /** Minutes until 23:00 during the day, 0 while it is night. */
    fun minutesToBed(now: Long): Int {
        val m = minuteOfDay(now)
        return if (m >= BED_MIN || m < WAKE_MIN) 0 else BED_MIN - m
    }
}

/** Which apps are untouchable (alarms, calls) and which are blocked during sleep mode. */
object SleepRules {

    /**
     * Never blocked, not even during the 15-minute lock: alarm clocks (Samsung / Google / AOSP),
     * phone calls and emergency screens, the system bar and keyboards.
     */
    private val ALLOWED_FRAGMENTS = listOf(
        "clockpackage", "deskclock",
        "dialer", "incallui", "telecom", "emergency", "com.android.phone",
        "com.android.systemui", "inputmethod", "keyboard",
    )

    /** Blocked all night: social media, YouTube, X, Google, browsers and Blackjack. */
    val BLOCKED = setOf(
        "com.google.android.youtube",
        "com.instagram.android", "com.instagram.barcelona",
        "com.facebook.katana", "com.facebook.lite",
        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill",
        "video.like", "com.kwai.video", "co.triller.droid",
        "com.twitter.android", "com.twitter.android.lite",
        "com.snapchat.android", "com.reddit.frontpage", "com.pinterest",
        "com.kamagames.blackjack",
        "com.google.android.googlequicksearchbox",
        "com.android.chrome", "com.sec.android.app.sbrowser",
    )

    fun isAllowed(pkg: String): Boolean = ALLOWED_FRAGMENTS.any { pkg.contains(it, ignoreCase = true) }

    fun isBlocked(pkg: String): Boolean = pkg in BLOCKED
}

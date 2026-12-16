package com.boostmyfone.app.core

import android.content.Context

/** Apps that the RAM booster must never force-stop (messengers, etc.). */
object KeepList {
    private const val FILE = "boost_prefs"
    private const val KEY = "keep_running"
    val DEFAULTS = setOf(
        "com.zing.zalo", "com.facebook.orca", "org.telegram.messenger", "com.whatsapp",
        "com.viber.voip", "com.google.android.gm", "com.microsoft.teams", "com.skype.raider",
        "com.discord", "com.Slack", "com.ss.android.lark",
    )

    fun get(ctx: Context): Set<String> =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getStringSet(KEY, null)?.toSet() ?: DEFAULTS

    fun toggle(ctx: Context, pkg: String): Set<String> {
        val cur = get(ctx).toMutableSet()
        if (!cur.add(pkg)) cur.remove(pkg)
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putStringSet(KEY, cur).apply()
        return cur
    }
}

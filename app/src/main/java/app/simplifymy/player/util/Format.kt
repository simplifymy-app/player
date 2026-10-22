package app.simplifymy.player.util

import java.util.Locale

/** Countable things are mono, and they are formatted, never translated. */
object Format {

    fun clock(ms: Long): String {
        val total = ms.coerceAtLeast(0) / 1000
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val seconds = total % 60
        return if (hours > 0) "%d:%02d:%02d".format(Locale.ROOT, hours, minutes, seconds)
        else "%d:%02d".format(Locale.ROOT, minutes, seconds)
    }


    fun index(n: Int): String = "%02d".format(Locale.ROOT, n)
}

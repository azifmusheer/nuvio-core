package com.nuvio.tv.livetv.branding


/**
 * Nuvio One branding. The fork's own logo images sit next to Nuvio's (they don't replace
 * them), so Nuvio's artwork stays untouched and future Nuvio updates merge cleanly.
 */
object LiveTvBranding {
    const val APP_NAME = "Nuvio Core"
    const val TAGLINE = "Fast. Focused. Cinema-first."

    /** The launcher's own wordmark in the theme's colors (the old "Nuvio One" image is no longer shown). */
    fun iptvWordmark(nuvioWordmark: Int): Int = nuvioWordmark
}

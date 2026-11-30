package com.nuvio.tv.core.player

import android.content.Context
import com.nuvio.tv.ui.screens.player.NuvioExoPlayerPerformanceHelper

/**
 * Trailers render through a TextureView on top of the home UI, so a 4K trailer costs a few hundred
 * MB of decoder and GPU memory that full-screen playback (SurfaceView) never pays. The "4K trailers"
 * setting decides whether trailers may go above 1080p; it starts off on devices with 2 GB of RAM or less.
 */
object TrailerVideoPolicy {
    const val MAX_TRAILER_HEIGHT_WITHOUT_4K = 1080

    // Same 2 GB / 3 GB boundary as NuvioExoPlayerPerformanceHelper.getFriendlyRamLabel. Devices
    // report less than their marketed RAM (a 2 GB stick ~1.8-1.95 GB, a 3 GB SHIELD ~2.88 GB).
    private const val UP_TO_2GB_THRESHOLD_BYTES = 2_355L * 1024L * 1024L

    /** Default for the "4K trailers" setting: off up to 2 GB of RAM, on above that or when unknown. */
    fun default4kTrailers(context: Context): Boolean {
        val totalRam = NuvioExoPlayerPerformanceHelper.getDevicePhysicalRamBytes(context)
        return totalRam !in 1 until UP_TO_2GB_THRESHOLD_BYTES
    }

    /** Default trailer quality: 1080p up to 2 GB of RAM, 4K above that or when unknown. */
    fun defaultTrailerQuality(context: Context): TrailerQuality =
        if (default4kTrailers(context)) TrailerQuality.UHD_4K else TrailerQuality.FHD_1080

    /** Tallest trailer video to play; [Int.MAX_VALUE] means no cap. */
    fun maxTrailerVideoHeight(allow4k: Boolean): Int =
        if (allow4k) Int.MAX_VALUE else MAX_TRAILER_HEIGHT_WITHOUT_4K

    /** Tallest trailer video to play for the chosen [quality]; [Int.MAX_VALUE] means no cap. */
    fun maxTrailerVideoHeight(quality: TrailerQuality): Int = quality.maxHeight
}

enum class TrailerQuality(val maxHeight: Int, val label: String) {
    SD_480(480, "480p"),
    HD_720(720, "720p"),
    FHD_1080(1080, "1080p"),
    QHD_1440(1440, "1440p (2K)"),
    UHD_4K(Int.MAX_VALUE, "2160p (4K)");

    companion object {
        fun fromStored(
            value: String?,
            legacyAllow4k: Boolean?,
            defaultQuality: TrailerQuality
        ): TrailerQuality {
            if (!value.isNullOrBlank()) {
                entries.firstOrNull { it.name == value }?.let { return it }
            }
            if (legacyAllow4k != null) {
                return if (legacyAllow4k) UHD_4K else FHD_1080
            }
            return defaultQuality
        }
    }
}

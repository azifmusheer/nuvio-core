package com.nuvio.tv.data.trailer

import com.nuvio.tv.core.player.TrailerQuality
import com.nuvio.tv.core.player.TrailerVideoPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class InAppYouTubeExtractorVideoCapTest {

    private val extractor = InAppYouTubeExtractor()

    @Test
    fun `cap drops streams above 1080p`() {
        val streams = listOf(
            videoCandidate(url = "2160p", width = 3840, height = 2160),
            videoCandidate(url = "1080p", width = 1920, height = 1080)
        )

        val capped = extractor.capVideoHeight(streams, maxHeight = 1080)

        assertEquals(listOf("1080p"), capped.map { it.url })
    }

    @Test
    fun `cap uses width for widescreen trailers`() {
        val streams = listOf(
            videoCandidate(url = "1440p-scope", width = 2560, height = 1072),
            videoCandidate(url = "1080p-scope", width = 1920, height = 804)
        )

        val capped = extractor.capVideoHeight(streams, maxHeight = 1080)

        assertEquals(listOf("1080p-scope"), capped.map { it.url })
    }

    @Test
    fun `cap keeps every stream when none fits`() {
        val streams = listOf(videoCandidate(url = "2160p", width = 3840, height = 2160))

        val capped = extractor.capVideoHeight(streams, maxHeight = 1080)

        assertEquals(listOf("2160p"), capped.map { it.url })
    }

    @Test
    fun `no cap keeps 4K`() {
        val streams = listOf(
            videoCandidate(url = "2160p", width = 3840, height = 2160),
            videoCandidate(url = "1080p", width = 1920, height = 1080)
        )

        val capped = extractor.capVideoHeight(streams, maxHeight = Int.MAX_VALUE)

        assertEquals(listOf("2160p", "1080p"), capped.map { it.url })
    }

    @Test
    fun `hls manifest variant cap respects selected quality height`() {
        val variants = listOf(
            ManifestBestVariant(url = "480p", width = 854, height = 480, bandwidth = 800_000),
            ManifestBestVariant(url = "720p", width = 1280, height = 720, bandwidth = 2_000_000),
            ManifestBestVariant(url = "1080p", width = 1920, height = 1080, bandwidth = 4_500_000),
            ManifestBestVariant(url = "2160p", width = 3840, height = 2160, bandwidth = 14_000_000)
        )

        assertEquals("720p", extractor.pickManifestVariantForMaxHeight(variants, 720)?.url)
        assertEquals("1080p", extractor.pickManifestVariantForMaxHeight(variants, 1440)?.url)
        assertEquals("2160p", extractor.pickManifestVariantForMaxHeight(variants, Int.MAX_VALUE)?.url)
    }

    @Test
    fun `trailer quality stored resolution migrates legacy allow4k and explicit presets`() {
        assertEquals(
            TrailerQuality.SD_480,
            TrailerQuality.fromStored(TrailerQuality.SD_480.name, true, TrailerQuality.UHD_4K)
        )
        assertEquals(
            TrailerQuality.FHD_1080,
            TrailerQuality.fromStored(null, false, TrailerQuality.UHD_4K)
        )
        assertEquals(
            TrailerQuality.QHD_1440,
            TrailerQuality.fromStored(TrailerQuality.QHD_1440.name, null, TrailerQuality.FHD_1080)
        )
        assertEquals(720, TrailerVideoPolicy.maxTrailerVideoHeight(TrailerQuality.HD_720))
        assertEquals(Int.MAX_VALUE, TrailerVideoPolicy.maxTrailerVideoHeight(TrailerQuality.UHD_4K))
    }

    private fun videoCandidate(url: String, width: Int, height: Int): StreamCandidate {
        return StreamCandidate(
            client = "visionos",
            priority = 0,
            url = url,
            score = height.toDouble(),
            hasN = false,
            itag = "0",
            height = height,
            fps = 30,
            ext = "webm",
            width = width
        )
    }
}

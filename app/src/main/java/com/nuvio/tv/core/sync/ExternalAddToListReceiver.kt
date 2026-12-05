package com.nuvio.tv.core.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.nuvio.tv.data.repository.parseContentIds
import com.nuvio.tv.domain.model.LibraryEntryInput
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.domain.repository.LibraryRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Inject

/**
 * Receives explicit add-to-list broadcasts from companion TV apps (such as Nuvio Ambient)
 * and ensures the requested title is saved in the active Nuvio Library / Watchlist.
 */
@AndroidEntryPoint
class ExternalAddToListReceiver : BroadcastReceiver() {

    @Inject
    lateinit var libraryRepository: LibraryRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_ADD_TO_LIST) return

        val itemId = intent.getStringExtra(EXTRA_ITEM_ID)?.trim()?.takeIf { it.isNotBlank() } ?: return
        val itemType = intent.getStringExtra(EXTRA_ITEM_TYPE)?.trim()?.ifBlank { "movie" } ?: "movie"
        val title = intent.getStringExtra(EXTRA_TITLE)?.trim()?.ifBlank { itemId } ?: itemId
        val yearStr = intent.getStringExtra(EXTRA_YEAR)?.trim()
        val year = yearStr?.let { Regex("(\\d{4})").find(it)?.groupValues?.getOrNull(1)?.toIntOrNull() }
        val genres = intent.getStringExtra(EXTRA_GENRES)
            ?.split(",", "•")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val imdbRating = intent.getStringExtra(EXTRA_IMDB_RATING)?.trim()?.toFloatOrNull()
        val logo = intent.getStringExtra(EXTRA_LOGO)?.trim()?.takeIf { it.isNotBlank() }
        val rawPoster = intent.getStringExtra(EXTRA_POSTER)?.trim()?.takeIf { it.isNotBlank() }
        val rawBackdrop = intent.getStringExtra(EXTRA_BACKDROP)?.trim()?.takeIf { it.isNotBlank() }
        val showToast = intent.getBooleanExtra(EXTRA_SHOW_TOAST, false)

        val parsedIds = parseContentIds(itemId)
        val imdbFallbackId = parsedIds.imdb ?: itemId.takeIf { it.startsWith("tt") }
        val poster = rawPoster ?: imdbFallbackId?.let { "https://images.metahub.space/poster/medium/$it/img" }
        val backdrop = rawBackdrop ?: imdbFallbackId?.let { "https://images.metahub.space/background/medium/$it/img" }

        val entry = LibraryEntryInput(
            itemId = itemId,
            itemType = itemType,
            title = title,
            year = year,
            traktId = parsedIds.trakt,
            simklId = parsedIds.simkl,
            imdbId = imdbFallbackId,
            tmdbId = parsedIds.tmdb,
            poster = poster,
            posterShape = PosterShape.POSTER,
            background = backdrop,
            logo = logo,
            releaseInfo = yearStr?.takeIf { it.isNotBlank() },
            imdbRating = imdbRating,
            genres = genres
        )

        val pendingResult = goAsync()
        receiverScope.launch {
            var added = false
            var alreadySaved = false
            try {
                withTimeout(15_000L) {
                    alreadySaved = runCatching {
                        libraryRepository.isInLibrary(itemId, itemType).first()
                    }.getOrDefault(false)

                    if (!alreadySaved) {
                        libraryRepository.toggleDefault(entry)
                        added = true
                    }
                }
                Log.i(TAG, "External add-to-list for $title ($itemId): added=$added alreadySaved=$alreadySaved")
                if (showToast) {
                    val msg = if (alreadySaved) "$title is already in Nuvio List" else "Added $title to Nuvio List"
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(context.applicationContext, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed external add-to-list for $title ($itemId): ${e.message}", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "ExternalAddToList"
        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        const val ACTION_ADD_TO_LIST = "com.nuvio.tv.ACTION_ADD_TO_LIST"
        const val EXTRA_ITEM_ID = "itemId"
        const val EXTRA_ITEM_TYPE = "itemType"
        const val EXTRA_TITLE = "title"
        const val EXTRA_YEAR = "year"
        const val EXTRA_GENRES = "genres"
        const val EXTRA_IMDB_RATING = "imdbRating"
        const val EXTRA_LOGO = "logo"
        const val EXTRA_POSTER = "poster"
        const val EXTRA_BACKDROP = "backdrop"
        const val EXTRA_SHOW_TOAST = "showToast"
    }
}

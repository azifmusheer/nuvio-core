package com.nuvio.tv.ui.screens.home

import androidx.lifecycle.viewModelScope
import com.nuvio.tv.domain.model.WatchProgress
import com.nuvio.tv.youtube.YouTubeProgress
import com.nuvio.tv.youtube.YouTubeSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * YouTube Fork: videos started on the YouTube page, for a separate Continue Watching row.
 *
 * These never enter Nuvio's own WatchProgress store: they stay out of history, Trakt and Next Up.
 * The row only exists while the switch is on, and Nuvio's master Continue Watching switch still
 * applies.
 */
internal fun HomeViewModel.observeYouTubeContinueWatching() {
    // Nuvio Core: OneTube is removed; skip background YouTube continue-watching observers.
}

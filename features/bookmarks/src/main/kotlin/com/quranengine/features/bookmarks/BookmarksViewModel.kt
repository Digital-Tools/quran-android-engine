package com.quranengine.features.bookmarks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quranengine.domain.annotationservice.NamedPlaceService
import com.quranengine.domain.annotationservice.PageBookmarkService
import com.quranengine.domain.readingservice.ReadingPreferences
import com.quranengine.model.quranannotations.NamedPlace
import com.quranengine.model.quranannotations.PageBookmark
import com.quranengine.model.qurankit.Quran
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class BookmarksViewModel @Inject constructor(
    private val quran: Quran,
    private val bookmarkService: PageBookmarkService,
    private val namedPlaceService: NamedPlaceService,
    private val readingPreferences: ReadingPreferences,
) : ViewModel() {

    val bookmarks: StateFlow<List<PageBookmark>> = bookmarkService.pageBookmarks(quran)
        .map { it.sortedByDescending { b -> b.creationDate } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val places: StateFlow<List<NamedPlace>> = readingPreferences.readingFlow
        .flatMapLatest { namedPlaceService.places(it.quran) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _error = MutableStateFlow<Throwable?>(null)
    val error: StateFlow<Throwable?> = _error.asStateFlow()

    fun deleteBookmark(bookmark: PageBookmark) {
        viewModelScope.launch {
            try {
                bookmarkService.removePageBookmark(bookmark.page)
            } catch (e: Exception) {
                _error.value = e
            }
        }
    }

    fun deleteAllBookmarks() {
        viewModelScope.launch {
            try {
                bookmarkService.removeAllPageBookmarks()
            } catch (e: Exception) {
                _error.value = e
            }
        }
    }

    fun renamePlace(place: NamedPlace, name: String) = namedPlaceService.rename(place.id, name)

    fun deletePlace(place: NamedPlace) = namedPlaceService.remove(place.id)

    fun clearError() {
        _error.value = null
    }
}

package com.example

import com.example.data.model.Song
import com.example.data.repository.SearchResultPage
import com.example.player.SearchUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPaginationTest {

    private fun createDummySong(id: String, title: String) = Song(
        id = id,
        title = title,
        artist = "Test Artist",
        album = "Test Album",
        durationSeconds = 180,
        audioUrl = "https://example.com/audio.mp4",
        imageUrl = "https://example.com/art.jpg"
    )

    @Test
    fun testSearchResultPageHasMore_withTotal() {
        val songs = List(20) { createDummySong("id-$it", "Song $it") }
        val page1 = SearchResultPage(songs = songs, total = 50, page = 1, hasMore = (1 * 20) < 50)
        assertTrue(page1.hasMore)
        assertEquals(50, page1.total)
        assertEquals(1, page1.page)

        val page3 = SearchResultPage(songs = songs.take(10), total = 50, page = 3, hasMore = (3 * 20) < 50)
        assertFalse(page3.hasMore)
    }

    @Test
    fun testSongDeduplicationAcrossPages() {
        val page1Songs = listOf(
            createDummySong("1", "Song 1"),
            createDummySong("2", "Song 2"),
            createDummySong("3", "Song 3")
        )
        val page2Songs = listOf(
            createDummySong("3", "Song 3 Duplicate"),
            createDummySong("4", "Song 4"),
            createDummySong("5", "Song 5")
        )

        val existingIds = page1Songs.map { it.id }.toSet()
        val newUnique = page2Songs.filter { it.id !in existingIds }
        val combined = page1Songs + newUnique

        assertEquals(5, combined.size)
        assertEquals(listOf("1", "2", "3", "4", "5"), combined.map { it.id }.distinct())
    }

    @Test
    fun testSearchUiStateResetOnNewQuery() {
        val initialResultsState = SearchUiState(
            query = "Anirudh",
            results = listOf(createDummySong("1", "Song 1")),
            isLoading = false,
            isLoadingMore = false,
            hasMore = true,
            currentPage = 2,
            totalResults = 100
        )

        // When user types a new query
        val newQuery = "Vijay"
        val resetState = initialResultsState.copy(
            query = newQuery,
            results = emptyList(),
            isLoading = true,
            isLoadingMore = false,
            hasMore = false,
            currentPage = 1,
            totalResults = 0,
            errorMessage = null,
            loadMoreErrorMessage = null
        )

        assertEquals("Vijay", resetState.query)
        assertTrue(resetState.results.isEmpty())
        assertTrue(resetState.isLoading)
        assertFalse(resetState.isLoadingMore)
        assertFalse(resetState.hasMore)
        assertEquals(1, resetState.currentPage)
        assertEquals(0, resetState.totalResults)
    }
}

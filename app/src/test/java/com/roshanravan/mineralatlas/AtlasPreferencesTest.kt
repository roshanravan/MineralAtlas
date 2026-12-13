package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AtlasPreferencesTest {
    @Test fun keepsFavoritesSeparateFromBrowseHistory() {
        val preferences = AtlasPreferences().withFavorite(3).withViewed(4).withViewed(3).withViewed(4)
        assertEquals(listOf(3L), preferences.favorites)
        assertEquals(listOf(4L, 3L), preferences.recent)
        assertTrue(preferences.withFavorite(3).favorites.isEmpty())
        assertEquals(listOf(4L, 3L), preferences.withFavorite(3).recent)
    }

    @Test fun deduplicatesSearchesAndPreservesAppearanceAndLayout() {
        val preferences = AtlasPreferences(theme = AtlasTheme.Amoled, layout = BrowseLayout.Grid)
            .withSearch(" fixture ").withSearch("sample").withSearch("Fixture").withSearch(" ")
        assertEquals(listOf("Fixture", "sample"), preferences.searches)
        assertEquals(AtlasTheme.Amoled, preferences.theme)
        assertEquals(BrowseLayout.Grid, preferences.layout)
    }
}

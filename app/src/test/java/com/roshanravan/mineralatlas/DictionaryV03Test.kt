package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class DictionaryV03Test {
    @Test fun statusesMultipleSubjectsAndSensesAreSearchable() {
        assertEquals("Saturation", gemDictionary.search("solute", DictionaryCategory.Chemistry).first().title)
        assertEquals("Doublet", gemDictionary.search("closely spaced").first().title)
        assertEquals("Gemology", gemDictionary.search("gemmology").first().title)
        assertEquals("Aquamarine", gemDictionary.search("aquamarne").first().title)
        assertEquals("Total internal reflection", gemDictionary.search("TIR").first().title)
        assertEquals(3, gemDictionary.search("", status = DictionaryStatus.Misleading).size)
        assertEquals(listOf(754), gemDictionary.exact("Saturation")?.senses?.single()?.citation?.pages)
    }

    @Test fun indexedSearchHandlesLargeSyntheticCatalog() {
        val terms = List(25_000) { i ->
            DictionaryEntry("Specimen $i", "Synthetic fixture with wavelength designation w${i}nm",
                DictionaryCategory.Science, aliases = listOf("Reference $i"))
        }
        val index = DictionaryIndex(terms)
        assertEquals("Specimen 24999", index.search("reference 24999", limit = 1).single().title)
        assertEquals("Specimen 18927", index.search("w18927nm").single().title)
        assertEquals(7, index.search("specimen", limit = 7).size)
        assertTrue(index.search("absent fixture").isEmpty())
    }

    @Test fun bookmarksDoNotAlterExistingCollections() {
        val previous = AtlasPreferences(favorites = listOf(18L), searches = listOf("beryl"))
        val saved = previous.withDictionaryBookmark("doublet")
        assertEquals(setOf("doublet"), saved.dictionaryBookmarks)
        assertEquals(previous, saved.withDictionaryBookmark("doublet"))
    }
}

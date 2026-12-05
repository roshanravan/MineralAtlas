package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class DictionaryTest {
    @Test fun searchRanksExactAndAliasesAboveDescriptions() {
        assertEquals("Ruby", gemDictionary.search("ruby").first().title)
        assertEquals("Refractive index", gemDictionary.search("RI").first().title)
        assertEquals("Nacre", gemDictionary.search("mother-of-pearl").first().title)
        assertEquals("Specific gravity", gemDictionary.exact("Specific gravity")?.title)
        assertTrue(gemDictionary.search("chromium").any { it.title == "Ruby" })
        assertEquals("Aquamarine", gemDictionary.search("áquam").first().title)
    }

    @Test fun identityFiltersAndLinksResolve() {
        assertEquals(listOf("Almandite"), gemDictionary.search("", DictionaryCategory.Historical, 'A').map { it.title })
        assertEquals(listOf("Balas ruby", "Quartz topaz", "Spanish topaz"),
            gemDictionary.search("", DictionaryCategory.Misnomer).map { it.title })
        assertEquals(listOf("Beryl"), gemDictionary.exact("Aquamarine")?.profiles)
        assertTrue(gemDictionary.forProfile("Beryl").any { it.title == "Aquamarine" })
        assertEquals(listOf(61, 213), gemDictionary.exact("Doublet")?.pages)
        assertThrows(IllegalArgumentException::class.java) {
            val ruby = requireNotNull(gemDictionary.exact("Ruby"))
            DictionaryIndex(listOf(ruby.copy(related = emptyList()), ruby.copy(related = emptyList())))
        }
    }
}

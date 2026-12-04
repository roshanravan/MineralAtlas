package com.roshanravan.mineralatlas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AtlasSearchTest {
    @Test fun punctuationCannotBecomeSearchSyntax() {
        assertEquals("\"quar*\" AND \"OR*\" AND \"sil*\"", prefixQuery("quar OR -sil"))
        assertNull(prefixQuery(" * ! "))
    }
}

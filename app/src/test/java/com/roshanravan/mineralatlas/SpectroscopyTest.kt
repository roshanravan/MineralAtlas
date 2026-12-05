package com.roshanravan.mineralatlas

import org.junit.Assert.*
import org.junit.Test

class SpectroscopyTest {
    @Test fun wavelengthEntryValidatesTheVisiblePlotDomain() {
        assertEquals(575.25f, wavelengthInput("575,25"))
        assertEquals(380f, wavelengthInput("380"))
        assertNull(wavelengthInput("780.01"))
        assertNull(wavelengthInput("379.99"))
        assertNull(wavelengthInput("NaN"))
        assertNull(wavelengthInput(""))
    }

    @Test fun modelSeparatesAbsorbanceAndTransmission() {
        assertEquals(.5f, spectrumGraphValue(550f,550f,1f,true),1e-6f)
        assertEquals(.1f, spectrumGraphValue(550f,550f,1f,false),1e-6f)
        assertTrue(spectrumGraphValue(700f,550f,1f,false) > .99f)
    }
}

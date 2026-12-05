package com.roshanravan.mineralatlas

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.tan

internal data class BrilliantGeometry(val table: Float, val crown: Float, val pavilion: Float, val girdle: Float) {
    private fun slope(angle: Float) = tan(angle * PI / 180)
    val crownHeight get() = (100 - table) * .5 * slope(crown)
    val pavilionDepth get() = 50 * slope(pavilion)
    val totalDepth get() = crownHeight + pavilionDepth + girdle
}

internal fun teachingTransmission(wavelength: Float, center: Float, intensity: Float): Float {
    val absorbance = intensity * exp(-.5f * ((wavelength - center) / 24f).pow(2))
    return 10f.pow(-absorbance)
}

internal fun spectrumGraphValue(wavelength: Float, center: Float, peak: Float, absorption: Boolean): Float =
    if (absorption) peak / 2f * exp(-.5f * ((wavelength - center) / 24f).pow(2))
    else teachingTransmission(wavelength, center, peak)

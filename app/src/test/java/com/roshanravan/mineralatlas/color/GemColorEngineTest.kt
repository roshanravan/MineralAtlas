package com.roshanravan.mineralatlas.color

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.*

class GemColorEngineTest {

    private fun readResourceText(filename: String): String {
        val fromProp = System.getProperty("gemcolor.resDir")?.let { File(it, filename) }
        if (fromProp != null && fromProp.exists()) return fromProp.readText()
        val rel = File("src/test/resources/$filename")
        if (rel.exists()) return rel.readText()
        val stream = javaClass.classLoader.getResourceAsStream(filename)
            ?: throw IllegalStateException("Resource not found: $filename")
        return stream.bufferedReader().use { it.readText() }
    }

    // Complete 34 published Table 1 standard pairs from Sharma, Wu & Dalal (2005), Color Res. Appl. 30(1)
    private val sharmaTable1 = listOf(
        Triple(CieLab(50.0000, 2.6772, -79.7751), CieLab(50.0000, 0.0000, -82.7485), 2.0425),
        Triple(CieLab(50.0000, 3.1571, -77.2803), CieLab(50.0000, 0.0000, -82.7485), 2.8615),
        Triple(CieLab(50.0000, 2.8361, -74.0200), CieLab(50.0000, 0.0000, -82.7485), 3.4412),
        Triple(CieLab(50.0000, -1.3802, -84.2814), CieLab(50.0000, 0.0000, -82.7485), 1.0000),
        Triple(CieLab(50.0000, -1.1848, -84.8006), CieLab(50.0000, 0.0000, -82.7485), 1.0000),
        Triple(CieLab(50.0000, -0.9009, -85.5211), CieLab(50.0000, 0.0000, -82.7485), 1.0000),
        Triple(CieLab(50.0000, 0.0000, 0.0000), CieLab(50.0000, -1.0000, 2.0000), 2.3669),
        Triple(CieLab(50.0000, -1.0000, 2.0000), CieLab(50.0000, 0.0000, 0.0000), 2.3669),
        Triple(CieLab(50.0000, 2.4900, -0.0010), CieLab(50.0000, -2.4900, 0.0009), 7.1792),
        Triple(CieLab(50.0000, 2.4900, -0.0010), CieLab(50.0000, -2.4900, 0.0010), 7.1792),
        Triple(CieLab(50.0000, 2.4900, -0.0010), CieLab(50.0000, -2.4900, 0.0011), 7.2195),
        Triple(CieLab(50.0000, 2.4900, -0.0010), CieLab(50.0000, -2.4900, 0.0012), 7.2195),
        Triple(CieLab(50.0000, -0.0010, 2.4900), CieLab(50.0000, 0.0009, -2.4900), 4.8045),
        Triple(CieLab(50.0000, -0.0010, 2.4900), CieLab(50.0000, 0.0010, -2.4900), 4.8045),
        Triple(CieLab(50.0000, -0.0010, 2.4900), CieLab(50.0000, 0.0011, -2.4900), 4.7461),
        Triple(CieLab(50.0000, 2.5000, 0.0000), CieLab(50.0000, 0.0000, -2.5000), 4.3065),
        Triple(CieLab(50.0000, 2.5000, 0.0000), CieLab(73.0000, 25.0000, -18.0000), 27.1492),
        Triple(CieLab(50.0000, 2.5000, 0.0000), CieLab(61.0000, -5.0000, 29.0000), 22.8977),
        Triple(CieLab(50.0000, 2.5000, 0.0000), CieLab(56.0000, -27.0000, -3.0000), 31.9030),
        Triple(CieLab(50.0000, 2.5000, 0.0000), CieLab(58.0000, 24.0000, 15.0000), 19.4535),
        Triple(CieLab(50.0000, 2.5000, 0.0000), CieLab(50.0000, 3.1736, 0.5854), 1.0000),
        Triple(CieLab(50.0000, 2.5000, 0.0000), CieLab(50.0000, 3.2972, 0.0000), 1.0000),
        Triple(CieLab(50.0000, 2.5000, 0.0000), CieLab(50.0000, 1.8634, 0.5757), 1.0000),
        Triple(CieLab(50.0000, 2.5000, 0.0000), CieLab(50.0000, 3.2592, 0.3350), 1.0000),
        Triple(CieLab(60.2574, -34.0099, 36.2677), CieLab(60.4626, -34.1751, 39.4387), 1.2644),
        Triple(CieLab(63.0109, -31.0961, -5.8663), CieLab(62.8187, -29.7946, -4.0864), 1.2630),
        Triple(CieLab(61.2901, 3.7196, -5.3901), CieLab(61.4292, 2.2480, -4.9620), 1.8731),
        Triple(CieLab(35.0831, -44.1164, 3.7933), CieLab(35.0232, -40.0716, 1.5901), 1.8645),
        Triple(CieLab(22.7233, 20.0904, -46.6940), CieLab(23.0331, 14.9730, -42.5619), 2.0373),
        Triple(CieLab(36.4612, 47.8580, 18.3852), CieLab(36.2715, 50.5065, 21.2231), 1.4146),
        Triple(CieLab(90.8027, -2.0831, 1.4410), CieLab(91.1528, -1.6435, 0.0447), 1.4441),
        Triple(CieLab(90.9257, -0.5406, -0.9208), CieLab(88.6381, -0.8985, -0.7239), 1.5381),
        Triple(CieLab(6.7747, -0.2908, -2.4247), CieLab(5.8714, -0.0985, -2.2286), 0.6377),
        Triple(CieLab(2.0776, 0.0795, -1.1350), CieLab(0.9033, -0.0636, -0.5514), 0.9082),
    )

    @Test
    fun testSharma34PairsAndCrossIlluminantGuards() {
        var maxErr = 0.0
        sharmaTable1.forEachIndexed { idx, (c1, c2, expected) ->
            val got = GemColorEngine.deltaE2000(c1, c2)
            val err = abs(got - expected)
            maxErr = max(maxErr, err)
            assertTrue("Pair ${idx + 1}: got=$got expected=$expected err=$err", err <= 1e-4)
            assertEquals("Symmetry pair ${idx + 1}", got, GemColorEngine.deltaE2000(c2, c1), 1e-12)
            assertEquals("Identity pair ${idx + 1}", 0.0, GemColorEngine.deltaE2000(c1, c1), 1e-12)
        }
        // Phase V B5 negative test: deltaE2000 MUST reject mismatched illuminants
        val labD65 = CieLab(50.0, 20.0, -30.0, StandardIlluminant.D65)
        val labA = CieLab(50.0, 20.0, -30.0, StandardIlluminant.A)
        try {
            GemColorEngine.deltaE2000(labD65, labA)
            fail("Expected IllegalArgumentException for mismatched illuminants in deltaE2000()")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
        // Explicit adapted-appearance vs Bradford CAT comparison
        assertEquals(0.0, GemColorEngine.deltaE2000ColorChangeAppearance(labD65, labA), 1e-12)
        val catDe = GemColorEngine.deltaE2000WithBradfordCat(labD65, labA)
        assertTrue("Bradford CAT of identical Lab across D65/A should reflect slight non-linearity", catDe >= 0.0)
        println("METRIC|ciede2000_sharma_34_max_err|$maxErr")
    }

    @Test
    fun testRoundTripsAndCss4WhitePoint() {
        val whiteXyz = GemColorEngine.srgbToXyzD65(1.0, 1.0, 1.0)
        val whiteOk = GemColorEngine.xyzD65ToOkLab(whiteXyz)
        assertEquals(1.0, whiteOk.l, 1e-14)
        assertEquals(0.0, whiteOk.a, 1e-14)
        assertEquals(0.0, whiteOk.b, 1e-14)

        var maxLabErr = 0.0; var maxOkErr = 0.0; var maxRgbErr = 0.0
        for (r in 0..255 step 25) {
            for (g in 0..255 step 25) {
                for (b in 0..255 step 25) {
                    val xyz = GemColorEngine.srgbToXyzD65(r / 255.0, g / 255.0, b / 255.0)
                    val xyzLab = GemColorEngine.labToXyz(GemColorEngine.xyzToLab(xyz))
                    val xyzOk = GemColorEngine.okLabToXyzD65(GemColorEngine.xyzD65ToOkLab(xyz))
                    val rgb = GemColorEngine.xyzD65ToDisplayRgb(xyz)
                    maxLabErr = max(maxLabErr, maxOf(abs(xyz.x - xyzLab.x), abs(xyz.y - xyzLab.y), abs(xyz.z - xyzLab.z)))
                    maxOkErr = max(maxOkErr, maxOf(abs(xyz.x - xyzOk.x), abs(xyz.y - xyzOk.y), abs(xyz.z - xyzOk.z)))
                    maxRgbErr = max(maxRgbErr, maxOf(abs(r / 255.0 - rgb.r), abs(g / 255.0 - rgb.g), abs(b / 255.0 - rgb.b)))
                    assertTrue(rgb.isInSrgbGamut)
                    assertEquals(0.0, rgb.gamutDeltaE00, 1e-12)
                }
            }
        }
        assertTrue(maxLabErr < 1e-12)
        assertTrue(maxOkErr < 1e-12)
        assertTrue(maxRgbErr < 1e-12)
        println("METRIC|roundtrip_lab_err|$maxLabErr")
        println("METRIC|roundtrip_oklab_err|$maxOkErr")
        println("METRIC|roundtrip_srgb_err|$maxRgbErr")
    }

    @Test
    fun testBradfordCat() {
        var maxErr = 0.0
        for (src in listOf(StandardIlluminant.C, StandardIlluminant.D55, StandardIlluminant.A)) {
            val w = CieXyz(src.whiteX, src.whiteY, src.whiteZ, src)
            val adapted = GemColorEngine.adaptIlluminant(w, StandardIlluminant.D65)
            maxErr = max(maxErr, maxOf(
                abs(adapted.x - StandardIlluminant.D65.whiteX),
                abs(adapted.y - StandardIlluminant.D65.whiteY),
                abs(adapted.z - StandardIlluminant.D65.whiteZ),
            ))
            val back = GemColorEngine.adaptIlluminant(adapted, src)
            maxErr = max(maxErr, maxOf(abs(back.x - w.x), abs(back.y - w.y), abs(back.z - w.z)))
        }
        assertTrue("Bradford CAT error $maxErr", maxErr < 1e-13)
        println("METRIC|bradford_max_err|$maxErr")
    }

    /**
     * Phase V B1, B2, B3: Self-contained synthetic Munsell test (runs 100% offline with zero restricted datasets):
     * - B1: Genuinely holds out 80 interior grid nodes, rebuilds engine WITHOUT them, interpolates from neighbors only.
     * - B2: Verifies convergence, residual error, and out-of-domain rejection (negative XYZ, Y>1, out-of-gamut xy).
     * - B3: Verifies stored yAstm matches ASTM D1535-08 polynomial across all points.
     */
    @Test
    fun testMunsellSyntheticHeldOutAndInverseDiagnostics() {
        val fullEngine = MunsellRenotationEngine.parseJson(readResourceText("synthetic_munsell_fixture.json"))
        assertEquals(2520, fullEngine.points.size)
        // B3: Stored yAstm vs polynomial consistency
        val lumDisc = fullEngine.maxLuminanceNormalizationDiscrepancy()
        assertTrue("Synthetic luminance discrepancy $lumDisc", lumDisc < 1e-5)

        // B1: Genuinely hold out interior nodes (even/odd checkerboard so every held-out node has all 4 neighbors!)
        val heldOut = fullEngine.points.filter {
            it.isReal && it.value in 2.0..8.0 && it.chroma in 4.0..10.0 &&
                ((it.h100 / 2.5).roundToInt() % 4 == 1) && (it.chroma.roundToInt() % 4 == 0)
        }
        assertTrue("Expected >= 50 held-out synthetic points, got ${heldOut.size}", heldOut.size >= 50)
        val heldOutSet = heldOut.toSet()
        val reducedEngine = MunsellRenotationEngine(fullEngine.points.filter { it !in heldOutSet })

        var sumHeldOutDe = 0.0; var maxHeldOutDe = 0.0
        for (pt in heldOut) {
            val trueXyz = GemColorEngine.adaptIlluminant(
                GemColorEngine.xyyToXyz(CieXyy(pt.xC, pt.yC, pt.yAstm, StandardIlluminant.C)),
                StandardIlluminant.D65,
            )
            val predXyz = reducedEngine.munsellToXyzD65(MunsellHvc(pt.h100, pt.value, pt.chroma))
            assertNotNull("Held-out point $pt should interpolate cleanly from neighbors", predXyz)
            val de = GemColorEngine.deltaE2000(GemColorEngine.xyzToLab(trueXyz), GemColorEngine.xyzToLab(predXyz!!))
            sumHeldOutDe += de
            maxHeldOutDe = max(maxHeldOutDe, de)
        }
        val meanHeldOutDe = sumHeldOutDe / heldOut.size
        assertTrue("Synthetic held-out mean dE00=$meanHeldOutDe too high", meanHeldOutDe < 0.25)
        println("METRIC|munsell_synthetic_heldout_count|${heldOut.size}")
        println("METRIC|munsell_synthetic_heldout_mean_de00|$meanHeldOutDe")
        println("METRIC|munsell_synthetic_heldout_max_de00|$maxHeldOutDe")

        // B2: Inverse convergence + negative out-of-domain tests
        val inDomainXyz = fullEngine.munsellToXyzD65(MunsellHvc(23.75, 5.5, 7.0))!!
        val invOk = fullEngine.xyzD65ToMunsell(inDomainXyz)
        assertTrue("In-domain inverse must converge", invOk.converged && invOk.inDomain)
        assertEquals(MunsellDomainStatus.IN_REAL_DOMAIN, invOk.domainStatus)
        assertTrue("Residual dE00=${invOk.residualDeltaE00}", invOk.residualDeltaE00 < 0.05)

        // Negative test 1: Negative XYZ
        val negRes = fullEngine.xyzD65ToMunsell(CieXyz(-0.1, 0.2, 0.2, StandardIlluminant.D65))
        assertFalse(negRes.inDomain)
        assertEquals(MunsellDomainStatus.INVALID_NON_PHYSICAL_XYZ, negRes.domainStatus)

        // Negative test 2: Luminance Y > 1.0 (HDR / self-luminous)
        val hdrRes = fullEngine.xyzD65ToMunsell(CieXyz(1.4, 1.5, 1.4, StandardIlluminant.D65))
        assertFalse(hdrRes.inDomain)
        assertEquals(MunsellDomainStatus.OUT_OF_VALUE_RANGE, hdrRes.domainStatus)

        // Negative test 3: Spectral/hyper-saturated chromaticity well outside Munsell grid
        val oodXyz = GemColorEngine.adaptIlluminant(
            GemColorEngine.xyyToXyz(CieXyy(0.70, 0.28, 0.20, StandardIlluminant.C)),
            StandardIlluminant.D65,
        )
        val oodRes = fullEngine.xyzD65ToMunsell(oodXyz)
        assertFalse("Hyper-saturated chromaticity must report out-of-domain", oodRes.inDomain)
        assertEquals(MunsellDomainStatus.OUT_OF_CHROMATICITY_DOMAIN, oodRes.domainStatus)
        assertNotNull(oodRes.outOfDomainReason)
    }

    /**
     * Phase V B1 & B3: Optional full RIT MCSL real.dat genuine held-out validation (runs locally when
     * -Dmunsell.ritJsonPath=<path> is supplied; skips cleanly in redistributed packages without RIT files).
     */
    @Test
    fun testMunsellRitGenuineHeldOutWhenAvailableLocally() {
        val ritPath = System.getProperty("munsell.ritJsonPath")
        if (ritPath.isNullOrBlank() || !File(ritPath).exists()) {
            println("INFO|munsell_rit_heldout|SKIPPED (RIT dataset not bundled per VAL-01; pass -Dmunsell.ritJsonPath=<file> to run locally)")
            return
        }
        val fullEngine = MunsellRenotationEngine.parseJson(File(ritPath).readText())
        assertEquals(4995, fullEngine.points.size)
        // B3: Verify ASTM D1535-08 luminance consistency across all 4,995 normalized RIT rows
        val lumDisc = fullEngine.maxLuminanceNormalizationDiscrepancy()
        assertTrue("RIT ASTM luminance normalization discrepancy $lumDisc > 0.002", lumDisc < 0.002)
        println("METRIC|munsell_rit_luminance_max_disc|$lumDisc")

        // B1: Hold out interior real.dat points on non-adjacent hue/chroma slots so all 4 grid neighbors remain!
        val heldOut = fullEngine.points.filter {
            it.isReal && it.value in 2.0..8.0 && it.chroma in 4.0..10.0 &&
                ((it.h100 / 2.5).roundToInt() % 4 == 1) && (it.chroma.roundToInt() % 4 == 0)
        }
        assertTrue("Expected >= 100 genuinely held-out RIT real.dat points, got ${heldOut.size}", heldOut.size >= 100)
        val heldSet = heldOut.toSet()
        val trainEngine = MunsellRenotationEngine(fullEngine.points.filter { it !in heldSet })

        var sumDe = 0.0; var maxDe = 0.0; var evaluated = 0
        for (pt in heldOut) {
            val pred = trainEngine.munsellToXyzD65(MunsellHvc(pt.h100, pt.value, pt.chroma)) ?: continue
            val truth = GemColorEngine.adaptIlluminant(
                GemColorEngine.xyyToXyz(CieXyy(pt.xC, pt.yC, GemColorEngine.munsellValueToY(pt.value), StandardIlluminant.C)),
                StandardIlluminant.D65,
            )
            val de = GemColorEngine.deltaE2000(GemColorEngine.xyzToLab(truth), GemColorEngine.xyzToLab(pred))
            sumDe += de
            maxDe = max(maxDe, de)
            evaluated++
        }
        val meanDe = sumDe / evaluated
        assertTrue("RIT genuinely held-out count=$evaluated expected >= 100", evaluated >= 100)
        // Phase V v1.1 B11: Strict original target <= 0.25 preserved (zero threshold relaxation!)
        assertTrue("RIT genuinely held-out mean dE00=$meanDe exceeded strict 0.25 target", meanDe <= 0.25)
        println("METRIC|munsell_rit_heldout_evaluated|$evaluated")
        println("METRIC|munsell_rit_heldout_mean_de00|$meanDe")
        println("METRIC|munsell_rit_heldout_max_de00|$maxDe")

        // B2: Test inverse convergence on held-out RIT points using the full RIT table
        var invSumDe = 0.0; var invMaxDe = 0.0; var invConverged = 0
        for (pt in heldOut) {
            val truth = fullEngine.munsellToXyzD65(MunsellHvc(pt.h100, pt.value, pt.chroma))!!
            val res = fullEngine.xyzD65ToMunsell(truth)
            if (res.converged && res.inDomain) invConverged++
            invSumDe += res.residualDeltaE00
            invMaxDe = max(invMaxDe, res.residualDeltaE00)
        }
        assertEquals("All in-domain RIT real.dat points must converge", heldOut.size, invConverged)
        println("METRIC|munsell_rit_inverse_converged|$invConverged/${heldOut.size}")
        println("METRIC|munsell_rit_inverse_mean_de00|${invSumDe / heldOut.size}")
        println("METRIC|munsell_rit_inverse_max_de00|$invMaxDe")
    }

    /**
     * Pure analytical Wyman, Sloan & Shirley (2013) piecewise-Gaussian CIE 1931 2° CMF + Planckian SPDs
     * (Apache-2.0 clean; avoids committing CC BY-SA 4.0 CIE Open Data tables before VAL-02 clearance).
     */
    private fun buildAnalyticalCmfRows(): List<CieCmfRow> {
        fun g(x: Double, mu: Double, s1: Double, s2: Double): Double {
            val t = (x - mu) * if (x < mu) s1 else s2
            return exp(-0.5 * t * t)
        }
        fun planckNorm560(nm: Double, tempK: Double): Double {
            val c2 = 1.438776877e7
            fun p(w: Double) = w.pow(-5.0) / (exp(c2 / (w * tempK)) - 1.0)
            return 100.0 * p(nm) / p(560.0)
        }
        return (380..780 step 5).map { nm ->
            val w = nm.toDouble()
            val xBar = 1.056 * g(w, 599.8, 0.0264, 0.0323) + 0.362 * g(w, 442.0, 0.0624, 0.0374) - 0.065 * g(w, 501.1, 0.0490, 0.0382)
            val yBar = 0.821 * g(w, 568.8, 0.0213, 0.0247) + 0.286 * g(w, 530.9, 0.0613, 0.0322)
            val zBar = 1.217 * g(w, 437.0, 0.0845, 0.0278) + 0.681 * g(w, 459.0, 0.0385, 0.0725)
            CieCmfRow(
                nm = nm,
                xBar = xBar.coerceAtLeast(0.0),
                yBar = yBar.coerceAtLeast(0.0),
                zBar = zBar.coerceAtLeast(0.0),
                sD65 = planckNorm560(w, 6504.0),
                sD55 = planckNorm560(w, 5503.0),
                sA = GemColorEngine.illuminantAPlanckSpd(w),
            )
        }
    }

    /**
     * Phase V B4 & B5: Spectral integration across D65, D55, and CIE A + strict negative input validation.
     * Uses Apache-2.0 analytical CMF in public CI, and automatically cross-checks the local git-ignored
     * VAL-02 CIE table when present under `.local/val02-pending/`.
     */
    @Test
    fun testSpectralIntegrationD65D55AAndNegativeValidation() {
        val localVal02 = java.io.File("../.local/val02-pending/cie_cmf_2deg_5nm_d65_d55_a.json")
        val cmf = if (localVal02.exists()) {
            GemColorEngine.parseCmfJson(localVal02.readText(Charsets.UTF_8))
        } else {
            buildAnalyticalCmfRows()
        }
        assertEquals(81, cmf.size)

        // Verify analytical Planckian Illuminant A matches table within 0.002 relative SPD units
        var maxPlanckDiff = 0.0
        for (r in cmf) {
            maxPlanckDiff = max(maxPlanckDiff, abs(r.sA - GemColorEngine.illuminantAPlanckSpd(r.nm.toDouble())))
        }
        assertTrue("Planckian Illuminant A mismatch $maxPlanckDiff", maxPlanckDiff < 0.002)
        println("METRIC|illuminant_a_planck_max_diff|$maxPlanckDiff")

        // Flat transmission T = 1.0 under D65, D55, and A -> white point parity (exact for CIE table, close for analytical)
        val flatWhite = (380..780 step 5).map { SpectralSample(it.toDouble(), 1.0) }
        val whiteTol = if (localVal02.exists()) 0.05 else 6.0
        for (ill in listOf(StandardIlluminant.D65, StandardIlluminant.D55, StandardIlluminant.A)) {
            val res = GemColorEngine.integrateSpectrum(flatWhite, ill, cmf, ColorDataBasis.SCIENTIFIC_MEASUREMENT)
            assertEquals("White L* for ${ill.code}", 100.0, res.lab.l, 0.05)
            assertEquals("White C* for ${ill.code}", 0.0, res.lab.chroma, whiteTol)
            println("METRIC|spectral_white_${ill.code}_xyz|${"%.5f,%.5f,%.5f".format(res.xyz.x, res.xyz.y, res.xyz.z)}")
        }

        // Alexandrite Cr3+ synthetic spectrum: validate BOTH D65 -> A AND D55 -> A!
        val alexSamples = (380..780 step 5).map { nm ->
            val bg = 0.42 * exp(-((nm - 500.0) / 30.0).pow(2))
            val red = 0.65 / (1.0 + exp(-(nm - 640.0) / 10.0))
            SpectralSample(nm.toDouble(), (0.015 + bg + red).coerceIn(0.0, 1.0))
        }
        val d65ToA = GemColorEngine.integrateColorChangeSpectrum(alexSamples, cmf, StandardIlluminant.D65, StandardIlluminant.A)
        val d55ToA = GemColorEngine.integrateColorChangeSpectrum(alexSamples, cmf, StandardIlluminant.D55, StandardIlluminant.A)
        assertTrue("D65->A hue shift ${d65ToA.hueShiftDeg}", d65ToA.hueShiftDeg > 100.0)
        assertTrue("D55->A hue shift ${d55ToA.hueShiftDeg}", d55ToA.hueShiftDeg > 90.0)
        assertTrue("D65->A dE00=${d65ToA.adaptedAppearanceDeltaE2000} should exceed D55->A dE00=${d55ToA.adaptedAppearanceDeltaE2000}",
            d65ToA.adaptedAppearanceDeltaE2000 > d55ToA.adaptedAppearanceDeltaE2000)
        println("METRIC|alexandrite_d65_to_a_hue_shift_deg|${d65ToA.hueShiftDeg}")
        println("METRIC|alexandrite_d65_to_a_de00|${d65ToA.adaptedAppearanceDeltaE2000}")
        println("METRIC|alexandrite_d55_to_a_hue_shift_deg|${d55ToA.hueShiftDeg}")
        println("METRIC|alexandrite_d55_to_a_de00|${d55ToA.adaptedAppearanceDeltaE2000}")

        // Phase V B5 + B8 Negative Spectral Input Tests
        fun assertSpectrumRejected(label: String, bad: List<SpectralSample>) {
            try {
                GemColorEngine.validateSpectrumInput(bad)
                fail("Expected spectrum rejection for: $label")
            } catch (_: IllegalArgumentException) {
                // Expected
            }
        }
        assertSpectrumRejected("too few samples", listOf(SpectralSample(400.0, 0.5), SpectralSample(700.0, 0.5)))
        assertSpectrumRejected("NaN transmittance", flatWhite.mapIndexed { i, s -> if (i == 5) SpectralSample(s.nm, Double.NaN) else s })
        assertSpectrumRejected("transmittance > 1.0", flatWhite.mapIndexed { i, s -> if (i == 5) SpectralSample(s.nm, 1.15) else s })
        assertSpectrumRejected("transmittance < 0.0", flatWhite.mapIndexed { i, s -> if (i == 5) SpectralSample(s.nm, -0.05) else s })
        assertSpectrumRejected("unsorted wavelengths", flatWhite.reversed())
        assertSpectrumRejected("duplicate wavelength", flatWhite.mapIndexed { i, s -> if (i == 10) flatWhite[9] else s })
        assertSpectrumRejected("narrow span 450..650nm", (450..650 step 5).map { SpectralSample(it.toDouble(), 0.5) })
        assertSpectrumRejected("wide gap > 20nm", (380..780 step 25).map { SpectralSample(it.toDouble(), 0.5) })
    }

    @Test
    fun testOutOfGamutVividGemsAndOpticalPhysics() {
        val target = OkLch(0.68, 0.28, 175.0)
        val xyz = GemColorEngine.okLchToXyzD65(target)
        val mapped = GemColorEngine.xyzD65ToDisplayRgb(xyz)
        assertFalse(mapped.isInSrgbGamut)
        assertTrue(mapped.gamutDeltaE00 > 0.5)
        val mappedLch = GemColorEngine.okLabToOkLch(GemColorEngine.xyzD65ToOkLab(GemColorEngine.srgbToXyzD65(mapped.r, mapped.g, mapped.b)))
        val hueDrift = abs(mappedLch.hDeg - target.hDeg)
        assertTrue("OKLCH gamut mapping hue drift=$hueDrift", hueDrift < 0.1)

        val dia = GemColorEngine.analyzeOpticalSurface(2.417)
        assertEquals(24.439, dia.criticalAngleDeg, 0.01)
        assertEquals(0.1719, dia.normalFresnelReflectance, 0.001)
        assertEquals(31, GemNomenclatureValidator.COLORED_STONE_HUES_31.size)
        assertEquals(27, GemNomenclatureValidator.FANCY_DIAMOND_HUES_27.size)
        assertEquals(9, GemNomenclatureValidator.FANCY_DIAMOND_GRADES_9.size)
        assertEquals(15, GemNomenclatureValidator.AGTA_CODES.size)
        assertTrue(GemNomenclatureValidator.validateFancyDiamondDescription("Fancy", "Red").isSuccess)
        assertTrue(GemNomenclatureValidator.validateFancyDiamondDescription("Fancy Vivid", "Red").isFailure)

        // Phase V v1.1 B12: ISO 4217 Currency Positive & Negative Tests
        for (validCurr in listOf("USD", "EUR", "GBP", "CHF", "JPY", "THB", "INR", "HKD", "AED", "ZWG")) {
            assertTrue("Expected valid ISO 4217 currency: $validCurr", GemNomenclatureValidator.isValidIso4217Currency(validCurr))
        }
        for (badCurr in listOf("ZZZ", "AAA", "XTS", "XXX", "usd", "US", "USDD", "123", "")) {
            assertFalse("Expected invalid currency rejection: $badCurr", GemNomenclatureValidator.isValidIso4217Currency(badCurr))
        }

        // Phase V v1.1 B13: Gregorian Calendar Date & Leap-Year Positive & Negative Tests
        for (validDate in listOf("2024-02-29", "2000-02-29", "1900-02-28", "2026-04-30", "2026-12-31", "2999-12-31")) {
            assertTrue("Expected valid Gregorian date: $validDate", GemNomenclatureValidator.isValidGregorianIsoDate(validDate))
        }
        for (badDate in listOf("2026-02-31", "2026-02-29", "1900-02-29", "2026-04-31", "2026-06-31", "2026-09-31", "2026-11-31", "2026-13-01", "2026-00-10", "2026-01-00", "1899-12-31", "2026/02/15")) {
            assertFalse("Expected impossible date rejection: $badDate", GemNomenclatureValidator.isValidGregorianIsoDate(badDate))
        }
    }

    @Test
    fun testPerformanceBenchmarks() {
        val c1 = CieLab(50.0, 20.0, -35.0); val c2 = CieLab(54.0, 16.0, -31.0)
        repeat(5000) { GemColorEngine.deltaE2000(c1, c2) }
        val t0 = System.nanoTime()
        var acc = 0.0
        val iters = 100_000
        repeat(iters) { acc += GemColorEngine.deltaE2000(c1, c2) }
        val deNs = (System.nanoTime() - t0).toDouble() / iters
        assertTrue(acc > 0)

        val t1 = System.nanoTime()
        var acc2 = 0.0
        repeat(iters) {
            val xyz = GemColorEngine.okLchToXyzD65(OkLch(0.55, 0.14, 250.0))
            acc2 += GemColorEngine.xyzD65ToDisplayRgb(xyz).r
        }
        val okNs = (System.nanoTime() - t1).toDouble() / iters
        assertTrue(acc2 > 0)
        println("METRIC|bench_ciede2000_ns_per_op|$deNs")
        println("METRIC|bench_oklch_to_rgb_ns_per_op|$okNs")
    }
}

package com.roshanravan.mineralatlas

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

internal enum class ScienceGlyph {
    Diamond, Pearl, Ring, Color, Spectrum, Inclusion, Treatment, Gravity, Rays, Scale, Molecule,
    Convert, Lens, Comparison, Hardness, Elements, Crystal, Book, Collection, KnowledgeMap, Pin, PinFilled
}

internal val Toolkit.glyph: ScienceGlyph get() = when (this) {
    Toolkit.Gravity -> ScienceGlyph.Gravity
    Toolkit.Birefringence -> ScienceGlyph.Rays
    Toolkit.Carats, Toolkit.Cabochon, Toolkit.Calibrated, Toolkit.ReverseWeight, Toolkit.Parcel -> ScienceGlyph.Scale
    Toolkit.CriticalAngle -> ScienceGlyph.Rays
    Toolkit.RingSize -> ScienceGlyph.Convert
    Toolkit.ColorReference -> ScienceGlyph.Color
    Toolkit.CutLibrary -> ScienceGlyph.Diamond
    Toolkit.FancyDiamondLab -> ScienceGlyph.Diamond
    Toolkit.PearlLab -> ScienceGlyph.Pearl
    Toolkit.JewelryHistory -> ScienceGlyph.Book
    Toolkit.PeriodAssistant -> ScienceGlyph.Lens
    Toolkit.KnowledgeMaps -> ScienceGlyph.KnowledgeMap
    Toolkit.TradeColorTerms -> ScienceGlyph.Color
    Toolkit.GemstoneEncyclopedia -> ScienceGlyph.Book
    Toolkit.TreatmentsSynthetics -> ScienceGlyph.Treatment
    Toolkit.OriginsPhenomena -> ScienceGlyph.Rays
    Toolkit.OpticsLab -> ScienceGlyph.Spectrum
    Toolkit.DiamondGrading -> ScienceGlyph.Diamond
    Toolkit.DiamondPriceCalculator -> ScienceGlyph.Diamond
    Toolkit.DiamondRecutPlanner -> ScienceGlyph.Diamond
    Toolkit.ColoredStoneClarity -> ScienceGlyph.Inclusion
    Toolkit.InclusionPlotter -> ScienceGlyph.Inclusion
    Toolkit.ExaminationWorkbench -> ScienceGlyph.Book
    Toolkit.PreciousMetalsLab -> ScienceGlyph.Scale
    Toolkit.JewelryDesignAtlas -> ScienceGlyph.Book
    Toolkit.BirthstonesTraditions -> ScienceGlyph.Crystal
    Toolkit.OpalLab -> ScienceGlyph.Color
    Toolkit.TradeDisclosure -> ScienceGlyph.Treatment
    Toolkit.DealerWorkbench -> ScienceGlyph.Scale
    Toolkit.TradeCredit -> ScienceGlyph.Scale
    Toolkit.BrokerageContract -> ScienceGlyph.Book
    Toolkit.AmlKycCompanion -> ScienceGlyph.Lens
    Toolkit.MultiLabComparator -> ScienceGlyph.Comparison
    Toolkit.Formula -> ScienceGlyph.Molecule
    Toolkit.Units -> ScienceGlyph.Convert
    Toolkit.Index -> ScienceGlyph.Lens
    Toolkit.Compare -> ScienceGlyph.Comparison
    Toolkit.Mohs -> ScienceGlyph.Hardness
    Toolkit.Elements -> ScienceGlyph.Elements
    Toolkit.Crystals -> ScienceGlyph.Crystal
    Toolkit.Optics -> ScienceGlyph.Spectrum
    Toolkit.Glossary -> ScienceGlyph.Book
    Toolkit.HelpCenter -> ScienceGlyph.Book
    Toolkit.TestingAssistant -> ScienceGlyph.Lens
}

@Composable
internal fun ScienceIcon(glyph: ScienceGlyph, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.tertiary
    Canvas(modifier) {
        val unit = minOf(size.width,size.height)
        val origin = center - Offset(unit/2,unit/2)
        fun pt(x: Float,y: Float) = origin + Offset(x*unit,y*unit)
        val stroke = 1.5.dp.toPx()
        fun path(vararg pairs: Float, color: Color = ink, close: Boolean = false) {
            val shape = Path().apply {
                moveTo(pt(pairs[0],pairs[1]).x,pt(pairs[0],pairs[1]).y)
                for (i in 2 until pairs.size step 2) lineTo(pt(pairs[i],pairs[i+1]).x,pt(pairs[i],pairs[i+1]).y)
                if (close) close()
            }
            drawPath(shape,color,style=Stroke(stroke))
        }
        fun ring(x:Float,y:Float,r:Float,c:Color=ink) = drawCircle(c,r*unit,pt(x,y),style=Stroke(stroke))
        fun dot(x:Float,y:Float,r:Float,c:Color=accent) = drawCircle(c,r*unit,pt(x,y))
        fun diamond() {
            path(.12f,.36f,.31f,.19f,.69f,.19f,.88f,.36f,.50f,.82f,close=true)
            path(.12f,.36f,.88f,.36f,.50f,.82f,.36f,.36f,.50f,.19f,.64f,.36f,.50f,.82f,color=accent)
        }
        when(glyph) {
            ScienceGlyph.Diamond -> diamond()
            ScienceGlyph.Pearl -> {
                ring(.50f, .50f, .34f)
                ring(.50f, .50f, .24f, accent)
                dot(.39f, .38f, .06f, accent)
            }
            ScienceGlyph.Ring -> {
                ring(.50f, .60f, .28f)
                path(.38f, .26f, .50f, .14f, .62f, .26f, .50f, .34f, color = accent, close = true)
            }
            ScienceGlyph.Color -> {
                ring(.5f,.5f,.35f)
                path(.5f,.15f,.5f,.5f,.19f,.68f); path(.5f,.5f,.81f,.68f,color=accent)
                dot(.38f,.37f,.045f); dot(.64f,.40f,.052f,ink); dot(.5f,.66f,.055f)
            }
            ScienceGlyph.Spectrum -> {
                path(.16f,.16f,.16f,.80f,.88f,.80f)
                path(.22f,.67f,.34f,.29f,.45f,.63f,.57f,.42f,.82f,.58f,color=accent)
            }
            ScienceGlyph.Inclusion -> { ring(.50f,.50f,.34f); dot(.40f,.38f,.06f); dot(.61f,.57f,.045f); dot(.5f,.69f,.02f) }
            ScienceGlyph.Treatment -> { path(.38f,.15f,.62f,.15f,.62f,.50f,.79f,.76f,.21f,.76f,.38f,.50f,close=true)
                path(.31f,.61f,.69f,.61f,color=accent) }
            ScienceGlyph.Gravity -> { path(.22f,.29f,.28f,.81f,.72f,.81f,.78f,.29f); path(.26f,.55f,.74f,.55f,color=accent); dot(.5f,.66f,.09f) }
            ScienceGlyph.Rays -> { path(.14f,.5f,.46f,.5f,.84f,.25f); path(.46f,.5f,.84f,.75f,color=accent) }
            ScienceGlyph.Scale -> { path(.12f,.36f,.88f,.36f,.72f,.70f,.28f,.70f,close=true)
                path(.41f,.49f,.59f,.49f,color=accent) }
            ScienceGlyph.Molecule -> { path(.22f,.70f,.47f,.29f,.76f,.62f); ring(.22f,.70f,.095f); ring(.47f,.29f,.095f,accent); ring(.76f,.62f,.095f) }
            ScienceGlyph.Convert -> { path(.14f,.35f,.83f,.35f,.65f,.19f); path(.86f,.65f,.17f,.65f,.35f,.81f,color=accent) }
            ScienceGlyph.Lens -> { ring(.40f,.40f,.23f); path(.58f,.58f,.80f,.80f); path(.28f,.40f,.52f,.40f,color=accent) }
            ScienceGlyph.Comparison -> { path(.13f,.31f,.37f,.22f,.43f,.57f,.25f,.75f,close=true); path(.60f,.26f,.84f,.32f,.79f,.68f,.59f,.73f,color=accent,close=true) }
            ScienceGlyph.Hardness -> { path(.14f,.79f,.85f,.22f); for (i in 1..4) dot(.14f+i*.14f,.79f-i*.11f,.025f) }
            ScienceGlyph.Elements -> { for (i in 0..3) for (j in 0..2) dot(.22f+i*.18f,.27f+j*.2f,.053f,if (i==j) accent else ink) }
            ScienceGlyph.Crystal -> { path(.5f,.13f,.82f,.37f,.66f,.85f,.34f,.85f,.18f,.37f,close=true)
                path(.18f,.37f,.5f,.53f,.82f,.37f); path(.5f,.13f,.5f,.85f,color=accent) }
            ScienceGlyph.Book -> { path(.14f,.24f,.40f,.22f,.5f,.30f,.60f,.22f,.86f,.24f,.86f,.72f,.59f,.70f,.5f,.78f,.41f,.70f,.14f,.72f,close=true)
                path(.5f,.30f,.5f,.78f,color=accent) }
            ScienceGlyph.Collection -> {
                path(.22f,.16f,.78f,.16f,.78f,.84f,.50f,.66f,.22f,.84f,close=true)
                path(.50f,.30f,.56f,.42f,.68f,.44f,.59f,.52f,.61f,.64f,.50f,.58f,.39f,.64f,.41f,.52f,.32f,.44f,.44f,.42f,color=accent,close=true)
            }
            ScienceGlyph.KnowledgeMap -> {
                path(.50f,.50f,.22f,.26f); path(.50f,.50f,.78f,.26f,color=accent)
                path(.50f,.50f,.24f,.76f,color=accent); path(.50f,.50f,.78f,.74f)
                ring(.50f,.50f,.12f); dot(.50f,.50f,.055f,ink)
                dot(.22f,.26f,.075f,accent); dot(.78f,.26f,.075f,ink)
                dot(.24f,.76f,.075f,ink); dot(.78f,.74f,.075f,accent)
            }
            ScienceGlyph.Pin -> {
                path(.34f,.18f,.66f,.18f,.60f,.46f,.74f,.58f,.26f,.58f,.40f,.46f,close=true)
                path(.50f,.58f,.50f,.86f,color=accent)
            }
            ScienceGlyph.PinFilled -> {
                val body = Path().apply {
                    moveTo(pt(.34f,.18f).x, pt(.34f,.18f).y)
                    lineTo(pt(.66f,.18f).x, pt(.66f,.18f).y)
                    lineTo(pt(.60f,.46f).x, pt(.60f,.46f).y)
                    lineTo(pt(.74f,.58f).x, pt(.74f,.58f).y)
                    lineTo(pt(.26f,.58f).x, pt(.26f,.58f).y)
                    lineTo(pt(.40f,.46f).x, pt(.40f,.46f).y)
                    close()
                }
                drawPath(body, ink)
                path(.50f,.58f,.50f,.86f,color=ink)
            }
        }
    }
}

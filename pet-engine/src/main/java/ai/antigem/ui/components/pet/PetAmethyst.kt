package ai.antigem.ui.components.pet

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.cos
import kotlin.math.sin

/** Amethyst Spirit: faceted floating crystal mascot with orbiting shard crown. Signature move: Crystal Burst. */
internal class AmethystArt(d: Float, palette: Int) : PetArt(d) {
    private val body: List<Color>
    private val facet: Color
    private val ink: Color
    private val glow: Color

    init {
        when (palette) {
            1 -> { body = listOf(Color(0xFFFFD6EC), Color(0xFFF472B6), Color(0xFFBE185D)); facet = Color(0xFFFFF1F8); ink = Color(0xFF500724); glow = Color(0xFFFDE047) }
            2 -> { body = listOf(Color(0xFFCFFAFE), Color(0xFF38BDF8), Color(0xFF1D4ED8)); facet = Color(0xFFE0F2FE); ink = Color(0xFF0C2340); glow = Color(0xFFA5F3FC) }
            3 -> { body = listOf(Color(0xFFFEF3C7), Color(0xFFD9B671), Color(0xFF6B21A8)); facet = Color(0xFFFFFBEB); ink = Color(0xFF1E1036); glow = Color(0xFFFFF3D1) }
            else -> { body = listOf(Color(0xFFE9D5FF), Color(0xFFA855F7), Color(0xFF581C87)); facet = Color(0xFFF5F3FF); ink = Color(0xFF2E1065); glow = Color(0xFFE9D5FF) }
        }
    }

    override val face = FaceSpec(eyeY = -0.06f, mouthY = 0.28f, ink = ink, cheek = Color(0xFFF472B6))
    override val starColor = glow
    override val bobScale = 1.35f
    override val shadowAlpha = 0.65f

    private val crystalBody = Path().apply {
        moveTo(0f, -1.18f * r)
        lineTo(0.88f * r, -0.32f * r)
        lineTo(0.76f * r, 0.56f * r)
        lineTo(0f, 1.06f * r)
        lineTo(-0.76f * r, 0.56f * r)
        lineTo(-0.88f * r, -0.32f * r)
        close()
    }
    private val topFacet = Path().apply {
        moveTo(0f, -1.18f * r)
        lineTo(0.42f * r, -0.44f * r)
        lineTo(0f, -0.25f * r)
        lineTo(-0.42f * r, -0.44f * r)
        close()
    }
    private val bodyBrush = Brush.verticalGradient(colors = body, startY = -1.2f * r, endY = 1.1f * r)

    override val specialDur = 1.6f

    override fun specialMood(s: PetSim): Mood = Mood.EXCITED

    override fun specialStart(s: PetSim) {
        s.say(s.lines.special(), 1.6f)
        s.jump(260f)
    }

    override fun specialTick(s: PetSim, prev: Float, t: Float) {
        if (crossed(prev, t, 0.35f)) {
            s.light()
            for (i in 0 until 10) {
                val a = i * PI_F / 5f
                s.fx(FX_GLINT, s.x, s.y + s.hop, cos(a) * 185f, sin(a) * 185f, 0.85f, 5.5f, drag = 2.4f, spin = 300f)
            }
        }
        if (crossed(prev, t, 0.9f)) s.burst(P_SPARKLE, 7)
    }

    override fun crumbs(s: PetSim) {
        s.fxBurst(FX_GLINT, 5, s.x, s.y + s.hop, 95f, 0.55f, 3.2f)
    }

    override fun DrawScope.drawTreat() {
        drawPath(star, Color(0xFFC084FC))
        drawPath(star, ink, style = unitOutline)
    }

    override fun DrawScope.drawCharacter(s: PetSim, mood: Mood) {
        val t = s.animT
        // Orbiting crystal shards behind/around
        for (i in 0..2) {
            val ang = t * 2.2f + i * 2.094f
            val sx = cos(ang) * 1.15f * r
            val sy = -0.75f * r + sin(ang) * 0.22f * r
            withTransform({ translate(sx, sy); rotate(ang * 30f) }) {
                drawOval(glow.copy(alpha = 0.85f), topLeft = Offset(-0.11f * r, -0.18f * r), size = Size(0.22f * r, 0.36f * r))
                drawOval(ink, topLeft = Offset(-0.11f * r, -0.18f * r), size = Size(0.22f * r, 0.36f * r), style = thinStroke)
            }
        }
        drawPath(crystalBody, bodyBrush)
        if (mood == Mood.ANGRY) drawPath(crystalBody, Color(0xFFFF3B3B).copy(alpha = 0.25f))
        drawPath(topFacet, facet.copy(alpha = 0.42f))
        drawPath(crystalBody, ink, style = outlineStroke)
        drawFace(s, this@AmethystArt, mood)
    }
}

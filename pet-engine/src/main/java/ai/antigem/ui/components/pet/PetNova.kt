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

/** Nova: celestial star-owl with fluttering wings & golden crest. Signature move: Starlight Flap. */
internal class NovaArt(d: Float, palette: Int) : PetArt(d) {
    private val body: List<Color>
    private val belly: Color
    private val wing: Color
    private val ink: Color
    private val crest: Color

    init {
        when (palette) {
            1 -> { body = listOf(Color(0xFFC4B5FD), Color(0xFF7C3AED), Color(0xFF4C1D95)); belly = Color(0xFFF5F3FF); wing = Color(0xFF5B21B6); ink = Color(0xFF2E1065); crest = Color(0xFFFDE047) }
            2 -> { body = listOf(Color(0xFFE0F2FE), Color(0xFF7DD3FC), Color(0xFF0284C7)); belly = Color(0xFFFFFFFF); wing = Color(0xFF0369A1); ink = Color(0xFF0C4A6E); crest = Color(0xFFBAE6FD) }
            3 -> { body = listOf(Color(0xFFFCE7F3), Color(0xFFF472B6), Color(0xFFDB2777)); belly = Color(0xFFFFF1F2); wing = Color(0xFFBE185D); ink = Color(0xFF500724); crest = Color(0xFFFDE68A) }
            else -> { body = listOf(Color(0xFFFEF3C7), Color(0xFFD9B671), Color(0xFF92400E)); belly = Color(0xFFFFFBEB); wing = Color(0xFF78350F); ink = Color(0xFF451A03); crest = Color(0xFFFFF3D1) }
        }
    }

    override val face = FaceSpec(eyeY = -0.14f, mouthY = 0.24f, ink = ink, cheek = Color(0xFFFDA4AF))
    override val starColor = crest
    override val bobScale = 1.15f

    private val bodyBrush = Brush.verticalGradient(colors = body, startY = -r, endY = r)

    override val specialDur = 1.5f
    override fun specialMood(s: PetSim): Mood = Mood.EXCITED

    override fun specialStart(s: PetSim) {
        s.say(s.lines.special(), 1.5f)
        s.jump(310f)
    }

    override fun specialTick(s: PetSim, prev: Float, t: Float) {
        if (crossed(prev, t, 0.25f) || crossed(prev, t, 0.65f)) {
            s.light()
            s.burst(P_SPARKLE, 5)
        }
    }

    override fun crumbs(s: PetSim) {
        s.fxBurst(FX_GLINT, 4, s.x, s.y + s.hop, 90f, 0.5f, 3f)
    }

    override fun DrawScope.drawTreat() {
        drawPath(star, Color(0xFFFDE047))
        drawPath(star, ink, style = unitOutline)
    }

    override fun DrawScope.drawCharacter(s: PetSim, mood: Mood) {
        val flap = if (s.trick == Trick.SPECIAL) sin(s.animT * 24f) * 32f else sin(s.animT * 4f) * 8f
        // Wings
        for (side in 0..1) {
            val sgn = if (side == 0) -1f else 1f
            withTransform({ translate(sgn * 0.88f * r, 0.12f * r); rotate(sgn * flap) }) {
                drawOval(wing, topLeft = Offset(-0.28f * r, -0.35f * r), size = Size(0.56f * r, 0.72f * r))
                drawOval(ink, topLeft = Offset(-0.28f * r, -0.35f * r), size = Size(0.56f * r, 0.72f * r), style = outlineStroke)
            }
        }
        drawFeet(s, this@NovaArt, Color(0xFFF59E0B), ink)
        // Ear tufts
        for (side in 0..1) {
            val sgn = if (side == 0) -1f else 1f
            withTransform({ translate(sgn * 0.55f * r, -0.82f * r); rotate(sgn * 25f) }) {
                drawOval(wing, topLeft = Offset(-0.2f * r, -0.3f * r), size = Size(0.4f * r, 0.5f * r))
                drawOval(ink, topLeft = Offset(-0.2f * r, -0.3f * r), size = Size(0.4f * r, 0.5f * r), style = thinStroke)
            }
        }
        // Round owl body
        drawOval(bodyBrush, topLeft = Offset(-0.95f * r, -0.98f * r), size = Size(1.9f * r, 1.96f * r))
        drawOval(belly.copy(alpha = 0.88f), topLeft = Offset(-0.56f * r, 0.1f * r), size = Size(1.12f * r, 0.8f * r))
        drawOval(ink, topLeft = Offset(-0.95f * r, -0.98f * r), size = Size(1.9f * r, 1.96f * r), style = outlineStroke)
        // Forehead star crest
        unit(0f, -0.66f * r, 0.16f * r) {
            drawPath(star, crest)
            drawPath(star, ink, style = unitOutline)
        }
        drawFace(s, this@NovaArt, mood)
    }
}

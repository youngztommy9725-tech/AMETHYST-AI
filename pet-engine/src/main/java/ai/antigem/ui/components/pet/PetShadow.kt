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

/** Kuro: sleek midnight obsidian cyber-wolf/cat with scarf & glowing ears. Signature move: Shadow Dash. */
internal class ShadowArt(d: Float, palette: Int) : PetArt(d) {
    private val body: List<Color>
    private val earInner: Color
    private val scarf: Color
    private val ink: Color

    init {
        when (palette) {
            1 -> { body = listOf(Color(0xFF3B1D5E), Color(0xFF1F1035), Color(0xFF0E071A)); earInner = Color(0xFFC084FC); scarf = Color(0xFFA855F7); ink = Color(0xFF090412) }
            2 -> { body = listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF475569)); earInner = Color(0xFF38BDF8); scarf = Color(0xFF0EA5E9); ink = Color(0xFF0F172A) }
            3 -> { body = listOf(Color(0xFF2C1622), Color(0xFF170B12), Color(0xFF0B0508)); earInner = Color(0xFFFB7185); scarf = Color(0xFFE11D48); ink = Color(0xFF050204) }
            else -> { body = listOf(Color(0xFF2D2A3A), Color(0xFF181622), Color(0xFF0C0B12)); earInner = Color(0xFFD8B4FE); scarf = Color(0xFF9333EA); ink = Color(0xFF050409) }
        }
    }

    override val face = FaceSpec(eyeY = -0.08f, mouthY = 0.28f, animalMouth = true, ink = ink, pupil = Color(0xFFF5F3FF), cheek = Color(0xFFC084FC))
    override val starColor = earInner

    private val bodyPath = Path().apply {
        moveTo(0f, -0.95f * r)
        cubicTo(0.75f * r, -0.95f * r, 1.02f * r, -0.35f * r, 0.98f * r, 0.25f * r)
        cubicTo(0.95f * r, 0.78f * r, 0.58f * r, 0.98f * r, 0f, 0.98f * r)
        cubicTo(-0.58f * r, 0.98f * r, -0.95f * r, 0.78f * r, -0.98f * r, 0.25f * r)
        cubicTo(-1.02f * r, -0.35f * r, -0.75f * r, -0.95f * r, 0f, -0.95f * r)
        close()
    }
    private val leftEar = Path().apply {
        moveTo(-0.78f * r, -0.58f * r)
        lineTo(-0.92f * r, -1.32f * r)
        lineTo(-0.26f * r, -0.88f * r)
        close()
    }
    private val rightEar = Path().apply {
        moveTo(0.78f * r, -0.58f * r)
        lineTo(0.92f * r, -1.32f * r)
        lineTo(0.26f * r, -0.88f * r)
        close()
    }
    private val bodyBrush = Brush.verticalGradient(colors = body, startY = -r, endY = r)

    override val specialDur = 1.4f
    override fun specialMood(s: PetSim): Mood = Mood.PROUD

    override fun specialStart(s: PetSim) {
        s.say(s.lines.special(), 1.5f)
        s.jump(290f)
    }

    override fun specialTick(s: PetSim, prev: Float, t: Float) {
        if (crossed(prev, t, 0.3f) || crossed(prev, t, 0.7f)) {
            s.light()
            s.fxBurst(FX_GLINT, 5, s.x, s.y + s.hop, 140f, 0.6f, 4f)
        }
    }

    override fun crumbs(s: PetSim) {
        s.fxBurst(FX_GLINT, 4, s.x, s.y + s.hop, 85f, 0.45f, 3f)
    }

    override fun DrawScope.drawTreat() {
        drawOval(Color(0xFFFB923C), topLeft = Offset(-0.45f, -0.25f), size = Size(0.9f, 0.5f))
        drawOval(ink, topLeft = Offset(-0.45f, -0.25f), size = Size(0.9f, 0.5f), style = unitOutline)
    }

    override fun DrawScope.drawCharacter(s: PetSim, mood: Mood) {
        val wag = sin(s.animT * 5.5f) * 16f
        // Wagging tail behind
        withTransform({ translate(0.75f * r, 0.55f * r); rotate(wag) }) {
            drawOval(body[1], topLeft = Offset(0f, -0.2f * r), size = Size(0.68f * r, 0.34f * r))
            drawOval(ink, topLeft = Offset(0f, -0.2f * r), size = Size(0.68f * r, 0.34f * r), style = outlineStroke)
        }
        drawFeet(s, this@ShadowArt, body[1], ink)
        drawPath(leftEar, body[0]); drawPath(leftEar, ink, style = outlineStroke)
        drawPath(rightEar, body[0]); drawPath(rightEar, ink, style = outlineStroke)
        drawCircle(earInner.copy(alpha = 0.7f), radius = 0.14f * r, center = Offset(-0.66f * r, -0.92f * r))
        drawCircle(earInner.copy(alpha = 0.7f), radius = 0.14f * r, center = Offset(0.66f * r, -0.92f * r))

        drawPath(bodyPath, bodyBrush)
        if (mood == Mood.ANGRY) drawPath(bodyPath, Color(0xFFFF3B3B).copy(alpha = 0.25f))
        drawPath(bodyPath, ink, style = outlineStroke)
        // Scarf band
        drawOval(scarf, topLeft = Offset(-0.76f * r, 0.55f * r), size = Size(1.52f * r, 0.32f * r))
        drawOval(ink, topLeft = Offset(-0.76f * r, 0.55f * r), size = Size(1.52f * r, 0.32f * r), style = thinStroke)
        drawFace(s, this@ShadowArt, mood)
    }
}

package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.StickmanPreset
import com.example.ui.theme.CombatCrimson
import com.example.ui.theme.OptimalGreen
import com.example.ui.theme.StrikingCyan
import com.example.ui.theme.TacticalAmber
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight anatomical 2D biomechanical combat demonstration renderer.
 * Zero 3D/video overhead: smooth 60 FPS on budget Android phones with realistic
 * muscle/gear silhouettes, sparring partner context, motion trails, and impact rings.
 */
@Composable
fun StickmanMovePreview(
    presetName: String,
    setupPhase: String,
    executionPhase: String,
    recoveryPhase: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val preset = remember(presetName) {
        StickmanPreset.entries.firstOrNull { it.name == presetName } ?: StickmanPreset.JAB_STRAIGHT
    }
    val frames = remember(preset) { keyframesForPreset(preset) }

    var isPlaying by remember { mutableStateOf(true) }
    var speedMultiplier by remember { mutableFloatStateOf(1.0f) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, speedMultiplier, preset) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val deltaSec = (nowNs - lastNs) / 1_000_000_000f
                    progress = (progress + deltaSec * 0.48f * speedMultiplier) % 1f
                }
                lastNs = nowNs
            }
        }
    }

    val currentPose = remember(progress, frames) {
        val segCount = (frames.size - 1).coerceAtLeast(1)
        val scaled = progress * segCount
        val idx = scaled.toInt().coerceIn(0, segCount - 1)
        val localT = (scaled - idx).coerceIn(0f, 1f)
        lerpPose(frames[idx], frames[idx + 1], localT)
    }

    val phaseIndex = when {
        progress < 0.30f -> 0
        progress < 0.72f -> 1
        else -> 2
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Biomechanical Motion Demo",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = currentPose.activeJointTag,
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalAmber
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = speedMultiplier != 1.0f,
                        onClick = {
                            speedMultiplier = when (speedMultiplier) {
                                1.0f -> 0.5f
                                0.5f -> 1.5f
                                else -> 1.0f
                            }
                        },
                        label = { Text("${speedMultiplier}x") },
                        modifier = Modifier.testTag("stickman_speed_toggle")
                    )
                    FilledTonalIconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.testTag("stickman_play_pause")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause preview" else "Play preview"
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 190.dp else 230.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF070A0F), Color(0xFF0E131D), Color(0xFF06080C))
                        )
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    fun pt(o: Offset) = Offset(o.x * w, o.y * h)

                    // Octagon cage mat floor & subtle cage grid
                    drawLine(
                        color = Color(0xFF202836),
                        start = Offset(w * 0.05f, h * 0.88f),
                        end = Offset(w * 0.95f, h * 0.88f),
                        strokeWidth = 3f
                    )
                    drawLine(
                        color = Color(0xFF171D28),
                        start = Offset(w * 0.14f, h * 0.72f),
                        end = Offset(w * 0.86f, h * 0.72f),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    )

                    // Draw translucent sparring partner / target context first
                    drawPartnerSilhouette(currentPose.partnerPose, w, h)

                    // Fighter ground shadow
                    val footMidX = ((currentPose.lAnkle.x + currentPose.rAnkle.x) * 0.5f) * w
                    drawOval(
                        color = Color.Black.copy(alpha = 0.55f),
                        topLeft = Offset(footMidX - w * 0.14f, h * 0.865f),
                        size = Size(w * 0.28f, h * 0.045f)
                    )

                    // Draw kinetic strike trajectory trail if impact point exists
                    currentPose.impactPoint?.let { imp ->
                        val impPx = pt(imp)
                        val startMark = pt(frames.first().lWrist)
                        drawLine(
                            color = CombatCrimson.copy(alpha = 0.35f),
                            start = Offset((startMark.x + impPx.x) * 0.45f, (startMark.y + impPx.y) * 0.5f),
                            end = impPx,
                            strokeWidth = 5f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f))
                        )
                    }

                    // Draw articulated anatomical fighter
                    drawAnatomicalFighter(
                        pose = currentPose,
                        w = w,
                        h = h
                    )

                    // Impact burst ring at target contact point
                    currentPose.impactPoint?.let { imp ->
                        val c = pt(imp)
                        drawCircle(
                            color = CombatCrimson.copy(alpha = 0.28f),
                            radius = h * 0.09f,
                            center = c
                        )
                        drawCircle(
                            color = TacticalAmber,
                            radius = h * 0.055f,
                            center = c,
                            style = Stroke(width = 3.5f)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = h * 0.02f,
                            center = c
                        )
                    }
                }
            }

            if (!compact) {
                val phases = listOf(
                    "1. Setup" to setupPhase,
                    "2. Execution" to executionPhase,
                    "3. Recovery" to recoveryPhase
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    phases.forEachIndexed { idx, (label, detail) ->
                        val active = idx == phaseIndex
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawAnatomicalFighter(
    pose: PoseFrame,
    w: Float,
    h: Float
) {
    fun pt(o: Offset) = Offset(o.x * w, o.y * h)

    val head = pt(pose.head)
    val neck = pt(pose.neck)
    val ls = pt(pose.lShoulder)
    val rs = pt(pose.rShoulder)
    val le = pt(pose.lElbow)
    val re = pt(pose.rElbow)
    val lw = pt(pose.lWrist)
    val rw = pt(pose.rWrist)
    val lh = pt(pose.lHip)
    val rh = pt(pose.rHip)
    val lk = pt(pose.lKnee)
    val rk = pt(pose.rKnee)
    val la = pt(pose.lAnkle)
    val ra = pt(pose.rAnkle)

    val skinFront = Color(0xFFE7ECF4)
    val skinRear = Color(0xFF93A0B4)
    val shortsColor = Color(0xFF1F2937)
    val shortsTrim = CombatCrimson
    val gloveLead = CombatCrimson
    val gloveRear = Color(0xFFD97706)
    val rashguardRear = Color(0xFF1E293B)
    val rashguardFront = Color(0xFF334155)

    // Rear arm & leg first for realistic depth layering
    drawTaperedLimb(rh, rk, w * 0.030f, w * 0.022f, shortsColor)
    drawTaperedLimb(rk, ra, w * 0.021f, w * 0.013f, skinRear)
    drawFoot(rk, ra, w * 0.028f, skinRear)

    drawTaperedLimb(rs, re, w * 0.022f, w * 0.017f, rashguardRear)
    drawTaperedLimb(re, rw, w * 0.016f, w * 0.012f, skinRear)
    drawMmaGlove(rw, w * 0.024f, gloveRear)

    // Muscular tapered torso polygon (shoulders -> hips)
    val torsoPath = Path().apply {
        moveTo(ls.x, ls.y)
        lineTo(rs.x, rs.y)
        lineTo(rh.x, rh.y)
        lineTo(lh.x, lh.y)
        close()
    }
    drawPath(torsoPath, color = rashguardFront)
    drawPath(torsoPath, color = Color(0xFF475569), style = Stroke(width = 3f, join = StrokeJoin.Round))

    // Fight shorts waist/hip wrap
    val shortsPath = Path().apply {
        val midL = lerpOffset(ls, lh, 0.78f)
        val midR = lerpOffset(rs, rh, 0.78f)
        moveTo(midL.x, midL.y)
        lineTo(midR.x, midR.y)
        lineTo(rh.x, rh.y)
        lineTo(lh.x, lh.y)
        close()
    }
    drawPath(shortsPath, color = shortsColor)
    drawLine(shortsTrim, lh, rh, strokeWidth = 4.5f, cap = StrokeCap.Round)

    // Neck & head with chin contour
    drawTaperedLimb(head, neck, w * 0.014f, w * 0.018f, skinFront)
    drawCircle(color = skinFront, radius = h * 0.068f, center = head)
    drawCircle(color = Color(0xFF1E293B), radius = h * 0.018f, center = Offset(head.x + h * 0.032f, head.y - h * 0.01f))

    // Lead leg (shorts thigh -> shin -> foot)
    drawTaperedLimb(lh, lk, w * 0.032f, w * 0.023f, shortsColor)
    drawTaperedLimb(lk, la, w * 0.022f, w * 0.014f, skinFront)
    drawFoot(lk, la, w * 0.030f, skinFront)

    // Lead arm (bicep -> forearm -> MMA glove)
    drawTaperedLimb(ls, le, w * 0.024f, w * 0.018f, rashguardFront)
    drawTaperedLimb(le, lw, w * 0.017f, w * 0.013f, skinFront)
    drawMmaGlove(lw, w * 0.025f, gloveLead)

    // Subtle joint alignment ring on hips
    drawCircle(color = OptimalGreen.copy(alpha = 0.7f), radius = 5f, center = lh)
}

private fun DrawScope.drawPartnerSilhouette(
    pose: PartnerPose,
    w: Float,
    h: Float
) {
    val ghostBody = StrikingCyan.copy(alpha = 0.22f)
    val ghostStroke = StrikingCyan.copy(alpha = 0.45f)

    fun p(x: Float, y: Float) = Offset(x * w, y * h)

    when (pose) {
        PartnerPose.STANDING_GUARD, PartnerPose.HEAD_SNAP_BACK, PartnerPose.LEG_CHECK_OR_BUCKLE -> {
            val headShiftX = if (pose == PartnerPose.HEAD_SNAP_BACK) 0.04f else 0f
            val legBuckle = if (pose == PartnerPose.LEG_CHECK_OR_BUCKLE) 0.04f else 0f
            val head = p(0.74f + headShiftX, 0.23f)
            val lSh = p(0.70f, 0.34f)
            val rSh = p(0.80f, 0.34f)
            val lHip = p(0.71f, 0.55f)
            val rHip = p(0.79f, 0.55f)
            val lKnee = p(0.66f + legBuckle, 0.71f)
            val lFoot = p(0.65f + legBuckle, 0.87f)
            val rKnee = p(0.83f, 0.72f)
            val rFoot = p(0.86f, 0.87f)
            val guardHand = p(0.64f + headShiftX * 0.5f, 0.30f)

            drawCircle(ghostBody, radius = h * 0.064f, center = head)
            val torso = Path().apply {
                moveTo(lSh.x, lSh.y); lineTo(rSh.x, rSh.y); lineTo(rHip.x, rHip.y); lineTo(lHip.x, lHip.y); close()
            }
            drawPath(torso, color = ghostBody)
            drawPath(torso, color = ghostStroke, style = Stroke(2f))
            drawLine(ghostStroke, lSh, guardHand, strokeWidth = 9f, cap = StrokeCap.Round)
            drawLine(ghostStroke, lHip, lKnee, strokeWidth = 11f, cap = StrokeCap.Round)
            drawLine(ghostStroke, lKnee, lFoot, strokeWidth = 9f, cap = StrokeCap.Round)
            drawLine(ghostStroke, rHip, rKnee, strokeWidth = 11f, cap = StrokeCap.Round)
            drawLine(ghostStroke, rKnee, rFoot, strokeWidth = 9f, cap = StrokeCap.Round)
        }
        PartnerPose.LEVEL_DROP_TAKEN_DOWN -> {
            // Partner falling backward at 45 degrees
            val head = p(0.84f, 0.34f)
            val sh = p(0.77f, 0.44f)
            val hip = p(0.68f, 0.62f)
            val knee = p(0.75f, 0.75f)
            val foot = p(0.84f, 0.87f)
            drawCircle(ghostBody, radius = h * 0.062f, center = head)
            drawLine(ghostStroke, sh, hip, strokeWidth = 22f, cap = StrokeCap.Round)
            drawLine(ghostStroke, hip, knee, strokeWidth = 12f, cap = StrokeCap.Round)
            drawLine(ghostStroke, knee, foot, strokeWidth = 9f, cap = StrokeCap.Round)
        }
        PartnerPose.THROWN_OVER_HIP -> {
            // Partner elevated horizontally across thrower's hip
            val head = p(0.55f, 0.24f)
            val sh = p(0.63f, 0.30f)
            val hip = p(0.73f, 0.42f)
            val foot = p(0.86f, 0.56f)
            drawCircle(ghostBody, radius = h * 0.058f, center = head)
            drawLine(ghostStroke, sh, hip, strokeWidth = 20f, cap = StrokeCap.Round)
            drawLine(ghostStroke, hip, foot, strokeWidth = 11f, cap = StrokeCap.Round)
        }
        PartnerPose.PARTNER_SHOOTING -> {
            // Low shooter trying double-leg under sprawler
            val head = p(0.58f, 0.54f)
            val sh = p(0.64f, 0.58f)
            val hip = p(0.78f, 0.68f)
            val knee = p(0.66f, 0.84f)
            val foot = p(0.86f, 0.86f)
            drawCircle(ghostBody, radius = h * 0.058f, center = head)
            drawLine(ghostStroke, sh, hip, strokeWidth = 20f, cap = StrokeCap.Round)
            drawLine(ghostStroke, sh, knee, strokeWidth = 10f, cap = StrokeCap.Round)
            drawLine(ghostStroke, hip, foot, strokeWidth = 10f, cap = StrokeCap.Round)
        }
        PartnerPose.GROUNDED_BACK_CONTROL -> {
            val head = p(0.54f, 0.44f)
            val sh = p(0.50f, 0.52f)
            val hip = p(0.49f, 0.74f)
            val knee = p(0.64f, 0.77f)
            val foot = p(0.76f, 0.86f)
            drawCircle(ghostBody, radius = h * 0.060f, center = head)
            drawLine(ghostStroke, sh, hip, strokeWidth = 22f, cap = StrokeCap.Round)
            drawLine(ghostStroke, hip, knee, strokeWidth = 12f, cap = StrokeCap.Round)
            drawLine(ghostStroke, knee, foot, strokeWidth = 9f, cap = StrokeCap.Round)
        }
        PartnerPose.GROUNDED_ARMBAR, PartnerPose.GROUNDED_BOTTOM -> {
            val head = p(0.73f, 0.78f)
            val sh = p(0.65f, 0.80f)
            val hip = p(0.52f, 0.83f)
            val trappedArm = p(0.46f, 0.62f)
            drawCircle(ghostBody, radius = h * 0.058f, center = head)
            drawLine(ghostStroke, sh, hip, strokeWidth = 22f, cap = StrokeCap.Round)
            if (pose == PartnerPose.GROUNDED_ARMBAR) {
                drawLine(ghostStroke, sh, trappedArm, strokeWidth = 10f, cap = StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawTaperedLimb(
    start: Offset,
    end: Offset,
    startRadius: Float,
    endRadius: Float,
    color: Color
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val angle = atan2(dy, dx)
    val perpX = -sin(angle)
    val perpY = cos(angle)

    val path = Path().apply {
        moveTo(start.x + perpX * startRadius, start.y + perpY * startRadius)
        lineTo(end.x + perpX * endRadius, end.y + perpY * endRadius)
        lineTo(end.x - perpX * endRadius, end.y - perpY * endRadius)
        lineTo(start.x - perpX * startRadius, start.y - perpY * startRadius)
        close()
    }
    drawPath(path, color = color)
    drawCircle(color = color, radius = startRadius, center = start)
    drawCircle(color = color, radius = endRadius, center = end)
}

private fun DrawScope.drawMmaGlove(center: Offset, radius: Float, color: Color) {
    drawCircle(color = color, radius = radius, center = center)
    drawCircle(
        color = Color.White.copy(alpha = 0.28f),
        radius = radius * 0.55f,
        center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f)
    )
}

private fun DrawScope.drawFoot(knee: Offset, ankle: Offset, footLen: Float, color: Color) {
    val dirX = if (ankle.x >= knee.x) 1f else -0.4f
    val toe = Offset(ankle.x + footLen * dirX, ankle.y + footLen * 0.15f)
    drawLine(color = color, start = ankle, end = toe, strokeWidth = footLen * 0.42f, cap = StrokeCap.Round)
}

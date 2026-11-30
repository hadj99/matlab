package com.example.pose

import android.graphics.PointF
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.data.model.PoseFeedback
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.atan2

data class NormalizedSkeleton(
    val points: Map<Int, PointF>,
    val bones: List<Pair<Int, Int>>
)

/**
 * Low-spec optimized ML Kit Pose Analyzer.
 * Caps analysis at ~18 FPS (or ~10 FPS in Low-Power mode), drops frames automatically if inference
 * is still busy, and evaluates MMA posture mechanics (guard height, knee bend, torso lean, extension).
 */
class PoseFormAnalyzer(
    private val moveCategory: String,
    private val moveName: String,
    private val isFrontCamera: () -> Boolean,
    private val isLowPowerMode: () -> Boolean,
    private val onResult: (PoseFeedback, NormalizedSkeleton?) -> Unit
) : ImageAnalysis.Analyzer {

    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
    )

    private val isBusy = AtomicBoolean(false)
    private var lastFrameMs = 0L
    private var fpsWindowStartMs = 0L
    private var fpsFrameCount = 0
    private var currentFps = 0

    private val boneConnections = listOf(
        PoseLandmark.LEFT_SHOULDER to PoseLandmark.RIGHT_SHOULDER,
        PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_ELBOW,
        PoseLandmark.LEFT_ELBOW to PoseLandmark.LEFT_WRIST,
        PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_ELBOW,
        PoseLandmark.RIGHT_ELBOW to PoseLandmark.RIGHT_WRIST,
        PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_HIP,
        PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_HIP,
        PoseLandmark.LEFT_HIP to PoseLandmark.RIGHT_HIP,
        PoseLandmark.LEFT_HIP to PoseLandmark.LEFT_KNEE,
        PoseLandmark.LEFT_KNEE to PoseLandmark.LEFT_ANKLE,
        PoseLandmark.RIGHT_HIP to PoseLandmark.RIGHT_KNEE,
        PoseLandmark.RIGHT_KNEE to PoseLandmark.RIGHT_ANKLE
    )

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val nowMs = System.currentTimeMillis()
        val minIntervalMs = if (isLowPowerMode()) 100L else 55L // 10 FPS low-power / ~18 FPS normal

        if (nowMs - lastFrameMs < minIntervalMs || !isBusy.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            isBusy.set(false)
            imageProxy.close()
            return
        }

        lastFrameMs = nowMs
        val rotation = imageProxy.imageInfo.rotationDegrees
        val rotatedW = if (rotation == 90 || rotation == 270) imageProxy.height.toFloat() else imageProxy.width.toFloat()
        val rotatedH = if (rotation == 90 || rotation == 270) imageProxy.width.toFloat() else imageProxy.height.toFloat()

        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
        detector.process(inputImage)
            .addOnSuccessListener { pose ->
                fpsFrameCount++
                if (fpsWindowStartMs == 0L) fpsWindowStartMs = nowMs
                val elapsed = nowMs - fpsWindowStartMs
                if (elapsed >= 1000L) {
                    currentFps = ((fpsFrameCount * 1000L) / elapsed).toInt()
                    fpsFrameCount = 0
                    fpsWindowStartMs = nowMs
                }

                val feedback = evaluateMmaForm(pose)
                val skeleton = if (isLowPowerMode()) null else buildNormalizedSkeleton(pose, rotatedW, rotatedH)
                onResult(feedback.copy(fps = currentFps), skeleton)
            }
            .addOnFailureListener {
                onResult(
                    PoseFeedback(
                        score = 0,
                        statusLabel = "Tracking paused",
                        correctiveCue = "Ensure good lighting and full upper/lower body visibility.",
                        fps = currentFps
                    ),
                    null
                )
            }
            .addOnCompleteListener {
                isBusy.set(false)
                imageProxy.close()
            }
    }

    private fun buildNormalizedSkeleton(pose: Pose, width: Float, height: Float): NormalizedSkeleton? {
        if (width <= 0f || height <= 0f) return null
        val mirror = isFrontCamera()
        val map = mutableMapOf<Int, PointF>()
        for (lm in pose.allPoseLandmarks) {
            if (lm.inFrameLikelihood < 0.45f) continue
            val nx = (lm.position.x / width).coerceIn(0f, 1f)
            val ny = (lm.position.y / height).coerceIn(0f, 1f)
            map[lm.landmarkType] = PointF(if (mirror) 1f - nx else nx, ny)
        }
        return if (map.isEmpty()) null else NormalizedSkeleton(map, boneConnections)
    }

    private fun evaluateMmaForm(pose: Pose): PoseFeedback {
        val lShoulder = pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER)
        val rShoulder = pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER)
        val lElbow = pose.getPoseLandmark(PoseLandmark.LEFT_ELBOW)
        val rElbow = pose.getPoseLandmark(PoseLandmark.RIGHT_ELBOW)
        val lWrist = pose.getPoseLandmark(PoseLandmark.LEFT_WRIST)
        val rWrist = pose.getPoseLandmark(PoseLandmark.RIGHT_WRIST)
        val lHip = pose.getPoseLandmark(PoseLandmark.LEFT_HIP)
        val rHip = pose.getPoseLandmark(PoseLandmark.RIGHT_HIP)
        val lKnee = pose.getPoseLandmark(PoseLandmark.LEFT_KNEE)
        val rKnee = pose.getPoseLandmark(PoseLandmark.RIGHT_KNEE)
        val lAnkle = pose.getPoseLandmark(PoseLandmark.LEFT_ANKLE)
        val rAnkle = pose.getPoseLandmark(PoseLandmark.RIGHT_ANKLE)

        if (lShoulder == null || rShoulder == null || lWrist == null || rWrist == null) {
            return PoseFeedback(
                score = 0,
                statusLabel = "Step back into frame",
                correctiveCue = "Keep head, shoulders, and wrists visible in camera view."
            )
        }

        var score = 100
        val cues = mutableListOf<String>()
        var repDetected = false

        val avgShoulderY = (lShoulder.position.y + rShoulder.position.y) / 2f
        val torsoHeight = if (lHip != null && rHip != null) {
            abs(((lHip.position.y + rHip.position.y) / 2f) - avgShoulderY).coerceAtLeast(40f)
        } else 120f

        // Check guard hand elevation (smaller Y = higher in image)
        val leftGuardHigh = lWrist.position.y <= lShoulder.position.y + torsoHeight * 0.18f
        val rightGuardHigh = rWrist.position.y <= rShoulder.position.y + torsoHeight * 0.18f

        if (!leftGuardHigh && !rightGuardHigh) {
            score -= 28
            cues.add("Raise both guard hands up to cheek/eyebrow level.")
        } else if (!leftGuardHigh || !rightGuardHigh) {
            // One hand may be extending for a punch; check elbow extension
            val lAngle = if (lElbow != null) jointAngle(lShoulder, lElbow, lWrist) else 90.0
            val rAngle = if (rElbow != null) jointAngle(rShoulder, rElbow, rWrist) else 90.0
            if (lAngle > 145.0 || rAngle > 145.0) {
                repDetected = true
                cues.add("Good extension! Keep non-punching hand glued to your jaw.")
            } else {
                score -= 15
                cues.add("Keep your non-striking hand high protecting your chin.")
            }
        }

        // Category-specific checks
        when (moveCategory) {
            "Kick", "Knee" -> {
                if (lHip != null && lKnee != null && lAnkle != null && rHip != null && rKnee != null && rAnkle != null) {
                    val lKneeRaise = lHip.position.y - lKnee.position.y
                    val rKneeRaise = rHip.position.y - rKnee.position.y
                    if (lKneeRaise > 15f || rKneeRaise > 15f) {
                        repDetected = true
                        cues.add("Nice chamber lift! Pivot your standing foot and keep guard tight.")
                    } else {
                        cues.add("Chamber knee higher and pivot standing hip through the target.")
                    }
                }
            }
            "Takedown", "Throw", "Defense/Escape" -> {
                if (lHip != null && lKnee != null && lAnkle != null) {
                    val kneeBend = jointAngle(lHip, lKnee, lAnkle)
                    if (kneeBend < 135.0) {
                        repDetected = true
                        cues.add("Strong athletic knee bend! Keep head up and back straight.")
                    } else {
                        score -= 14
                        cues.add("Drop hips lower by bending knees—don't bend at the waist.")
                    }
                }
            }
            else -> {
                if (lHip != null && lKnee != null && lAnkle != null) {
                    val kneeBend = jointAngle(lHip, lKnee, lAnkle)
                    if (kneeBend > 172.0) {
                        score -= 10
                        cues.add("Soften your knees slightly for athletic balance.")
                    }
                }
            }
        }

        val finalScore = score.coerceIn(35, 100)
        val status = when {
            finalScore >= 88 -> "Locked In ($moveName)"
            finalScore >= 70 -> "Adjust Posture"
            else -> "Guard / Base Alert"
        }
        val cueText = cues.firstOrNull() ?: "Crisp stance! Maintain chin tuck and rhythmic breathing."
        return PoseFeedback(
            score = finalScore,
            statusLabel = status,
            correctiveCue = cueText,
            repDetected = repDetected
        )
    }

    private fun jointAngle(a: PoseLandmark, b: PoseLandmark, c: PoseLandmark): Double {
        val rad = atan2(
            (c.position.y - b.position.y).toDouble(),
            (c.position.x - b.position.x).toDouble()
        ) - atan2(
            (a.position.y - b.position.y).toDouble(),
            (a.position.x - b.position.x).toDouble()
        )
        var deg = abs(Math.toDegrees(rad))
        if (deg > 180.0) deg = 360.0 - deg
        return deg
    }

    fun close() {
        detector.close()
    }
}

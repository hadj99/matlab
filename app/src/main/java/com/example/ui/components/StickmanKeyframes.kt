package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import com.example.data.model.StickmanPreset

internal data class PoseFrame(
    val head: Offset,
    val neck: Offset,
    val lShoulder: Offset,
    val rShoulder: Offset,
    val lElbow: Offset,
    val rElbow: Offset,
    val lWrist: Offset,
    val rWrist: Offset,
    val lHip: Offset,
    val rHip: Offset,
    val lKnee: Offset,
    val rKnee: Offset,
    val lAnkle: Offset,
    val rAnkle: Offset,
    val activeJointTag: String = "",
    val impactPoint: Offset? = null,
    val partnerPose: PartnerPose = PartnerPose.STANDING_GUARD
)

internal enum class PartnerPose {
    STANDING_GUARD,
    HEAD_SNAP_BACK,
    LEG_CHECK_OR_BUCKLE,
    LEVEL_DROP_TAKEN_DOWN,
    THROWN_OVER_HIP,
    GROUNDED_BACK_CONTROL,
    GROUNDED_ARMBAR,
    GROUNDED_BOTTOM,
    PARTNER_SHOOTING
}

internal fun lerpOffset(a: Offset, b: Offset, t: Float): Offset =
    Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

internal fun easeInOut(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return if (x < 0.5f) 4f * x * x * x else 1f - ((-2f * x + 2f) * (-2f * x + 2f) * (-2f * x + 2f)) / 2f
}

internal fun lerpPose(a: PoseFrame, b: PoseFrame, rawT: Float): PoseFrame {
    val t = easeInOut(rawT)
    return PoseFrame(
        head = lerpOffset(a.head, b.head, t),
        neck = lerpOffset(a.neck, b.neck, t),
        lShoulder = lerpOffset(a.lShoulder, b.lShoulder, t),
        rShoulder = lerpOffset(a.rShoulder, b.rShoulder, t),
        lElbow = lerpOffset(a.lElbow, b.lElbow, t),
        rElbow = lerpOffset(a.rElbow, b.rElbow, t),
        lWrist = lerpOffset(a.lWrist, b.lWrist, t),
        rWrist = lerpOffset(a.rWrist, b.rWrist, t),
        lHip = lerpOffset(a.lHip, b.lHip, t),
        rHip = lerpOffset(a.rHip, b.rHip, t),
        lKnee = lerpOffset(a.lKnee, b.lKnee, t),
        rKnee = lerpOffset(a.rKnee, b.rKnee, t),
        lAnkle = lerpOffset(a.lAnkle, b.lAnkle, t),
        rAnkle = lerpOffset(a.rAnkle, b.rAnkle, t),
        activeJointTag = if (rawT < 0.45f) a.activeJointTag else b.activeJointTag,
        impactPoint = if (rawT in 0.45f..0.95f) b.impactPoint ?: a.impactPoint else null,
        partnerPose = if (rawT < 0.4f) a.partnerPose else b.partnerPose
    )
}

internal val FIGHT_STANCE = PoseFrame(
    head = Offset(0.35f, 0.22f),
    neck = Offset(0.34f, 0.30f),
    lShoulder = Offset(0.39f, 0.33f),
    rShoulder = Offset(0.28f, 0.34f),
    lElbow = Offset(0.45f, 0.44f),
    rElbow = Offset(0.33f, 0.44f),
    lWrist = Offset(0.47f, 0.29f),
    rWrist = Offset(0.38f, 0.28f),
    lHip = Offset(0.37f, 0.54f),
    rHip = Offset(0.29f, 0.54f),
    lKnee = Offset(0.44f, 0.71f),
    rKnee = Offset(0.25f, 0.72f),
    lAnkle = Offset(0.46f, 0.87f),
    rAnkle = Offset(0.21f, 0.87f),
    activeJointTag = "Tight Guard • Weight 50/50"
)

internal fun keyframesForPreset(preset: StickmanPreset): List<PoseFrame> = when (preset) {
    StickmanPreset.JAB_STRAIGHT -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            lShoulder = Offset(0.41f, 0.33f),
            lWrist = Offset(0.50f, 0.28f),
            lAnkle = Offset(0.49f, 0.87f),
            activeJointTag = "Micro Step & Shoulder Extension"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.38f, 0.22f),
            lShoulder = Offset(0.44f, 0.32f),
            lElbow = Offset(0.57f, 0.28f),
            lWrist = Offset(0.68f, 0.25f),
            rWrist = Offset(0.37f, 0.26f),
            lAnkle = Offset(0.51f, 0.87f),
            activeJointTag = "Chin Tucked • Lead Fist Rotates",
            impactPoint = Offset(0.69f, 0.25f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.CROSS_STRAIGHT -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            rShoulder = Offset(0.30f, 0.34f),
            rHip = Offset(0.32f, 0.54f),
            activeJointTag = "Load Rear Hip & Pivot Back Heel"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.41f, 0.23f),
            rShoulder = Offset(0.45f, 0.32f),
            rElbow = Offset(0.57f, 0.28f),
            rWrist = Offset(0.69f, 0.25f),
            lShoulder = Offset(0.37f, 0.34f),
            lWrist = Offset(0.39f, 0.25f),
            rHip = Offset(0.41f, 0.54f),
            rKnee = Offset(0.37f, 0.72f),
            rAnkle = Offset(0.24f, 0.84f),
            activeJointTag = "Full Hip Rotation • Rear Hand Drives",
            impactPoint = Offset(0.70f, 0.25f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.LEAD_HOOK -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.37f, 0.23f),
            lShoulder = Offset(0.41f, 0.34f),
            lElbow = Offset(0.48f, 0.36f),
            lWrist = Offset(0.52f, 0.31f),
            lKnee = Offset(0.46f, 0.73f),
            activeJointTag = "Load Lead Hip • Elbow Lifts 90°"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.34f, 0.23f),
            lShoulder = Offset(0.43f, 0.31f),
            lElbow = Offset(0.56f, 0.26f),
            lWrist = Offset(0.67f, 0.24f),
            rWrist = Offset(0.37f, 0.25f),
            lHip = Offset(0.40f, 0.54f),
            lAnkle = Offset(0.47f, 0.85f),
            activeJointTag = "Lead Foot Pivot • Horizontal 90° Arc",
            impactPoint = Offset(0.68f, 0.24f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.UPPERCUT -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.37f, 0.28f),
            neck = Offset(0.36f, 0.35f),
            lKnee = Offset(0.46f, 0.75f),
            rKnee = Offset(0.26f, 0.76f),
            rElbow = Offset(0.37f, 0.52f),
            rWrist = Offset(0.46f, 0.44f),
            activeJointTag = "Dip Knees • Load Rear Shoulder Low"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.40f, 0.21f),
            rShoulder = Offset(0.44f, 0.30f),
            rElbow = Offset(0.55f, 0.36f),
            rWrist = Offset(0.66f, 0.24f),
            lWrist = Offset(0.39f, 0.25f),
            activeJointTag = "Drive Legs Upward Through Chin",
            impactPoint = Offset(0.67f, 0.24f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.OVERHAND -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.32f, 0.27f),
            rShoulder = Offset(0.26f, 0.35f),
            rElbow = Offset(0.23f, 0.37f),
            rWrist = Offset(0.31f, 0.27f),
            activeJointTag = "Slip Offline Left • Chamber Rear Arc"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.43f, 0.29f),
            neck = Offset(0.40f, 0.36f),
            rShoulder = Offset(0.46f, 0.33f),
            rElbow = Offset(0.57f, 0.25f),
            rWrist = Offset(0.68f, 0.24f),
            lWrist = Offset(0.41f, 0.27f),
            lAnkle = Offset(0.50f, 0.87f),
            activeJointTag = "Head Off Center • Loop Over Jab",
            impactPoint = Offset(0.69f, 0.24f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.SPINNING_BACKFIST -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.40f, 0.22f),
            lAnkle = Offset(0.52f, 0.87f),
            rShoulder = Offset(0.32f, 0.33f),
            rElbow = Offset(0.27f, 0.35f),
            activeJointTag = "Lead Step Across • Pivot 180°"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.43f, 0.22f),
            rShoulder = Offset(0.48f, 0.31f),
            rElbow = Offset(0.59f, 0.27f),
            rWrist = Offset(0.69f, 0.24f),
            lWrist = Offset(0.42f, 0.25f),
            activeJointTag = "Spot Target Over Shoulder • Whip Forearm",
            impactPoint = Offset(0.70f, 0.24f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.LOW_KICK -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.38f, 0.22f),
            lAnkle = Offset(0.49f, 0.87f),
            rKnee = Offset(0.34f, 0.67f),
            activeJointTag = "45° Base Step Out • Load Rear Hip"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.33f, 0.22f),
            lShoulder = Offset(0.38f, 0.32f),
            rShoulder = Offset(0.29f, 0.34f),
            lWrist = Offset(0.44f, 0.26f),
            rWrist = Offset(0.35f, 0.40f),
            lHip = Offset(0.35f, 0.53f),
            rHip = Offset(0.40f, 0.51f),
            lKnee = Offset(0.36f, 0.71f),
            lAnkle = Offset(0.37f, 0.87f),
            rKnee = Offset(0.54f, 0.62f),
            rAnkle = Offset(0.67f, 0.69f),
            activeJointTag = "Turn Hip Over • Chop Lower Shin",
            impactPoint = Offset(0.67f, 0.68f),
            partnerPose = PartnerPose.LEG_CHECK_OR_BUCKLE
        ),
        FIGHT_STANCE
    )
    StickmanPreset.HIGH_KICK -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.31f, 0.23f),
            rKnee = Offset(0.46f, 0.50f),
            rAnkle = Offset(0.42f, 0.68f),
            lAnkle = Offset(0.39f, 0.87f),
            activeJointTag = "High Knee Chamber • Base Heel Pivots"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.26f, 0.27f),
            neck = Offset(0.29f, 0.34f),
            lShoulder = Offset(0.35f, 0.35f),
            rShoulder = Offset(0.26f, 0.39f),
            lWrist = Offset(0.39f, 0.28f),
            rWrist = Offset(0.31f, 0.43f),
            lHip = Offset(0.36f, 0.54f),
            rHip = Offset(0.41f, 0.49f),
            lKnee = Offset(0.37f, 0.71f),
            lAnkle = Offset(0.38f, 0.87f),
            rKnee = Offset(0.56f, 0.36f),
            rAnkle = Offset(0.69f, 0.23f),
            activeJointTag = "Hip Turned 180° • Whip Shin to Jaw",
            impactPoint = Offset(0.69f, 0.23f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.TEEP_FRONT_KICK -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.32f, 0.23f),
            lKnee = Offset(0.47f, 0.45f),
            lAnkle = Offset(0.44f, 0.65f),
            rKnee = Offset(0.32f, 0.71f),
            rAnkle = Offset(0.31f, 0.87f),
            activeJointTag = "Chamber Lead Knee High to Chest"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.28f, 0.25f),
            neck = Offset(0.30f, 0.32f),
            lHip = Offset(0.38f, 0.52f),
            rHip = Offset(0.31f, 0.54f),
            lKnee = Offset(0.54f, 0.46f),
            lAnkle = Offset(0.69f, 0.44f),
            rKnee = Offset(0.32f, 0.71f),
            rAnkle = Offset(0.31f, 0.87f),
            activeJointTag = "Thrust Hip Forward • Ball of Foot Spear",
            impactPoint = Offset(0.70f, 0.44f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.SPINNING_KICK -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.38f, 0.24f),
            lAnkle = Offset(0.44f, 0.87f),
            rKnee = Offset(0.43f, 0.55f),
            rAnkle = Offset(0.35f, 0.67f),
            activeJointTag = "Spin 180° • Brush Knees & Spot Target"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.27f, 0.28f),
            neck = Offset(0.31f, 0.35f),
            lKnee = Offset(0.37f, 0.71f),
            lAnkle = Offset(0.38f, 0.87f),
            rHip = Offset(0.42f, 0.50f),
            rKnee = Offset(0.55f, 0.44f),
            rAnkle = Offset(0.70f, 0.39f),
            activeJointTag = "Explosive Heel Thrust Through Ribs/Jaw",
            impactPoint = Offset(0.70f, 0.39f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.KNEE_STRIKE, StickmanPreset.FLYING_KNEE -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.38f, 0.21f),
            lWrist = Offset(0.55f, 0.25f),
            rWrist = Offset(0.52f, 0.25f),
            lAnkle = Offset(0.45f, 0.84f),
            rKnee = Offset(0.41f, 0.60f),
            activeJointTag = if (preset == StickmanPreset.FLYING_KNEE) "Explosive Launch • Reach Collar Tie" else "Rise Onto Base Toes • Pull Guard Down"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.41f, 0.18f),
            lWrist = Offset(0.56f, 0.24f),
            rWrist = Offset(0.54f, 0.24f),
            rHip = Offset(0.44f, 0.48f),
            lKnee = Offset(0.44f, 0.67f),
            lAnkle = Offset(0.45f, 0.80f),
            rKnee = Offset(0.64f, 0.43f),
            rAnkle = Offset(0.53f, 0.63f),
            activeJointTag = "Hips Thrust Forward • Pointed Knee Tip",
            impactPoint = Offset(0.65f, 0.43f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.ELBOW_STRIKE -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.39f, 0.23f),
            rShoulder = Offset(0.34f, 0.33f),
            rElbow = Offset(0.44f, 0.31f),
            rWrist = Offset(0.39f, 0.34f),
            activeJointTag = "Step Into Pocket • Tuck Hand to Chest"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.44f, 0.23f),
            rShoulder = Offset(0.48f, 0.32f),
            rElbow = Offset(0.66f, 0.27f),
            rWrist = Offset(0.51f, 0.34f),
            lWrist = Offset(0.43f, 0.24f),
            activeJointTag = "Rotate Shoulders • Sharp Elbow Point Leads",
            impactPoint = Offset(0.67f, 0.27f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.FEINT_LEVEL_CHANGE -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.40f, 0.34f),
            neck = Offset(0.38f, 0.41f),
            lShoulder = Offset(0.43f, 0.43f),
            rShoulder = Offset(0.33f, 0.44f),
            lKnee = Offset(0.49f, 0.77f),
            rKnee = Offset(0.26f, 0.78f),
            activeJointTag = "Snap Knees & Chest Down • Sell Shot Fake"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.42f, 0.24f),
            rShoulder = Offset(0.46f, 0.33f),
            rElbow = Offset(0.58f, 0.29f),
            rWrist = Offset(0.68f, 0.25f),
            activeJointTag = "Guard Drops Low -> Explode High",
            impactPoint = Offset(0.69f, 0.25f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.CLINCH_PLUMB -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.44f, 0.23f),
            lElbow = Offset(0.56f, 0.34f),
            rElbow = Offset(0.53f, 0.36f),
            lWrist = Offset(0.65f, 0.22f),
            rWrist = Offset(0.64f, 0.24f),
            activeJointTag = "Clamp Palms Behind Crown • Pinch Elbows"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.47f, 0.22f),
            lWrist = Offset(0.64f, 0.31f),
            rWrist = Offset(0.62f, 0.33f),
            rKnee = Offset(0.60f, 0.47f),
            rAnkle = Offset(0.50f, 0.67f),
            activeJointTag = "Break Posture Down Into Clinch Knee",
            impactPoint = Offset(0.61f, 0.47f),
            partnerPose = PartnerPose.HEAD_SNAP_BACK
        ),
        FIGHT_STANCE
    )
    StickmanPreset.DOUBLE_LEG, StickmanPreset.SINGLE_LEG -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.44f, 0.38f),
            neck = Offset(0.40f, 0.45f),
            lShoulder = Offset(0.44f, 0.46f),
            rShoulder = Offset(0.36f, 0.48f),
            lKnee = Offset(0.52f, 0.80f),
            rKnee = Offset(0.26f, 0.82f),
            activeJointTag = "Level Change • Penetration Knee Step"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.56f, 0.39f),
            neck = Offset(0.51f, 0.46f),
            lShoulder = Offset(0.54f, 0.47f),
            rShoulder = Offset(0.46f, 0.49f),
            lElbow = Offset(0.64f, 0.56f),
            rElbow = Offset(0.58f, 0.58f),
            lWrist = Offset(0.73f, 0.60f),
            rWrist = Offset(0.69f, 0.63f),
            lHip = Offset(0.42f, 0.62f),
            rHip = Offset(0.34f, 0.65f),
            lKnee = Offset(0.57f, 0.82f),
            rKnee = Offset(0.27f, 0.77f),
            lAnkle = Offset(0.56f, 0.88f),
            rAnkle = Offset(0.18f, 0.87f),
            activeJointTag = "Head Up • Back Straight • Drive Through Hips",
            impactPoint = Offset(0.68f, 0.60f),
            partnerPose = PartnerPose.LEVEL_DROP_TAKEN_DOWN
        ),
        FIGHT_STANCE
    )
    StickmanPreset.JUDO_HIP_THROW, StickmanPreset.SUPLEX_THROW, StickmanPreset.FOOT_SWEEP -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.45f, 0.29f),
            neck = Offset(0.43f, 0.36f),
            lWrist = Offset(0.61f, 0.32f),
            rWrist = Offset(0.59f, 0.42f),
            lHip = Offset(0.48f, 0.57f),
            rHip = Offset(0.42f, 0.58f),
            lKnee = Offset(0.54f, 0.74f),
            rKnee = Offset(0.39f, 0.75f),
            activeJointTag = "Kuzushi Off-Balance • Fit Hips Below Center"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.36f, 0.27f),
            neck = Offset(0.39f, 0.34f),
            lWrist = Offset(0.59f, 0.43f),
            rWrist = Offset(0.57f, 0.48f),
            rKnee = Offset(0.53f, 0.70f),
            rAnkle = Offset(0.65f, 0.78f),
            activeJointTag = "Hip Pop & Pull • Opponent Elevated",
            impactPoint = Offset(0.63f, 0.42f),
            partnerPose = PartnerPose.THROWN_OVER_HIP
        ),
        FIGHT_STANCE
    )
    StickmanPreset.SPRAWL_DEFENSE -> listOf(
        FIGHT_STANCE.copy(partnerPose = PartnerPose.PARTNER_SHOOTING),
        FIGHT_STANCE.copy(
            head = Offset(0.48f, 0.34f),
            neck = Offset(0.44f, 0.41f),
            lHip = Offset(0.34f, 0.64f),
            rHip = Offset(0.28f, 0.66f),
            lAnkle = Offset(0.18f, 0.87f),
            rAnkle = Offset(0.14f, 0.87f),
            activeJointTag = "Read Shot -> Whip Feet Straight Back",
            partnerPose = PartnerPose.PARTNER_SHOOTING
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.54f, 0.38f),
            neck = Offset(0.50f, 0.45f),
            lShoulder = Offset(0.54f, 0.46f),
            rShoulder = Offset(0.46f, 0.47f),
            lWrist = Offset(0.65f, 0.55f),
            rWrist = Offset(0.62f, 0.58f),
            lHip = Offset(0.36f, 0.70f),
            rHip = Offset(0.32f, 0.72f),
            lKnee = Offset(0.23f, 0.81f),
            rKnee = Offset(0.18f, 0.83f),
            lAnkle = Offset(0.10f, 0.87f),
            rAnkle = Offset(0.07f, 0.88f),
            activeJointTag = "Hips Heavy on Neck • Underhooks Ready",
            impactPoint = Offset(0.60f, 0.54f),
            partnerPose = PartnerPose.PARTNER_SHOOTING
        ),
        FIGHT_STANCE
    )
    StickmanPreset.KICK_CHECK -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            lKnee = Offset(0.47f, 0.52f),
            lAnkle = Offset(0.48f, 0.72f),
            lElbow = Offset(0.47f, 0.43f),
            activeJointTag = "Raise Shin 45° Outward"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.34f, 0.22f),
            lElbow = Offset(0.46f, 0.44f),
            lWrist = Offset(0.45f, 0.28f),
            lKnee = Offset(0.48f, 0.46f),
            lAnkle = Offset(0.50f, 0.67f),
            activeJointTag = "Elbow Meets Knee • Upper Shin Absorbs",
            impactPoint = Offset(0.51f, 0.58f)
        ),
        FIGHT_STANCE
    )
    StickmanPreset.SLIP_EVADE -> listOf(
        FIGHT_STANCE,
        FIGHT_STANCE.copy(
            head = Offset(0.30f, 0.27f),
            neck = Offset(0.32f, 0.34f),
            lKnee = Offset(0.45f, 0.74f),
            rKnee = Offset(0.24f, 0.75f),
            activeJointTag = "Bend Knees • Take Head Off Centerline"
        ),
        FIGHT_STANCE.copy(
            head = Offset(0.27f, 0.30f),
            neck = Offset(0.30f, 0.37f),
            lWrist = Offset(0.43f, 0.29f),
            rWrist = Offset(0.36f, 0.29f),
            lKnee = Offset(0.46f, 0.76f),
            rKnee = Offset(0.24f, 0.77f),
            activeJointTag = "Punch Whizzes Past Ear • Counter Loaded"
        ),
        FIGHT_STANCE
    )
    StickmanPreset.CHOKE_SUBMISSION -> listOf(
        PoseFrame(
            head = Offset(0.32f, 0.45f),
            neck = Offset(0.34f, 0.51f),
            lShoulder = Offset(0.39f, 0.52f),
            rShoulder = Offset(0.31f, 0.54f),
            lElbow = Offset(0.50f, 0.50f),
            rElbow = Offset(0.46f, 0.56f),
            lWrist = Offset(0.57f, 0.46f),
            rWrist = Offset(0.54f, 0.52f),
            lHip = Offset(0.35f, 0.73f),
            rHip = Offset(0.31f, 0.75f),
            lKnee = Offset(0.54f, 0.76f),
            rKnee = Offset(0.48f, 0.83f),
            lAnkle = Offset(0.67f, 0.84f),
            rAnkle = Offset(0.61f, 0.87f),
            activeJointTag = "Seat Belt Control • Hooks In",
            partnerPose = PartnerPose.GROUNDED_BACK_CONTROL
        ),
        PoseFrame(
            head = Offset(0.30f, 0.46f),
            neck = Offset(0.33f, 0.52f),
            lShoulder = Offset(0.38f, 0.53f),
            rShoulder = Offset(0.31f, 0.55f),
            lElbow = Offset(0.52f, 0.47f),
            rElbow = Offset(0.48f, 0.51f),
            lWrist = Offset(0.60f, 0.43f),
            rWrist = Offset(0.55f, 0.44f),
            lHip = Offset(0.35f, 0.73f),
            rHip = Offset(0.31f, 0.75f),
            lKnee = Offset(0.54f, 0.76f),
            rKnee = Offset(0.48f, 0.83f),
            lAnkle = Offset(0.67f, 0.84f),
            rAnkle = Offset(0.61f, 0.87f),
            activeJointTag = "Blade Under Chin • Hide Top Hand",
            partnerPose = PartnerPose.GROUNDED_BACK_CONTROL
        ),
        PoseFrame(
            head = Offset(0.28f, 0.47f),
            neck = Offset(0.31f, 0.53f),
            lShoulder = Offset(0.37f, 0.54f),
            rShoulder = Offset(0.30f, 0.56f),
            lElbow = Offset(0.50f, 0.46f),
            rElbow = Offset(0.47f, 0.49f),
            lWrist = Offset(0.56f, 0.43f),
            rWrist = Offset(0.52f, 0.42f),
            lHip = Offset(0.35f, 0.73f),
            rHip = Offset(0.31f, 0.75f),
            lKnee = Offset(0.54f, 0.76f),
            rKnee = Offset(0.48f, 0.83f),
            lAnkle = Offset(0.67f, 0.84f),
            rAnkle = Offset(0.61f, 0.87f),
            activeJointTag = "Pinch Elbows & Expand Chest -> Tap",
            impactPoint = Offset(0.54f, 0.46f),
            partnerPose = PartnerPose.GROUNDED_BACK_CONTROL
        ),
        PoseFrame(
            head = Offset(0.32f, 0.45f),
            neck = Offset(0.34f, 0.51f),
            lShoulder = Offset(0.39f, 0.52f),
            rShoulder = Offset(0.31f, 0.54f),
            lElbow = Offset(0.50f, 0.50f),
            rElbow = Offset(0.46f, 0.56f),
            lWrist = Offset(0.57f, 0.46f),
            rWrist = Offset(0.54f, 0.52f),
            lHip = Offset(0.35f, 0.73f),
            rHip = Offset(0.31f, 0.75f),
            lKnee = Offset(0.54f, 0.76f),
            rKnee = Offset(0.48f, 0.83f),
            lAnkle = Offset(0.67f, 0.84f),
            rAnkle = Offset(0.61f, 0.87f),
            activeJointTag = "Maintain Back Hooks",
            partnerPose = PartnerPose.GROUNDED_BACK_CONTROL
        )
    )
    StickmanPreset.JOINT_LOCK_SUB -> listOf(
        PoseFrame(
            head = Offset(0.28f, 0.58f),
            neck = Offset(0.33f, 0.63f),
            lShoulder = Offset(0.36f, 0.62f),
            rShoulder = Offset(0.34f, 0.66f),
            lElbow = Offset(0.45f, 0.56f),
            rElbow = Offset(0.44f, 0.61f),
            lWrist = Offset(0.53f, 0.53f),
            rWrist = Offset(0.52f, 0.57f),
            lHip = Offset(0.44f, 0.78f),
            rHip = Offset(0.42f, 0.80f),
            lKnee = Offset(0.56f, 0.62f),
            rKnee = Offset(0.58f, 0.74f),
            lAnkle = Offset(0.68f, 0.70f),
            rAnkle = Offset(0.69f, 0.85f),
            activeJointTag = "Pinch Knees Tight • Clamp Wrist",
            partnerPose = PartnerPose.GROUNDED_ARMBAR
        ),
        PoseFrame(
            head = Offset(0.22f, 0.68f),
            neck = Offset(0.28f, 0.71f),
            lShoulder = Offset(0.32f, 0.70f),
            rShoulder = Offset(0.30f, 0.74f),
            lElbow = Offset(0.41f, 0.63f),
            rElbow = Offset(0.40f, 0.68f),
            lWrist = Offset(0.47f, 0.56f),
            rWrist = Offset(0.46f, 0.60f),
            lHip = Offset(0.45f, 0.79f),
            rHip = Offset(0.43f, 0.81f),
            lKnee = Offset(0.55f, 0.60f),
            rKnee = Offset(0.58f, 0.72f),
            lAnkle = Offset(0.67f, 0.72f),
            rAnkle = Offset(0.68f, 0.84f),
            activeJointTag = "Thumb Up • Bridge Hips Through Elbow",
            impactPoint = Offset(0.48f, 0.68f),
            partnerPose = PartnerPose.GROUNDED_ARMBAR
        ),
        PoseFrame(
            head = Offset(0.22f, 0.68f),
            neck = Offset(0.28f, 0.71f),
            lShoulder = Offset(0.32f, 0.70f),
            rShoulder = Offset(0.30f, 0.74f),
            lElbow = Offset(0.41f, 0.63f),
            rElbow = Offset(0.40f, 0.68f),
            lWrist = Offset(0.47f, 0.56f),
            rWrist = Offset(0.46f, 0.60f),
            lHip = Offset(0.46f, 0.75f),
            rHip = Offset(0.44f, 0.77f),
            lKnee = Offset(0.55f, 0.60f),
            rKnee = Offset(0.58f, 0.72f),
            lAnkle = Offset(0.67f, 0.72f),
            rAnkle = Offset(0.68f, 0.84f),
            activeJointTag = "Full Hip Extension • Joint Hyperextension",
            impactPoint = Offset(0.48f, 0.66f),
            partnerPose = PartnerPose.GROUNDED_ARMBAR
        ),
        PoseFrame(
            head = Offset(0.28f, 0.58f),
            neck = Offset(0.33f, 0.63f),
            lShoulder = Offset(0.36f, 0.62f),
            rShoulder = Offset(0.34f, 0.66f),
            lElbow = Offset(0.45f, 0.56f),
            rElbow = Offset(0.44f, 0.61f),
            lWrist = Offset(0.53f, 0.53f),
            rWrist = Offset(0.52f, 0.57f),
            lHip = Offset(0.44f, 0.78f),
            rHip = Offset(0.42f, 0.80f),
            lKnee = Offset(0.56f, 0.62f),
            rKnee = Offset(0.58f, 0.74f),
            lAnkle = Offset(0.68f, 0.70f),
            rAnkle = Offset(0.69f, 0.85f),
            activeJointTag = "Keep Knees Pinched",
            partnerPose = PartnerPose.GROUNDED_ARMBAR
        )
    )
    StickmanPreset.GROUND_AND_POUND -> listOf(
        PoseFrame(
            head = Offset(0.40f, 0.42f),
            neck = Offset(0.39f, 0.48f),
            lShoulder = Offset(0.43f, 0.49f),
            rShoulder = Offset(0.35f, 0.50f),
            lElbow = Offset(0.48f, 0.58f),
            rElbow = Offset(0.32f, 0.42f),
            lWrist = Offset(0.52f, 0.68f),
            rWrist = Offset(0.36f, 0.34f),
            lHip = Offset(0.38f, 0.68f),
            rHip = Offset(0.34f, 0.70f),
            lKnee = Offset(0.43f, 0.83f),
            rKnee = Offset(0.29f, 0.84f),
            lAnkle = Offset(0.35f, 0.87f),
            rAnkle = Offset(0.20f, 0.87f),
            activeJointTag = "Post One Hand • Chamber Rear Strike",
            partnerPose = PartnerPose.GROUNDED_BOTTOM
        ),
        PoseFrame(
            head = Offset(0.44f, 0.47f),
            neck = Offset(0.42f, 0.53f),
            lShoulder = Offset(0.45f, 0.54f),
            rShoulder = Offset(0.39f, 0.55f),
            lElbow = Offset(0.49f, 0.62f),
            rElbow = Offset(0.51f, 0.65f),
            lWrist = Offset(0.52f, 0.70f),
            rWrist = Offset(0.59f, 0.74f),
            lHip = Offset(0.38f, 0.68f),
            rHip = Offset(0.34f, 0.70f),
            lKnee = Offset(0.43f, 0.83f),
            rKnee = Offset(0.29f, 0.84f),
            lAnkle = Offset(0.35f, 0.87f),
            rAnkle = Offset(0.20f, 0.87f),
            activeJointTag = "Drive Hips Into Downward Strike",
            impactPoint = Offset(0.60f, 0.74f),
            partnerPose = PartnerPose.GROUNDED_BOTTOM
        ),
        PoseFrame(
            head = Offset(0.40f, 0.42f),
            neck = Offset(0.39f, 0.48f),
            lShoulder = Offset(0.43f, 0.49f),
            rShoulder = Offset(0.35f, 0.50f),
            lElbow = Offset(0.48f, 0.58f),
            rElbow = Offset(0.32f, 0.42f),
            lWrist = Offset(0.52f, 0.68f),
            rWrist = Offset(0.36f, 0.34f),
            lHip = Offset(0.38f, 0.68f),
            rHip = Offset(0.34f, 0.70f),
            lKnee = Offset(0.43f, 0.83f),
            rKnee = Offset(0.29f, 0.84f),
            lAnkle = Offset(0.35f, 0.87f),
            rAnkle = Offset(0.20f, 0.87f),
            activeJointTag = "Maintain Heavy Hip Base",
            partnerPose = PartnerPose.GROUNDED_BOTTOM
        )
    )
    StickmanPreset.GUARD_ESCAPE -> listOf(
        PoseFrame(
            head = Offset(0.24f, 0.72f),
            neck = Offset(0.30f, 0.74f),
            lShoulder = Offset(0.33f, 0.72f),
            rShoulder = Offset(0.32f, 0.76f),
            lElbow = Offset(0.43f, 0.68f),
            rElbow = Offset(0.42f, 0.72f),
            lWrist = Offset(0.52f, 0.64f),
            rWrist = Offset(0.50f, 0.68f),
            lHip = Offset(0.45f, 0.81f),
            rHip = Offset(0.43f, 0.83f),
            lKnee = Offset(0.55f, 0.71f),
            rKnee = Offset(0.57f, 0.79f),
            lAnkle = Offset(0.61f, 0.86f),
            rAnkle = Offset(0.63f, 0.87f),
            activeJointTag = "Create Neck/Bicep Frames • Plant Feet",
            partnerPose = PartnerPose.STANDING_GUARD
        ),
        PoseFrame(
            head = Offset(0.21f, 0.62f),
            neck = Offset(0.27f, 0.65f),
            lShoulder = Offset(0.31f, 0.64f),
            rShoulder = Offset(0.27f, 0.69f),
            lElbow = Offset(0.42f, 0.61f),
            rElbow = Offset(0.22f, 0.77f),
            lWrist = Offset(0.53f, 0.56f),
            rWrist = Offset(0.18f, 0.86f),
            lHip = Offset(0.37f, 0.77f),
            rHip = Offset(0.34f, 0.80f),
            lKnee = Offset(0.48f, 0.68f),
            rKnee = Offset(0.44f, 0.82f),
            lAnkle = Offset(0.54f, 0.85f),
            rAnkle = Offset(0.49f, 0.87f),
            activeJointTag = "Shrimp Hips Back -> Technical Stand-Up",
            partnerPose = PartnerPose.STANDING_GUARD
        ),
        FIGHT_STANCE
    )
}

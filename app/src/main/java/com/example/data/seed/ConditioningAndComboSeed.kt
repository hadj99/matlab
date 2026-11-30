package com.example.data.seed

import com.example.data.model.ComboPreset
import com.example.data.model.ConditioningCategory
import com.example.data.model.ConditioningDrill
import com.example.data.model.SoreArea

object ConditioningCatalogSeed {
    val drills: List<ConditioningDrill> = listOf(
        // POWER
        ConditioningDrill(
            id = "cond_medball_rotational_slam",
            name = "Rotational Med-Ball Wall Toss",
            category = ConditioningCategory.POWER,
            mmaTransfer = "Drives kinetic hip-to-shoulder torque for Crosses, Hooks, and Rear Kicks.",
            protocol = "4 sets x 6 explosive throws/side • 60s rest",
            durationSec = 35,
            restSec = 60,
            explanation = "Stand perpendicular to a wall or open floor, load weight into the rear hip, and snap hips violently forward before the arms release.",
            stressAreas = listOf(SoreArea.LOWER_BACK, SoreArea.SHOULDER)
        ),
        ConditioningDrill(
            id = "cond_trap_bar_jump",
            name = "Explosive Hip-Drive Kettlebell / Jump Squat",
            category = ConditioningCategory.POWER,
            mmaTransfer = "Fuels Blast Double-Leg drive and Suplex / Mat-Return hip pop.",
            protocol = "5 sets x 5 max-intent reps • 75s rest",
            durationSec = 30,
            restSec = 75,
            explanation = "Lower controlled to parallel, then violently extend hips and ankles upward with zero pause at the top.",
            stressAreas = listOf(SoreArea.KNEE, SoreArea.LOWER_BACK)
        ),
        // EXPLOSIVITY
        ConditioningDrill(
            id = "cond_sprawl_to_sprint",
            name = "Sprawl-to-Explosive Level Change",
            category = ConditioningCategory.EXPLOSIVITY,
            mmaTransfer = "Trains split-second takedown defense into immediate counter-shot or blitz.",
            protocol = "5 rounds x 25s max burst • 45s rest",
            durationSec = 25,
            restSec = 45,
            explanation = "From fight stance, whip feet back into a flat hip sprawl, snap instantly back to feet, and fire a 1-2 or penetration step.",
            stressAreas = listOf(SoreArea.LOWER_BACK, SoreArea.WRIST)
        ),
        ConditioningDrill(
            id = "cond_clapping_pushup",
            name = "Plyo Push-Up / Chest Pass Burst",
            category = ConditioningCategory.EXPLOSIVITY,
            mmaTransfer = "Accelerates punch hand-speed and explosive frame-push to escape mount.",
            protocol = "4 sets x 6 fast reps • 60s rest",
            durationSec = 25,
            restSec = 60,
            explanation = "Lower chest smoothly, then drive palms through the floor as fast as possible so hands clear the mat briefly.",
            stressAreas = listOf(SoreArea.WRIST, SoreArea.SHOULDER)
        ),
        // PLYOMETRICS
        ConditioningDrill(
            id = "cond_broad_jump_stick",
            name = "Single-to-Double Broad Jump & Stick",
            category = ConditioningCategory.PLYOMETRICS,
            mmaTransfer = "Builds cage-cutting burst distance for Gazelle Hooks and Flying Knees.",
            protocol = "4 sets x 4 jumps • 60s rest",
            durationSec = 30,
            restSec = 60,
            explanation = "Leap horizontally for maximum distance and absorb landing silently in an athletic fight stance—knees bent, zero wobble.",
            stressAreas = listOf(SoreArea.KNEE, SoreArea.ANKLE)
        ),
        ConditioningDrill(
            id = "cond_lateral_skater_bound",
            name = "Lateral Skater Bounds",
            category = ConditioningCategory.PLYOMETRICS,
            mmaTransfer = "Sharpens lateral footwork angles for Check Hooks and escaping the fence.",
            protocol = "4 sets x 10 bounds • 45s rest",
            durationSec = 30,
            restSec = 45,
            explanation = "Push sideways off the outside edge of one foot, land softly on the opposite leg, hold 1 second for balance, then rebound.",
            stressAreas = listOf(SoreArea.ANKLE, SoreArea.KNEE)
        ),
        // ISOMETRICS
        ConditioningDrill(
            id = "cond_split_squat_iso",
            name = "Low-Stance Split Squat Isometric Hold",
            category = ConditioningCategory.ISOMETRICS,
            mmaTransfer = "Bulletproofs knee tendons and builds wrestling stance endurance in deep rounds.",
            protocol = "3 sets x 35s/leg • 45s rest",
            durationSec = 35,
            restSec = 45,
            explanation = "Hold a lunge with back knee 5 cm off the mat and torso upright—zero bounce, steady breathing.",
            stressAreas = listOf(SoreArea.KNEE)
        ),
        ConditioningDrill(
            id = "cond_towel_clinch_iso",
            name = "Towel / Bar Isometric Clinch Squeeze",
            category = ConditioningCategory.ISOMETRICS,
            mmaTransfer = "Locks down RNC, Body-Lock, and Thai Plumb grip endurance under fatigue.",
            protocol = "4 sets x 30s squeeze • 40s rest",
            durationSec = 30,
            restSec = 40,
            explanation = "Wrap a towel around a pull-up bar or pillar, pull elbows tight to ribs, and maintain 85% isometric squeeze without shrugging traps.",
            stressAreas = listOf(SoreArea.SHOULDER, SoreArea.WRIST)
        ),
        // MOBILITY
        ConditioningDrill(
            id = "cond_90_90_hip_switches",
            name = "90/90 Hip Capsule Switches",
            category = ConditioningCategory.MOBILITY,
            mmaTransfer = "Unlocks hip internal/external rotation for High Kicks, Rubber Guard, and Triangles.",
            protocol = "3 sets x 60s continuous flow • 20s rest",
            durationSec = 60,
            restSec = 20,
            explanation = "Sit with front and back knees bent at 90°, lift knees smoothly without hands if able, and rotate hips to the opposite side.",
            stressAreas = emptyList()
        ),
        ConditioningDrill(
            id = "cond_thoracic_worlds_greatest",
            name = "World's Greatest Stretch + T-Spine Openers",
            category = ConditioningCategory.MOBILITY,
            mmaTransfer = "Improves punch reach rotation, shoulder health, and guard hip-escape range.",
            protocol = "2 sets x 60s/side • 15s rest",
            durationSec = 60,
            restSec = 15,
            explanation = "Deep lunge with inside elbow dropping toward ankle, then rotate chest and reach top arm straight toward the ceiling.",
            stressAreas = emptyList()
        ),
        // AGILITY
        ConditioningDrill(
            id = "cond_cone_angle_footwork",
            name = "45° Pivot & Shadowbox Footwork Ladder",
            category = ConditioningCategory.AGILITY,
            mmaTransfer = "Trains clean stance integrity while cutting angles off the cage.",
            protocol = "4 rounds x 45s • 30s rest",
            durationSec = 45,
            restSec = 30,
            explanation = "Step-slide forward, slip, pivot 45° around an imaginary cone without crossing your feet, and fire a 1-2.",
            stressAreas = listOf(SoreArea.ANKLE)
        ),
        ConditioningDrill(
            id = "cond_reaction_color_sprawl",
            name = "Cue-Reaction Shuffle & Check",
            category = ConditioningCategory.AGILITY,
            mmaTransfer = "Cuts reaction delay between spotting a kick/shot and checking or sprawling.",
            protocol = "4 rounds x 40s • 30s rest",
            durationSec = 40,
            restSec = 30,
            explanation = "Bounce lightly in stance; on every audio/timer cue, immediately execute a clean shin check or fast half-sprawl and reset.",
            stressAreas = listOf(SoreArea.SHIN, SoreArea.ANKLE)
        ),
        // ASYMMETRICS (Unilateral Balance & Side-to-Side Fix)
        ConditioningDrill(
            id = "cond_single_leg_rdl_reach",
            name = "Single-Leg RDL to Knee-Drive Balance",
            category = ConditioningCategory.ASYMMETRICS,
            mmaTransfer = "Eliminates left/right hip imbalance so switch kicks and single-leg defenses stay stable.",
            protocol = "3 sets x 8 reps/side (weak leg first) • 40s rest",
            durationSec = 40,
            restSec = 40,
            explanation = "Hinge smoothly on one leg keeping hips level (don't twist open), then drive the back knee high into a standing teep chamber.",
            stressAreas = listOf(SoreArea.LOWER_BACK)
        ),
        ConditioningDrill(
            id = "cond_unilateral_suitcase_carry",
            name = "Offset Suitcase Carry / Single-Arm Press",
            category = ConditioningCategory.ASYMMETRICS,
            mmaTransfer = "Stabilizes anti-rotation core strength when fighting in asymmetrical clinch or single-leg battles.",
            protocol = "3 sets x 40s/side • 40s rest",
            durationSec = 40,
            restSec = 40,
            explanation = "Hold a heavy dumbbell/kettlebell on ONE side only while walking tall without leaning sideways; engage obliques evenly.",
            stressAreas = listOf(SoreArea.SHOULDER)
        )
    )
}

object RealisticComboCatalogSeed {
    val presets: List<ComboPreset> = listOf(
        ComboPreset(
            id = "combo_dutch_high_low",
            name = "Dutch Pressure 1-2-3 to Rear Low Kick",
            mode = "Striking",
            steps = listOf("Jab", "Cross", "Lead Hook", "Rear Leg Kick (Inside / Outside)"),
            transitionNotes = "If opponent checks the low kick, step straight down into high shell guard and angle left.",
            whyItWorks = "Upper-body punches force the opponent's weight onto their lead leg and pull their eyes high, leaving the thigh wide open to chop."
        ),
        ComboPreset(
            id = "combo_calf_to_high",
            name = "Calf Kick Setup to Question Mark / Head Kick",
            mode = "Striking",
            steps = listOf("Jab Feint", "Calf Kick (Lead / Rear)", "Low-Kick-to-Head-Kick Feint", "Head Roundhouse Kick (High Kick)"),
            transitionNotes = "If they check high or catch the leg, pull knee sharply back and immediately frame into Collar Tie.",
            whyItWorks = "Two hard calf kicks condition the opponent to drop their hand and lift their knee early, opening the jawline."
        ),
        ComboPreset(
            id = "combo_southpaw_liver_trap",
            name = "Body-Head Split (Cross -> Liver Hook -> Rear Knee)",
            mode = "Striking",
            steps = listOf("Jab", "Cross (Rear Straight)", "Left Hook to the Liver", "Straight Rear Knee"),
            transitionNotes = "If opponent backs out fast from the liver shot, replace the knee with a Switch Kick to the ribs.",
            whyItWorks = "The cross raises their elbows; digging into the liver folds their posture forward right into your rear knee."
        ),
        ComboPreset(
            id = "combo_gsp_strike_to_double",
            name = "GSP Jab-to-Blast-Double Chain",
            mode = "Hybrid MMA",
            steps = listOf("Jab", "Jab Feint", "Cross (Rear Straight)", "Double-Leg (Blast Double)"),
            transitionNotes = "If opponent sprawls on the double-leg, immediately cut the corner to a High Crotch Single-Leg or climb to Underhooks on Fence.",
            whyItWorks = "Real jabs establish respect; the cross hides your level change as their hands rise to block their face."
        ),
        ComboPreset(
            id = "combo_khabib_overhand_single",
            name = "Level-Change Overhand into Snatch Single",
            mode = "Hybrid MMA",
            steps = listOf("Level-Change Feint (Shot-to-Overhand)", "Overhand Right / Left", "Snatch Single-Leg", "Kosoto Gari / Gake (Outside Foot/Heel Hook)"),
            transitionNotes = "If they circle away from the overhand, transition immediately into fence pressure with Collar Tie.",
            whyItWorks = "Dipping first freezes their hands low; the looping overhand closes the gap straight into chest-to-chest single-leg range."
        ),
        ComboPreset(
            id = "combo_wrestling_snap_darce",
            name = "Snapdown Front-Headlock to D'Arce / Anaconda",
            mode = "Grappling",
            steps = listOf("Collar Tie", "Snapdown to Front Headlock", "Anaconda Choke", "D'Arce Choke (Brabo)"),
            transitionNotes = "If opponent defends the Anaconda by circling their arm free, follow straight across to the D'Arce on the opposite side.",
            whyItWorks = "Snapdowns force hands to the mat; chaining Anaconda and D'Arce exploits whichever direction they try to turn."
        ),
        ComboPreset(
            id = "combo_judo_ouchi_osoto",
            name = "Clinch Inside-Outside Trip Chain (Ouchi -> Osoto / Knee Tap)",
            mode = "Grappling",
            steps = listOf("Inside Tie & Underhooks", "Ouchi Gari (Major Inner Reap)", "Osoto Gari (Major Outer Reap)", "Side Control & North-South GnP"),
            transitionNotes = "If opponent steps back from Ouchi Gari, their weight shifts squarely onto the back heel for Osoto Gari.",
            whyItWorks = "Action-reaction Judo/Wrestling chain: defending the inner reap puts 100% of their weight onto the outer reap target."
        ),
        ComboPreset(
            id = "combo_bjj_back_finish",
            name = "Arm Drag to Back Take & RNC",
            mode = "Grappling",
            steps = listOf("Arm Drag to Back / Takedown", "Body Lock (Front / Rear)", "Flattened Back-Mount GnP", "Rear-Naked Choke (RNC)"),
            transitionNotes = "If opponent turns flat onto their back while hand-fighting, switch immediately to Armbar or Arm-Triangle.",
            whyItWorks = "Arm drags bypass front defenses completely; flattening them with GnP forces them to expose their neck."
        )
    )
}

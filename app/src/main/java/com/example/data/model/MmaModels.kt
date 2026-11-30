package com.example.data.model

/**
 * Strictly scoped to the 7 martial arts requested by the user:
 * MMA, Karate Kyokushin, Wrestling, Judo, BJJ, Boxing, Muay Thai / Kickboxing.
 */
enum class CombatStyle(val displayName: String, val shortTag: String) {
    MMA("MMA", "MMA"),
    BOXING("Boxing", "Boxing"),
    MUAY_THAI_KICKBOXING("Muay Thai / Kickboxing", "MT / Kickboxing"),
    TAEKWONDO("Taekwondo", "Taekwondo"),
    KARATE_KYOKUSHIN("Karate Kyokushin", "Kyokushin"),
    WRESTLING("Wrestling", "Wrestling"),
    JUDO("Judo", "Judo"),
    BJJ("BJJ", "BJJ")
}

enum class MoveCategory(val displayName: String) {
    PUNCH("Punch"),
    KICK("Kick"),
    KNEE("Knee"),
    ELBOW("Elbow"),
    FEINT("Feint"),
    CLINCH("Clinch"),
    TAKEDOWN("Takedown"),
    THROW("Throw"),
    SUBMISSION("Submission"),
    GROUND_FINISH("Ground Finish"),
    DEFENSE_ESCAPE("Defense/Escape")
}

enum class DifficultyLevel(val displayName: String, val sortOrder: Int) {
    BEGINNER("Beginner", 1),
    INTERMEDIATE("Intermediate", 2),
    ADVANCED("Advanced", 3),
    PRO("Pro", 4)
}

enum class RankTier(val label: String) {
    WHITE_FUNDAMENTAL("White / Fundamental"),
    BLUE_CLUB("Blue / Club"),
    PURPLE_COMPETITIVE("Purple / Competitive"),
    BROWN_VETERAN("Brown / Veteran"),
    BLACK_ELITE("Black / Elite")
}

enum class GoalStatus(val key: String, val label: String, val progressWeight: Int) {
    UNLEARNED("unlearned", "Unlearned", 0),
    DRILLING("drilling", "Drilling", 1),
    SPARRING_LANDED("sparring_landed", "Sparring Landed", 2),
    MASTERED("mastered", "Mastered", 3);

    companion object {
        fun fromKey(key: String): GoalStatus =
            entries.firstOrNull { it.key == key } ?: UNLEARNED
    }
}

enum class SortOption(val label: String) {
    EFFECTIVENESS("Most Effective"),
    POPULARITY("Most Popular"),
    FLASHINESS("Flashiest"),
    DIFFICULTY("Difficulty (Low-High)"),
    GOAL_PROGRESS("Goal Progress")
}

enum class ConditioningCategory(val label: String) {
    POWER("Power"),
    EXPLOSIVITY("Explosivity"),
    PLYOMETRICS("Plyometrics"),
    ISOMETRICS("Isometrics"),
    MOBILITY("Mobility"),
    AGILITY("Agility"),
    ASYMMETRICS("Asymmetrics")
}

enum class SoreArea(val label: String) {
    SHIN("Shin"),
    WRIST("Wrist"),
    ANKLE("Ankle"),
    KNEE("Knee"),
    LOWER_BACK("Lower Back"),
    SHOULDER("Shoulder")
}

/**
 * Animation preset key consumed by the ultra-lightweight 2D Canvas Stickman engine.
 */
enum class StickmanPreset {
    JAB_STRAIGHT,
    CROSS_STRAIGHT,
    LEAD_HOOK,
    UPPERCUT,
    OVERHAND,
    SPINNING_BACKFIST,
    LOW_KICK,
    HIGH_KICK,
    TEEP_FRONT_KICK,
    SPINNING_KICK,
    KNEE_STRIKE,
    FLYING_KNEE,
    ELBOW_STRIKE,
    FEINT_LEVEL_CHANGE,
    CLINCH_PLUMB,
    DOUBLE_LEG,
    SINGLE_LEG,
    JUDO_HIP_THROW,
    SUPLEX_THROW,
    FOOT_SWEEP,
    CHOKE_SUBMISSION,
    JOINT_LOCK_SUB,
    GROUND_AND_POUND,
    SLIP_EVADE,
    KICK_CHECK,
    SPRAWL_DEFENSE,
    GUARD_ESCAPE
}

data class ConditioningDrill(
    val id: String,
    val name: String,
    val category: ConditioningCategory,
    val mmaTransfer: String,
    val protocol: String,
    val durationSec: Int,
    val restSec: Int,
    val explanation: String,
    val stressAreas: List<SoreArea>
)

data class ComboPreset(
    val id: String,
    val name: String,
    val mode: String,
    val steps: List<String>,
    val transitionNotes: String,
    val whyItWorks: String
)

data class PoseFeedback(
    val score: Int = 0,
    val statusLabel: String = "Align body in frame",
    val correctiveCue: String = "Stand 1.5–2m back in fighting stance",
    val fps: Int = 0,
    val repDetected: Boolean = false
)

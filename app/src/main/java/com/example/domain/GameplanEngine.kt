package com.example.domain

data class OpponentInput(
    val opponentName: String,
    val experience: String,
    val opponentHeightCm: Int,
    val opponentReachCm: Int,
    val userHeightCm: Int,
    val userReachCm: Int,
    val weightClass: String,
    val opponentStance: String,
    val userStance: String,
    val primaryStyle: String,
    val tendencies: List<String>
)

data class GeneratedGameplan(
    val rangeAndFootwork: String,
    val primaryTargets: String,
    val trapsToAvoid: String,
    val roundByRoundPlan: String
) {
    fun toSummaryText(): String = buildString {
        appendLine("RANGE & FOOTWORK:")
        appendLine(rangeAndFootwork)
        appendLine()
        appendLine("PRIMARY TARGETS:")
        appendLine(primaryTargets)
        appendLine()
        appendLine("TRAPS TO AVOID:")
        appendLine(trapsToAvoid)
        appendLine()
        appendLine("ROUND-BY-ROUND ADJUSTMENTS:")
        appendLine(roundByRoundPlan)
    }
}

/**
 * 100% offline tactical gameplan engine that runs deterministically on any device.
 */
object GameplanEngine {

    fun generate(input: OpponentInput): GeneratedGameplan {
        val reachDiff = input.userReachCm - input.opponentReachCm
        val heightDiff = input.userHeightCm - input.opponentHeightCm
        val openStance = input.userStance != "Switch" &&
            input.opponentStance != "Switch" &&
            input.userStance != input.opponentStance

        val footwork = buildString {
            when {
                reachDiff >= 5 -> append("You hold a +${reachDiff} cm reach edge. Stay behind crisp jabs, teeps, and oblique kicks; never linger flat-footed inside pocket exchanges. ")
                reachDiff <= -5 -> append("Opponent holds a ${-reachDiff} cm reach edge. Use feints, level-change slips, and 45° angle steps to enter pocket range or chest-to-chest fence clinch. ")
                else -> append("Reach is nearly even (${reachDiff} cm delta). Win first-strike initiative with jab feints and cadence shifts. ")
            }
            if (openStance) {
                append("Open-stance matchup (${input.userStance} vs ${input.opponentStance}): prioritize stepping your lead foot OUTSIDE theirs to line up your rear cross, liver kick, and outside trips. ")
            } else {
                append("Closed-stance matchup (${input.userStance} vs ${input.opponentStance}): circle away from their rear power hand toward your lead side and punish resets with calf kicks. ")
            }
            if (heightDiff <= -5) {
                append("Shorter frame advantage: keep level low on entries to force them to punch downward.")
            }
        }

        val targets = buildString {
            when (input.primaryStyle) {
                "Boxing" -> append("• Attack their lead calf and front thigh early to kill boxing weight transfer.\n• Mix teeps and level-change double-legs whenever they shell high or commit to a 1-2.")
                "Muay Thai / Kickboxing" -> append("• Crowd their kicking range with forward boxing pressure or intercept kicks with catch-and-cross / snatch single-leg.\n• Use jab-feint into body hooks and clinch underhooks.")
                "Taekwondo" -> append("• Never chase in straight lines into their side kicks or spinning back kicks—angle offline toward their back and crowd into tight boxing/clinch range.\n• Chop their planted support calf when they chamber high and shoot level-change takedowns under spinning entries.")
                "Karate Kyokushin" -> append("• Shut down bladed distance kicking by cutting off the cage laterally and chopping the lead calf.\n• Punish spinning entries with tight clinch body locks.")
                "Wrestling" -> append("• Threaten check hooks, inside knees, and oblique kicks while keeping back away from the fence.\n• Make them defend uppercuts and high-elbow guillotines on every shot.")
                "Judo" -> append("• Avoid chest-to-chest upright tie-ups where hip/reap throws shine.\n• Stick to long-range striking, low calf kicks, and low single-legs below the hips.")
                "BJJ" -> append("• Force standing exchanges or stay posture-high in guard with heavy wrist control.\n• Never dive head-first into closed guard—use cage wall-walk if taken down.")
                else -> append("• Blend jab-to-calf-kick setups with level-change feints to force defensive dilemmas.\n• Win inside fence control when resetting.")
            }
            if ("Heavy Leg Kicker" in input.tendencies) {
                append("\n• Counter heavy leg kicks by checking cleanly with upper shin and firing an immediate straight cross.")
            }
            if ("Takedown Spammer" in input.tendencies) {
                append("\n• Frame with long guard, step-in lead knees, and heavy hip sprawls -> spin behind to punish failed shots.")
            }
        }

        val traps = buildString {
            if ("Aggressive Pressure" in input.tendencies) {
                append("• Do NOT back straight up to the cage wall; pivot out at 45° with check hooks.\n")
            }
            if ("Counter Striker" in input.tendencies) {
                append("• Do NOT throw predictable 1-2 rhythms—always enter behind a jab feint or level-change.\n")
            }
            if ("Submission Hunter" in input.tendencies) {
                append("• Keep elbows tucked tight in top control; never leave one hand lingering on the mat or neck out on double-legs.\n")
            }
            if ("Clinch Bully" in input.tendencies) {
                append("• Do NOT accept flat-backed fence position; pummel inside underhook immediately and circle off.")
            }
            if (isEmpty()) {
                append("• Avoid overcommitting to single naked kicks without hands, and never reach blindly with both arms on defense.")
            }
        }.trimEnd()

        val rounds = buildString {
            appendLine("Round 1 (Reads & Feints): Establish jab feints, test their reaction to lead calf kicks and level-change fakes, and win the outside foot lane.")
            appendLine("Round 2 (Exploit Adjustments): Punish the pattern you read in R1—if they drop hands for kicks/fakes, fire high/overhand; if they reach to parry, chain into body rip or single-leg.")
            if (input.experience == "Regional Pro" || input.experience == "Experienced Pro") {
                append("Round 3+ (Championship Pace): Chain strike-to-fence sequences every 20 seconds, attack their tiring lead leg, and stay defensively tight on exits.")
            } else {
                append("Round 3 (Finish & Composure): Keep hands glued on exits, control center octagon, and mix clean 3-piece bursts with safe takedown/clinch control.")
            }
        }.trimEnd()

        return GeneratedGameplan(
            rangeAndFootwork = footwork.trim(),
            primaryTargets = targets.trim(),
            trapsToAvoid = traps,
            roundByRoundPlan = rounds
        )
    }
}

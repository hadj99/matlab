package com.example.data.seed

import com.example.data.local.MoveEntity
import com.example.data.model.CombatStyle
import com.example.data.model.DifficultyLevel
import com.example.data.model.MoveCategory
import com.example.data.model.RankTier
import com.example.data.model.SoreArea
import com.example.data.model.StickmanPreset

internal fun buildMove(
    id: String,
    name: String,
    aliases: String,
    category: MoveCategory,
    primaryStyle: CombatStyle,
    sharedStyles: List<CombatStyle>,
    rankTier: RankTier,
    difficulty: DifficultyLevel,
    effectiveness: Int,
    popularity: Int,
    flashiness: Int,
    simpleExplanation: String,
    sharedArtsExplanation: String,
    keyMechanics: String,
    commonMistakes: String,
    proExamples: String,
    setupPhase: String,
    executionPhase: String,
    recoveryPhase: String,
    preset: StickmanPreset,
    stressAreas: List<SoreArea> = emptyList()
): MoveEntity {
    val allStyles = (listOf(primaryStyle) + sharedStyles).distinct()
    val stylesCsv = allStyles.joinToString(separator = "|", prefix = "|", postfix = "|") { it.displayName }
    val stressCsv = if (stressAreas.isEmpty()) "" else stressAreas.joinToString(separator = "|", prefix = "|", postfix = "|") { it.label }
    return MoveEntity(
        id = id,
        name = name,
        aliases = aliases,
        category = category.displayName,
        primaryStyle = primaryStyle.displayName,
        stylesCsv = stylesCsv,
        rankTier = rankTier.label,
        sharedArtsExplanation = sharedArtsExplanation,
        simpleExplanation = simpleExplanation,
        effectivenessScore = effectiveness.coerceIn(1, 100),
        popularityScore = popularity.coerceIn(1, 100),
        flashinessScore = flashiness.coerceIn(1, 100),
        difficulty = difficulty.displayName,
        difficultyOrder = difficulty.sortOrder,
        keyMechanics = keyMechanics,
        commonMistakes = commonMistakes,
        proExamples = proExamples,
        setupPhase = setupPhase,
        executionPhase = executionPhase,
        recoveryPhase = recoveryPhase,
        stressAreasCsv = stressCsv,
        stickmanPreset = preset.name
    )
}

object MoveCatalogSeed {
    fun getAllMoves(): List<MoveEntity> =
        strikingMoves() + clinchAndSetupMoves() + grapplingAndDefenseMoves()
}

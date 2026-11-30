package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MatLabDatabase
import com.example.data.model.CombatStyle
import com.example.data.model.MoveCategory
import com.example.data.seed.ConditioningCatalogSeed
import com.example.data.seed.MoveCatalogSeed
import com.example.data.seed.RealisticComboCatalogSeed
import com.example.domain.GameplanEngine
import com.example.domain.OpponentInput
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatLabCatalogAndEngineTest {

    @Test
    fun moveCatalogCoversAllStylesIncludingTaekwondoAndAllCategories() {
        val moves = MoveCatalogSeed.getAllMoves()
        assertTrue("Expected comprehensive move catalog (>= 95 moves)", moves.size >= 95)

        val uniqueIds = moves.map { it.id }.toSet()
        assertEquals("All move IDs must be unique", moves.size, uniqueIds.size)

        val expectedCategories = MoveCategory.entries.map { it.displayName }.toSet()
        val actualCategories = moves.map { it.category }.toSet()
        assertEquals("All 11 move categories must be present", expectedCategories, actualCategories)

        val allowedStyles = CombatStyle.entries.map { it.displayName }.toSet()
        val observedStyles = mutableSetOf<String>()
        moves.forEach { move ->
            assertTrue("Move ${move.id} missing simpleExplanation", move.simpleExplanation.isNotBlank())
            assertTrue("Move ${move.id} missing sharedArtsExplanation", move.sharedArtsExplanation.isNotBlank())
            val styles = move.stylesCsv.trim('|').split('|').filter { it.isNotBlank() }
            assertTrue("Move ${move.id} must have >=1 style", styles.isNotEmpty())
            assertTrue(
                "Move ${move.id} contains unknown style: $styles",
                styles.all { it in allowedStyles }
            )
            observedStyles.addAll(styles)
        }
        assertEquals("All 8 combat styles including Taekwondo must have moves", allowedStyles, observedStyles)
    }

    @Test
    fun roomMoveDaoReturnsMovesWithAllFilterAndStyleFilters() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MatLabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.moveDao()
            val allMoves = MoveCatalogSeed.getAllMoves()
            dao.insertMovesIgnore(allMoves)

            val defaultPage = dao.queryMovesPaged(
                category = "ALL",
                styleFilter = "ALL",
                goalStatus = "ALL",
                query = "",
                sortBy = "effectiveness",
                limit = 20,
                offset = 0
            )
            val totalCount = dao.countFilteredMoves("ALL", "ALL", "ALL", "")
            assertEquals(20, defaultPage.size)
            assertEquals(allMoves.size, totalCount)

            val tkdMoves = dao.queryMovesPaged(
                category = "ALL",
                styleFilter = "Taekwondo",
                goalStatus = "ALL",
                query = "",
                sortBy = "effectiveness",
                limit = 50,
                offset = 0
            )
            assertTrue("Taekwondo filter should return >= 10 moves", tkdMoves.size >= 10)
        } finally {
            db.close()
        }
    }

    @Test
    fun conditioningCoversAllSevenPillarsAndCombosAreSeeded() {
        assertEquals(7, ConditioningCatalogSeed.drills.map { it.category }.toSet().size)
        assertTrue(RealisticComboCatalogSeed.presets.isNotEmpty())
    }

    @Test
    fun gameplanEngineGeneratesCompleteTacticalPlan() {
        val plan = GameplanEngine.generate(
            OpponentInput(
                opponentName = "Test TKD Striker",
                experience = "Amateur",
                opponentHeightCm = 180,
                opponentReachCm = 185,
                userHeightCm = 174,
                userReachCm = 175,
                weightClass = "Lightweight",
                opponentStance = "Southpaw",
                userStance = "Orthodox",
                primaryStyle = "Taekwondo",
                tendencies = listOf("Takedown Spammer", "Heavy Leg Kicker")
            )
        )
        assertTrue(plan.rangeAndFootwork.contains("Open-stance"))
        assertTrue(plan.primaryTargets.contains("side kicks", ignoreCase = true))
        assertTrue(plan.trapsToAvoid.isNotBlank())
        assertTrue(plan.roundByRoundPlan.contains("Round 1"))
    }
}

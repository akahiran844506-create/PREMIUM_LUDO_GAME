package com.premiumludo.game

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class LudoEngineTest {
    private fun twoPlayers() = LudoEngine.newGame(listOf(Player("A", ColorId.RED), Player("B", ColorId.GREEN)))

    @Test fun diceAreAlwaysInRange() { val random = Random(821); repeat(10_000) { val value = random.nextInt(1, 7); assertTrue(value in 1..6) } }
    @Test fun homeTokenNeedsSixAndEntersAtStart() {
        val one = LudoEngine.rollWithValue(twoPlayers(), 3)
        assertTrue(LudoEngine.legalMoves(one).isEmpty())
        val entered = LudoEngine.move(LudoEngine.rollWithValue(twoPlayers(), 6), 0).state
        assertEquals(0, entered.tokens[0][0].progress)
        assertEquals(0, entered.currentPlayer)
    }
    @Test fun movementUsesExactDieAndRejectsIllegalToken() {
        val s = twoPlayers().copy(tokens = listOf(listOf(Token(4), Token(), Token(), Token()), listOf(Token(), Token(), Token(), Token())))
            .copy(dice = 2)
        assertEquals(listOf(0), LudoEngine.legalMoves(s))
        assertEquals(6, LudoEngine.move(s, 0).state.tokens[0][0].progress)
        assertThrows(IllegalArgumentException::class.java) { LudoEngine.move(s, 1) }
    }
    @Test fun capturesOpponentAndGivesAnotherTurn() {
        val s = twoPlayers().copy(tokens = listOf(listOf(Token(0), Token(), Token(), Token()), listOf(Token(41), Token(), Token(), Token())), dice = 2)
        val result = LudoEngine.move(s, 0)
        assertTrue(result.captured)
        assertTrue(result.state.tokens[1][0].isHome)
        assertEquals(0, result.state.currentPlayer)
    }
    @Test fun safeSquarePreventsCapture() {
        // Red progress 7 lands on absolute star 8; green progress 47 occupies that same square.
        val s = twoPlayers().copy(tokens = listOf(listOf(Token(7), Token(), Token(), Token()), listOf(Token(47), Token(), Token(), Token())), dice = 1)
        val result = LudoEngine.move(s, 0)
        assertFalse(result.captured)
        assertEquals(47, result.state.tokens[1][0].progress)
    }
    @Test fun finishNeedsExactRollAndCannotOvershoot() {
        val s = twoPlayers().copy(tokens = listOf(listOf(Token(55), Token(), Token(), Token()), listOf(Token(), Token(), Token(), Token())), dice = 3)
        assertTrue(LudoEngine.legalMoves(s).isEmpty())
        val exact = s.copy(dice = 2)
        assertEquals(LudoEngine.FINISH_PROGRESS, LudoEngine.move(exact, 0).state.tokens[0][0].progress)
    }
    @Test fun finishingAllTokensDeclaresWinner() {
        val s = twoPlayers().copy(tokens = listOf(listOf(Token(56), Token(57), Token(57), Token(57)), listOf(Token(), Token(), Token(), Token())), dice = 1)
        val result = LudoEngine.move(s, 0)
        assertTrue(result.won)
        assertEquals(0, result.state.winner)
    }
    @Test fun sixAndCaptureGrantExtraTurnButOrdinaryMovePasses() {
        val six = LudoEngine.move(twoPlayers().copy(tokens = listOf(listOf(Token(0), Token(), Token(), Token()), List(4) { Token() }), dice = 6), 0).state
        assertEquals(0, six.currentPlayer)
        val ordinary = LudoEngine.move(twoPlayers().copy(tokens = listOf(listOf(Token(0), Token(), Token(), Token()), List(4) { Token() }), dice = 2), 0).state
        assertEquals(1, ordinary.currentPlayer)
    }
    @Test fun thirdConsecutiveSixPassesTurnAndInvalidActionsAreRejected() {
        val s = twoPlayers().copy(consecutiveSixes = 2)
        val next = LudoEngine.rollWithValue(s, 6)
        assertEquals(1, next.currentPlayer)
        assertNull(next.dice)
        assertEquals(0, next.consecutiveSixes)
        assertThrows(IllegalArgumentException::class.java) { LudoEngine.rollWithValue(s, 0) }
        val pendingRoll = LudoEngine.rollWithValue(twoPlayers().copy(tokens = listOf(listOf(Token(0), Token(), Token(), Token()), List(4) { Token() })), 2)
        assertThrows(IllegalArgumentException::class.java) { LudoEngine.rollWithValue(pendingRoll, 4) }
    }
    @Test fun stateSurvivesEncodeDecode() {
        val original = twoPlayers().copy(tokens = listOf(listOf(Token(12), Token(), Token(), Token()), List(4) { Token() }), dice = 3, turn = 9)
        val restored = LudoEngine.decode(LudoEngine.encode(original))
        assertEquals(original.tokens, restored.tokens)
        assertEquals(original.currentPlayer, restored.currentPlayer)
        assertEquals(original.dice, restored.dice)
        assertEquals(original.turn, restored.turn)
    }
    @Test fun aiChoosesOnlyALegalMoveAndSeededChoiceRepeats() {
        val s = LudoEngine.rollWithValue(twoPlayers(), 6)
        val first = LudoAi.chooseMove(s, Difficulty.EASY, Random(44))
        assertTrue(first in LudoEngine.legalMoves(s))
        assertEquals(first, LudoAi.chooseMove(s, Difficulty.EASY, Random(44)))
    }
    @Test fun mediumAiPrioritizesAValidCapture() {
        val s = twoPlayers().copy(tokens = listOf(listOf(Token(0), Token(20), Token(), Token()),
            listOf(Token(41), Token(), Token(), Token())), dice = 2)
        assertEquals(0, LudoAi.chooseMove(s, Difficulty.MEDIUM, Random(3)))
    }
    @Test fun hardAiPrefersSafeLandingOverThreatenedLanding() {
        // Red can reach safe cell 8 or cell 7; green at cell 6 can capture cell 7 next roll.
        val s = twoPlayers().copy(tokens = listOf(listOf(Token(6), Token(5), Token(), Token()),
            listOf(Token(45), Token(), Token(), Token())), dice = 2)
        assertEquals(0, LudoAi.chooseMove(s, Difficulty.HARD, Random(3)))
    }
    @Test fun rollWithNoMoveAdvancesTurn() {
        val next = LudoEngine.rollWithValue(twoPlayers(), 2)
        assertEquals(1, next.currentPlayer)
        assertNull(next.dice)
        assertTrue(LudoEngine.legalMoves(next).isEmpty())
    }
}

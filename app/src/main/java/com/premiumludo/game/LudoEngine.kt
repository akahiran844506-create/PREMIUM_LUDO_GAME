package com.premiumludo.game

import kotlin.random.Random

enum class ColorId { RED, GREEN, YELLOW, BLUE }
enum class Difficulty { EASY, MEDIUM, HARD }

data class Player(val name: String, val color: ColorId, val isComputer: Boolean = false, val difficulty: Difficulty = Difficulty.EASY)
data class Token(val progress: Int = -1) { val isHome: Boolean get() = progress == -1; val isFinished: Boolean get() = progress == LudoEngine.FINISH_PROGRESS }
data class GameState(
    val players: List<Player>, val tokens: List<List<Token>>, val currentPlayer: Int = 0,
    val dice: Int? = null, val consecutiveSixes: Int = 0, val winner: Int? = null,
    val turn: Int = 0, val lastMessage: String = "Roll the dice"
) {
    val current: Player get() = players[currentPlayer]
}
data class MoveResult(val state: GameState, val captured: Boolean, val won: Boolean)

/** Pure, UI-independent rules for the standard 4-colour cross-and-home-lane board. */
object LudoEngine {
    const val TOKENS_PER_PLAYER = 4
    const val FINISH_PROGRESS = 57
    private const val TRACK_CELLS = 52
    private val safeCells = setOf(0, 8, 13, 21, 26, 34, 39, 47)
    private val starts = mapOf(ColorId.RED to 0, ColorId.GREEN to 13, ColorId.YELLOW to 26, ColorId.BLUE to 39)

    fun newGame(players: List<Player>): GameState {
        require(players.size in 2..4) { "Ludo needs 2, 3, or 4 players" }
        require(players.map { it.color }.distinct().size == players.size) { "Player colours must be unique" }
        return GameState(players, List(players.size) { List(TOKENS_PER_PLAYER) { Token() } })
    }

    fun legalMoves(state: GameState): List<Int> {
        val die = state.dice ?: return emptyList()
        if (state.winner != null) return emptyList()
        return state.tokens[state.currentPlayer].indices.filter { token ->
            val p = state.tokens[state.currentPlayer][token].progress
            when { p == -1 -> die == 6; p < FINISH_PROGRESS -> p + die <= FINISH_PROGRESS; else -> false }
        }
    }

    /** Takes a value from the caller's injected random source, which makes tests reproducible. */
    fun roll(state: GameState, random: Random): GameState = rollWithValue(state, random.nextInt(1, 7))

    fun rollWithValue(state: GameState, value: Int): GameState {
        require(state.winner == null) { "The game is over" }
        require(state.dice == null) { "A roll is already waiting for a move" }
        require(value in 1..6) { "A die must be between 1 and 6" }
        val sixes = if (value == 6) state.consecutiveSixes + 1 else 0
        if (sixes == 3) return state.copy(currentPlayer = (state.currentPlayer + 1) % state.players.size, dice = null,
            consecutiveSixes = 0, turn = state.turn + 1, lastMessage = "Three sixes — turn passed")
        val rolled = state.copy(dice = value, consecutiveSixes = sixes, lastMessage = if (value == 6) "Six! Move a token or enter from home" else "Choose a highlighted token")
        if (legalMoves(rolled).isNotEmpty()) return rolled
        val extraTurn = value == 6
        return rolled.copy(currentPlayer = if (extraTurn) state.currentPlayer else (state.currentPlayer + 1) % state.players.size,
            dice = null, consecutiveSixes = if (extraTurn) sixes else 0, turn = state.turn + if (extraTurn) 0 else 1,
            lastMessage = "No legal move" + if (extraTurn) " — roll again" else " — next player")
    }

    fun move(state: GameState, tokenIndex: Int): MoveResult {
        require(tokenIndex in legalMoves(state)) { "Illegal token move" }
        val player = state.currentPlayer
        val die = requireNotNull(state.dice)
        val old = state.tokens[player][tokenIndex].progress
        val newProgress = if (old == -1) 0 else old + die
        val ownColor = state.players[player].color
        val changed = state.tokens.mapIndexed { pi, group ->
            if (pi == player) group.mapIndexed { ti, token -> if (ti == tokenIndex) Token(newProgress) else token } else group
        }.toMutableList()
        var captured = false
        if (newProgress in 0..51) {
            val landing = absoluteCell(ownColor, newProgress)
            if (landing !in safeCells) {
                for (pi in changed.indices) if (pi != player) {
                    changed[pi] = changed[pi].map { token ->
                        if (token.progress in 0..51 && absoluteCell(state.players[pi].color, token.progress) == landing) {
                            captured = true; Token()
                        } else token
                    }
                }
            }
        }
        val won = changed[player].all { it.progress == FINISH_PROGRESS }
        val extra = die == 6 || captured || newProgress == FINISH_PROGRESS
        val next = if (extra || won) player else (player + 1) % state.players.size
        val nextState = state.copy(tokens = changed, currentPlayer = next, dice = null,
            consecutiveSixes = if (extra) state.consecutiveSixes else 0,
            winner = if (won) player else null,
            turn = state.turn + if (extra || won) 0 else 1,
            lastMessage = when { won -> "${state.current.name} wins!"; captured -> "Captured! ${state.current.name} plays again"; newProgress == FINISH_PROGRESS -> "Token home! ${state.current.name} plays again"; die == 6 -> "Six — ${state.current.name} plays again"; else -> "${state.current.name} moved" })
        return MoveResult(nextState, captured, won)
    }

    fun absoluteCell(color: ColorId, progress: Int): Int {
        require(progress in 0..51)
        return (starts.getValue(color) + progress) % TRACK_CELLS
    }

    fun isSafeCell(absoluteCell: Int) = absoluteCell in safeCells

    /** Compact stable representation for DataStore recovery. Player names are Base64 encoded. */
    fun encode(state: GameState): String {
        val names = state.players.joinToString(",") { "${it.name.toByteArray(Charsets.UTF_8).joinToString("") { b -> "%02x".format(b.toInt() and 0xff) }}:${it.color}:${it.isComputer}:${it.difficulty}" }
        val tokens = state.tokens.joinToString(";") { group -> group.joinToString(",") { it.progress.toString() } }
        return listOf(names, tokens, state.currentPlayer, state.dice ?: 0, state.consecutiveSixes, state.winner ?: -1, state.turn).joinToString("|")
    }

    fun decode(value: String): GameState = runCatching {
        val parts = value.split('|'); val players = parts[0].split(',').map { entry ->
            val p = entry.split(':'); val bytes = p[0].chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            Player(String(bytes, Charsets.UTF_8), ColorId.valueOf(p[1]), p[2].toBoolean(), Difficulty.valueOf(p[3]))
        }
        val groups = parts[1].split(';').map { it.split(',').map { n -> Token(n.toInt()) } }
        val current = parts[2].toInt(); val die = parts[3].toInt(); val sixes = parts[4].toInt(); val winner = parts[5].toInt(); val turn = parts[6].toInt()
        require(players.size in 2..4 && groups.size == players.size && groups.all { it.size == 4 })
        require(current in players.indices && (die == 0 || die in 1..6) && sixes in 0..2 && (winner == -1 || winner in players.indices))
        require(groups.flatten().all { it.progress in -1..FINISH_PROGRESS })
        GameState(players, groups, current, die.takeIf { it != 0 }, sixes, winner.takeIf { it >= 0 }, turn, "Game restored")
    }.getOrThrow()
}

object LudoAi {
    fun chooseMove(state: GameState, difficulty: Difficulty, random: Random): Int {
        val legal = LudoEngine.legalMoves(state)
        require(legal.isNotEmpty())
        if (difficulty == Difficulty.EASY) return legal[random.nextInt(legal.size)]
        val ranked = legal.map { idx -> idx to score(state, idx, difficulty) }.sortedByDescending { it.second }
        if (difficulty == Difficulty.MEDIUM) return ranked.first().first
        return ranked.first().first
    }

    private fun score(s: GameState, tokenIndex: Int, difficulty: Difficulty): Int {
        val hard = difficulty == Difficulty.HARD
        val die = s.dice!!; val old = s.tokens[s.currentPlayer][tokenIndex].progress
        if (old == -1) return if (hard) 42 else 30
        val next = old + die
        val color = s.current.color
        var score = die * if (hard) 2 else 3
        if (next == LudoEngine.FINISH_PROGRESS) score += if (hard) 150 else 110
        if (next in 0..51) {
            val abs = LudoEngine.absoluteCell(color, next)
            if (LudoEngine.isSafeCell(abs)) score += if (hard) 38 else 24
            val captures = s.tokens.indices.filter { it != s.currentPlayer }.sumOf { pi -> s.tokens[pi].count { t -> t.progress in 0..51 && LudoEngine.absoluteCell(s.players[pi].color, t.progress) == abs } }
            score += captures * if (hard) 105 else 90
            if (next >= 46) score += if (hard) 24 else 18
            if (s.tokens[s.currentPlayer].any { it.progress in 0..51 && it.progress != old && LudoEngine.absoluteCell(color, it.progress) == abs }) score -= 8
            if (hard) {
                val threatened = s.tokens.indices.filter { it != s.currentPlayer }.any { pi ->
                    s.tokens[pi].any { enemy -> enemy.progress in 0..51 && (1..6).any { roll ->
                        enemy.progress + roll <= 51 && LudoEngine.absoluteCell(s.players[pi].color, enemy.progress + roll) == abs
                    } }
                }
                if (threatened && !LudoEngine.isSafeCell(abs)) score -= 45
            }
        } else score += if (hard) 50 else 40
        return score
    }
}

package io.github.realmrlogan.pinchpot.play

import kotlin.math.abs
import kotlin.math.max

private const val WALK_IN = 1.1f       // tiles a second, until it is on the table
private const val STANDS_AT = 7.6f
private const val STRIDE = 0.8f        // how far it comes each time round
private const val HOME_AT = 0.7f       // it has won when it gets here
private const val MARK_S = 1.6f        // a warning shows for this long
const val BLOB_HURT = 14f

enum class Move { REST, CALL, SPIT, ROLL, LULL, SHIFT, STRIDE }

/** What each boss does, over and over. */
private fun movesOf(k: BossKind) = when (k) {
    BossKind.CRUST -> arrayOf(Move.SPIT, Move.CALL, Move.STRIDE, Move.CALL, Move.SHIFT)
    BossKind.BARNACLE -> arrayOf(Move.ROLL, Move.CALL, Move.SHIFT, Move.ROLL, Move.SPIT, Move.CALL, Move.STRIDE)
    BossKind.CINDER -> arrayOf(Move.SPIT, Move.CALL, Move.SPIT, Move.SHIFT, Move.CALL, Move.STRIDE)
    BossKind.HUSH -> arrayOf(Move.LULL, Move.CALL, Move.SHIFT, Move.SPIT, Move.CALL, Move.SHIFT, Move.STRIDE)
    BossKind.GREAT -> arrayOf(Move.SPIT, Move.CALL, Move.ROLL, Move.SHIFT, Move.LULL, Move.CALL, Move.SPIT, Move.SHIFT, Move.CALL, Move.STRIDE)
}

/** Three rows high, and it comes a little nearer each time round. */
class Boss(val kind: BossKind, tough: Float) {
    val full = kind.hp * tough
    var hp = full
    /** The middle one of its three rows; it glides to a new one. */
    var row = 2; var rowNow = 2f
    var x = COLS + 2.2f; private var goal = STANDS_AT
    var move = Move.REST; private var at = -1; private var left = 2.5f
    /** Seconds since its last move began and since it was hit, for the drawing. */
    var acted = 9f; var hurt = 9f; var age = 0f
    /** The crust the last boss grows back at each third of its health. Pellets hardly scratch it. */
    var crust = if (kind == BossKind.GREAT) CRUST else 0f
    /** Which third of its health it is in: 0, 1, 2. */
    var third = 0; private set
    private val moves = movesOf(kind)
    val striding get() = abs(x - goal) > 0.01f && age > 0f

    fun covers(r: Int) = abs(r - row) <= 1

    fun step(run: Run) {
        age += STEP_S; acted += STEP_S; hurt += STEP_S
        rowNow += (row - rowNow).coerceIn(-1.4f * STEP_S, 1.4f * STEP_S)
        if (x > goal) { x = max(goal, x - (if (goal == STANDS_AT) WALK_IN else 0.6f) * STEP_S); run.flatten(this) }
        if (x <= HOME_AT) { run.lose(); return }
        val now = (3 - hp / full * 3).toInt().coerceIn(0, 2)
        if (now > third) { third = now; if (kind == BossKind.GREAT) { crust = CRUST; run.tell(What.CRUST, x, row) } }
        left -= STEP_S * (1f + 0.22f * third)
        if (left > 0f) return
        at = (at + 1) % moves.size; move = moves[at]; acted = 0f
        val more = kind.ordinal / 2 + third
        left = when (move) {
            Move.REST -> 1f
            Move.CALL -> { run.call(2 + kind.ordinal + third); 6.5f }
            Move.SPIT -> { run.mark(1 + more, MARK_S); 4f }
            Move.ROLL -> { run.bowl(this); 4f }
            Move.LULL -> { run.lull(2 + more); 4f }
            Move.SHIFT -> { row = if (row == 2) (if (run.random.nextBoolean()) 1 else 3) else if (run.random.nextInt(3) == 0) 4 - row else 2; run.flatten(this); 2.5f }
            Move.STRIDE -> { goal -= STRIDE; 2.5f }
        }
        run.tell(What.BOSS, x, row, move.ordinal)
    }

    companion object { const val CRUST = 80f }
}

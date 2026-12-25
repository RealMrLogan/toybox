package io.github.realmrlogan.sandyclaws.progress

const val LEVELS_PER_BEACH = 12
const val WINS_TO_MOVE_ON = 9      // of a beach's 12 levels, to open the next one
const val STARFISH_PER_REWARD = 10
const val SKIP_AFTER = 5           // failed tries before a level can be skipped

/** One level: [beach] and [number] both count from 0. */
data class LevelId(val beach: Int, val number: Int)

/** The three starfish of a level. Each is earned for its own feat, on any try, and never lost. */
enum class Feat { CLEAR, SPARE, GOLD }

/** Cosmetics, in the order they are earned. One of each [Slot] is worn at a time. */
enum class Reward(val slot: Slot) {
    SLINGSHOT_1(Slot.SLINGSHOT), HAT_1(Slot.HAT),
    SLINGSHOT_2(Slot.SLINGSHOT), HAT_2(Slot.HAT),
    SLINGSHOT_3(Slot.SLINGSHOT), HAT_3(Slot.HAT),
    SLINGSHOT_4(Slot.SLINGSHOT), TRAIL_1(Slot.TRAIL), HAT_4(Slot.HAT),
    SLINGSHOT_5(Slot.SLINGSHOT), TRAIL_2(Slot.TRAIL), HAT_5(Slot.HAT),
    SLINGSHOT_6(Slot.SLINGSHOT), TRAIL_3(Slot.TRAIL), HAT_6(Slot.HAT),
    SLINGSHOT_7(Slot.SLINGSHOT), TRAIL_4(Slot.TRAIL), HAT_7(Slot.HAT);

    /** [TRAIL]s follow a flying shell. */
    enum class Slot { SLINGSHOT, HAT, TRAIL }

    val starfishNeeded get() = (ordinal + 1) * STARFISH_PER_REWARD
}

/** Everything kept between games. */
data class Profile(
    val feats: Map<LevelId, Set<Feat>> = emptyMap(),
    val skipped: Set<LevelId> = emptySet(),
    val failedTries: Map<LevelId, Int> = emptyMap(), // since the last win
    val worn: Map<Reward.Slot, Reward> = emptyMap(),
    val muted: Boolean = false,
)

/** Port: where the profile is kept. The rules don't know it's SharedPreferences. */
interface ProfileStore {
    fun load(): Profile
    fun save(p: Profile)
}

/** What opens when, what has been earned, and what is worn. Every change is saved straight away. */
class Progress(private val store: ProfileStore, private val beaches: Int) {
    var profile = store.load(); private set

    val starfish get() = profile.feats.values.sumOf { it.size }
    val muted get() = profile.muted

    fun feats(level: LevelId) = profile.feats[level].orEmpty()
    fun won(level: LevelId) = Feat.CLEAR in feats(level)
    fun wins(beach: Int) = profile.feats.count { (id, feats) -> id.beach == beach && Feat.CLEAR in feats }
    fun failedTries(level: LevelId) = profile.failedTries[level] ?: 0

    fun isOpen(beach: Int): Boolean = beach == 0 || (beach < beaches && wins(beach - 1) >= WINS_TO_MOVE_ON)

    fun isOpen(level: LevelId): Boolean {
        if (!isOpen(level.beach)) return false
        if (level.number == 0) return true
        val before = level.copy(number = level.number - 1)
        return won(before) || before in profile.skipped || won(level)
    }

    /** The first open level still to win on a beach, or null if there is none. */
    fun current(beach: Int): LevelId? =
        (0 until LEVELS_PER_BEACH).map { LevelId(beach, it) }.let { all ->
            all.firstOrNull { isOpen(it) && !won(it) && it !in profile.skipped } ?: all.firstOrNull { isOpen(it) && !won(it) }
        }

    /** The level after this one if it can be played, which may be the first of the next beach. */
    fun next(level: LevelId): LevelId? {
        val after = if (level.number + 1 < LEVELS_PER_BEACH) level.copy(number = level.number + 1) else LevelId(level.beach + 1, 0)
        return after.takeIf { it.beach < beaches && isOpen(it) }
    }

    /** Records a win, and gives the rewards it unlocked. */
    fun win(level: LevelId, spare: Boolean, gold: Boolean): List<Reward> {
        val had = starfish
        val earned = buildSet { add(Feat.CLEAR); if (spare) add(Feat.SPARE); if (gold) add(Feat.GOLD) }
        update(profile.copy(
            feats = profile.feats + (level to feats(level) + earned),
            failedTries = profile.failedTries - level,
        ))
        return Reward.entries.filter { it.starfishNeeded in had + 1..starfish }
    }

    fun fail(level: LevelId) = update(profile.copy(failedTries = profile.failedTries + (level to failedTries(level) + 1)))

    fun canSkip(level: LevelId) = !won(level) && failedTries(level) >= SKIP_AFTER

    /** Opens the next level without winning this one. False if that isn't on offer. */
    fun skip(level: LevelId): Boolean {
        if (!canSkip(level)) return false
        update(profile.copy(skipped = profile.skipped + level))
        return true
    }

    fun owns(reward: Reward) = starfish >= reward.starfishNeeded

    fun worn(slot: Reward.Slot): Reward? = profile.worn[slot]?.takeIf { it.slot == slot && owns(it) }

    /** Puts a reward on, or takes it off if it is on. False if it isn't earned yet. */
    fun toggle(reward: Reward): Boolean {
        if (!owns(reward)) return false
        val on = worn(reward.slot) == reward
        update(profile.copy(worn = if (on) profile.worn - reward.slot else profile.worn + (reward.slot to reward)))
        return true
    }

    fun mute(on: Boolean) = update(profile.copy(muted = on))

    private fun update(p: Profile) {
        profile = p
        store.save(p)
    }
}

package io.github.realmrlogan.sandyclaws.play

import android.content.res.Resources
import android.graphics.Bitmap
import io.github.realmrlogan.sandyclaws.Palette
import io.github.realmrlogan.sandyclaws.R
import io.github.realmrlogan.sandyclaws.picture
import io.github.realmrlogan.sandyclaws.progress.Reward

/** Pixels per metre in the sprite files; beach pictures have their own scale. */
const val SPRITE_PX = 150f

fun Reward.pictureId() = when (this) {
    Reward.SLINGSHOT_1 -> R.drawable.slingshot_1
    Reward.SLINGSHOT_2 -> R.drawable.slingshot_2
    Reward.SLINGSHOT_3 -> R.drawable.slingshot_3
    Reward.SLINGSHOT_4 -> R.drawable.slingshot_4
    Reward.SLINGSHOT_5 -> R.drawable.slingshot_5
    Reward.SLINGSHOT_6 -> R.drawable.slingshot_6
    Reward.SLINGSHOT_7 -> R.drawable.slingshot_7
    Reward.HAT_1 -> R.drawable.crab_hat_1
    Reward.HAT_2 -> R.drawable.crab_hat_2
    Reward.HAT_3 -> R.drawable.crab_hat_3
    Reward.HAT_4 -> R.drawable.crab_hat_4
    Reward.HAT_5 -> R.drawable.crab_hat_5
    Reward.HAT_6 -> R.drawable.crab_hat_6
    Reward.HAT_7 -> R.drawable.crab_hat_7
    Reward.TRAIL_1 -> R.drawable.trail_1
    Reward.TRAIL_2 -> R.drawable.trail_2
    Reward.TRAIL_3 -> R.drawable.trail_3
    Reward.TRAIL_4 -> R.drawable.trail_4
}

private fun elastic(worn: Reward?) = when (worn) {
    Reward.SLINGSHOT_1 -> Palette.ELASTIC_1
    Reward.SLINGSHOT_2 -> Palette.ELASTIC_2
    Reward.SLINGSHOT_3 -> Palette.ELASTIC_3
    Reward.SLINGSHOT_4 -> Palette.ELASTIC_4
    Reward.SLINGSHOT_5 -> Palette.ELASTIC_5
    Reward.SLINGSHOT_6 -> Palette.ELASTIC_6
    Reward.SLINGSHOT_7 -> Palette.ELASTIC_7
    else -> Palette.ELASTIC
}

class CrabFaces(val happy: Bitmap, val worried: Bitmap, val popped: Bitmap)

/** The crayon pictures. They are drawn ahead of time: making wax strokes every frame is too slow for old tablets. */
class Sprites(private val res: Resources, slingshotLook: Reward?, hatLook: Reward?, trailLook: Reward?) {
    val slingshot = load(slingshotLook?.pictureId() ?: R.drawable.slingshot)
    val elastic = elastic(slingshotLook)
    val hat = hatLook?.let { load(it.pictureId()) }
    val trail = trailLook?.let { load(it.pictureId()) }

    val ammo = mapOf(
        Ammo.COCKLE to load(R.drawable.cockle),
        Ammo.SCALLOP to load(R.drawable.scallop),
        Ammo.BALLOON to load(R.drawable.balloon),
        Ammo.WHELK to load(R.drawable.whelk),
        Ammo.COCONUT to load(R.drawable.coconut),
        Ammo.CONCH to load(R.drawable.conch),
    )
    val crabs = mapOf(
        Crab.PLAIN to CrabFaces(load(R.drawable.crab), load(R.drawable.crab_worried), load(R.drawable.crab_popped)),
        Crab.BUCKET to CrabFaces(load(R.drawable.bucket_crab), load(R.drawable.bucket_crab_worried), load(R.drawable.bucket_crab_popped)),
        Crab.KING to CrabFaces(load(R.drawable.king_crab), load(R.drawable.king_crab_worried), load(R.drawable.king_crab_popped)),
        Crab.HERMIT to CrabFaces(load(R.drawable.hermit_crab), load(R.drawable.hermit_crab_worried), load(R.drawable.hermit_crab_popped)),
    )
    val bucket = load(R.drawable.bucket)
    val crown = load(R.drawable.crown)
    val starfish = load(R.drawable.starfish)
    val ball = load(R.drawable.ball)
    val signpost = load(R.drawable.signpost)
    val flagpole = load(R.drawable.flagpole)
    val flag = load(R.drawable.flag_0, R.drawable.flag_1, R.drawable.flag_2)
    val tide = load(R.drawable.tide)
    val splash = load(R.drawable.splash_big)
    val drops = load(R.drawable.splash_0, R.drawable.splash_1, R.drawable.splash_2)

    private val soggyCrumbs = load(R.drawable.crumb_soggy_0, R.drawable.crumb_soggy_1, R.drawable.crumb_soggy_2)
    private val crumbs = mapOf(
        Material.SAND to load(R.drawable.crumb_sand_0, R.drawable.crumb_sand_1, R.drawable.crumb_sand_2),
        Material.WOOD to load(R.drawable.crumb_wood_0, R.drawable.crumb_wood_1, R.drawable.crumb_wood_2),
        Material.GLASS to load(R.drawable.crumb_glass_0, R.drawable.crumb_glass_1, R.drawable.crumb_glass_2),
        Material.STONE to load(R.drawable.crumb_stone_0, R.drawable.crumb_stone_1, R.drawable.crumb_stone_2),
    )

    // Whole, cracked and crumbling.
    private val blocks = mapOf(
        Block(Material.SAND, Shape.BLOCK) to load(R.drawable.sand_block_0, R.drawable.sand_block_1, R.drawable.sand_block_2),
        Block(Material.SAND, Shape.PILLAR) to load(R.drawable.sand_pillar_0, R.drawable.sand_pillar_1, R.drawable.sand_pillar_2),
        Block(Material.SAND, Shape.SLAB) to load(R.drawable.sand_slab_0, R.drawable.sand_slab_1, R.drawable.sand_slab_2),
        Block(Material.SAND, Shape.TURRET) to load(R.drawable.sand_turret_0, R.drawable.sand_turret_1, R.drawable.sand_turret_2),
        Block(Material.WOOD, Shape.BLOCK) to load(R.drawable.wood_block_0, R.drawable.wood_block_1, R.drawable.wood_block_2),
        Block(Material.WOOD, Shape.PILLAR) to load(R.drawable.wood_pillar_0, R.drawable.wood_pillar_1, R.drawable.wood_pillar_2),
        Block(Material.WOOD, Shape.SLAB) to load(R.drawable.wood_slab_0, R.drawable.wood_slab_1, R.drawable.wood_slab_2),
        Block(Material.GLASS, Shape.BLOCK) to load(R.drawable.glass_block_0, R.drawable.glass_block_1, R.drawable.glass_block_2),
        Block(Material.GLASS, Shape.PILLAR) to load(R.drawable.glass_pillar_0, R.drawable.glass_pillar_1, R.drawable.glass_pillar_2),
        Block(Material.GLASS, Shape.SLAB) to load(R.drawable.glass_slab_0, R.drawable.glass_slab_1, R.drawable.glass_slab_2),
        Block(Material.STONE, Shape.BLOCK) to load(R.drawable.stone_block_0, R.drawable.stone_block_1, R.drawable.stone_block_2),
        Block(Material.STONE, Shape.PILLAR) to load(R.drawable.stone_pillar_0, R.drawable.stone_pillar_1, R.drawable.stone_pillar_2),
        Block(Material.STONE, Shape.SLAB) to load(R.drawable.stone_slab_0, R.drawable.stone_slab_1, R.drawable.stone_slab_2),
        Block(Material.WOOD, Shape.SIGN) to load(R.drawable.sign_0, R.drawable.sign_1, R.drawable.sign_2),
    )
    private val soggy = mapOf(
        Shape.BLOCK to load(R.drawable.soggy_block_0, R.drawable.soggy_block_1),
        Shape.PILLAR to load(R.drawable.soggy_pillar_0, R.drawable.soggy_pillar_1),
        Shape.SLAB to load(R.drawable.soggy_slab_0, R.drawable.soggy_slab_1),
        Shape.TURRET to load(R.drawable.soggy_turret_0, R.drawable.soggy_turret_1),
    )

    fun block(t: Thing, kind: Block): Bitmap {
        if (t.soggy) return soggy.getValue(kind.shape)[if (t.health > 0.6) 0 else 1]
        return blocks.getValue(kind)[if (t.health > 0.85) 0 else if (t.health > 0.4) 1 else 2]
    }

    fun crumbs(t: Thing, kind: Block) = if (t.soggy) soggyCrumbs else crumbs.getValue(kind.material)

    /** A crab that has lost its bucket or crown is a plain one. */
    fun faces(t: Thing, crab: Crab) = crabs.getValue(if (t.bumps < crab.bumps && t.bumps > 0) Crab.PLAIN else crab)

    private fun load(vararg ids: Int) = ids.map { load(it) }
    private fun load(id: Int) = res.picture(id)
}

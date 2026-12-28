package io.github.realmrlogan.skidderwink.scene

import io.github.realmrlogan.skidderwink.play.Place

/** Something that lies about. [reach] is how far it spreads from its middle, and [high] how tall it is. */
class Prop(val model: String, val reach: Float, val high: Float)

/** The light and the colours of a place, as 0xRRGGBB. [plastic] is what the road is made of, and [beyond] what's around the table. */
class Look(val light: Int, val shade: Int, val shadow: Int, val plastic: Int, val kerb: Int, val bricks: IntArray, val beyond: Int, val tint: Int, vararg val props: Prop)

fun lookOf(p: Place) = LOOKS[p.ordinal]

private val LOOKS = listOf(
    Look(
        0x9A8C78, 0x9C94A0, 0x3A1F2E, 0x54607A, 0xE4483B, intArrayOf(0xE4483B, 0xF7C23C, 0x3E7FC4), 0x8A5F42, 0xFFFFFF,
        Prop("slipper", 2.6f, 1.8f), Prop("beach-ball", 1.5f, 3.0f), Prop("blocks", 1.6f, 2.4f), Prop("top", 1.7f, 3.2f), Prop("crayons", 2.6f, 0.6f), Prop("dominoes", 1.3f, 1.7f),
    ),
    Look(
        0xA69A84, 0x99A0AC, 0x3B4A6B, 0x4A8CA8, 0xF08A35, intArrayOf(0xF7C23C, 0xFFF3DC, 0xF08A35), 0xBFD9E0, 0xFFFFFF,
        Prop("bowl", 1.8f, 1.2f), Prop("mug", 2.2f, 2.4f), Prop("milk-carton", 1.1f, 3.3f), Prop("toast", 1.7f, 0.6f), Prop("egg", 0.9f, 2.7f), Prop("berries", 1.4f, 1.2f), Prop("spoon", 2.2f, 0.4f),
    ),
    Look(
        0x9E9478, 0x9298A0, 0x25452F, 0x6A5D55, 0xF7C23C, intArrayOf(0xC96F4A, 0xEBC592, 0xC96F4A), 0x6FA35A, 0xFFFFFF,
        Prop("station", 2.4f, 2.3f), Prop("house", 1.8f, 2.8f), Prop("cottage", 1.8f, 2.8f), Prop("round-tree", 1.0f, 2.8f), Prop("tree", 1.1f, 3.1f), Prop("cow", 1.4f, 1.7f),
    ),
    Look(
        0xAA9A70, 0x8FA0A6, 0x2E3A22, 0x7C5A86, 0xF0A3B4, intArrayOf(0xD0693F, 0xE9B48C, 0xD0693F), 0x6B4A35, 0xFFFFFF,
        Prop("watering-can", 2.9f, 2.7f), Prop("flowerpot", 1.3f, 3.6f), Prop("mushroom", 1.1f, 1.9f), Prop("snail", 1.5f, 2.0f), Prop("ladybird", 1.3f, 0.8f), Prop("daisies", 1.4f, 1.6f),
    ),
    Look(
        0x6C74A8, 0x7C80B8, 0x12143A, 0x82759E, 0x7FE0D0, intArrayOf(0x7FE0D0, 0xFFE48A, 0xF0A3D0), 0x1E2250, 0xFFFFFF,
        Prop("teddy", 1.8f, 3.4f), Prop("books", 2.0f, 1.4f), Prop("clock", 1.3f, 3.2f), Prop("moon-lamp", 1.6f, 3.4f), Prop("stars", 1.6f, 0.3f),
    ),
    Look(
        0xA89078, 0x9A929C, 0x4A2A22, 0x3F7F78, 0xF7C23C, intArrayOf(0xEBC592, 0xD9A066, 0xEBC592), 0xB98A5E, 0xFFFFFF,
        Prop("cat", 2.8f, 2.1f), Prop("cushion", 2.0f, 1.4f), Prop("wool", 3.1f, 2.4f), Prop("toy-fish", 2.3f, 0.7f), Prop("toy-mouse", 3.1f, 1.3f), Prop("dish", 1.3f, 0.8f),
    ),
)

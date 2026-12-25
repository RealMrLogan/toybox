package io.github.realmrlogan.scamper.scene

import io.github.realmrlogan.scamper.play.Zone

/** Something that grows or stands beside the path. [reach] is how far it spreads from its middle, in metres. */
class Prop(val model: String, val reach: Float)

/**
 * The light in a zone, as 0xRRGGBB, and what stands beside the path. [light] comes from the sun and [shade] from everywhere else;
 * [bankY] is how high the banks lie. Copied from the art set's manifest; a test keeps the two the same.
 */
class Look(val sky: Int, val fog: Int, val light: Int, val shade: Int, val shadow: Int, val bankY: Float, vararg val props: Prop)

fun lookOf(zone: Zone) = LOOKS[zone.ordinal]

private val LOOKS = listOf(
    Look(
        sky = 0x59C7E6, fog = 0xD9F2D4, light = 0xFFF4D2, shade = 0xA9C4D6, shadow = 0x1C5A4B, bankY = 0.0f,
        Prop("palm", 2.1f), Prop("fig-tree", 2.5f), Prop("fern", 1.2f), Prop("giant-bloom", 0.9f), Prop("toadstools", 1.0f), Prop("bush", 1.1f),
    ),
    Look(
        sky = 0x4FB4EE, fog = 0xD3F1F5, light = 0xFFFAF0, shade = 0xA8C2E6, shadow = 0x165A72, bankY = -0.6f,
        Prop("mangrove", 1.9f), Prop("reeds", 1.0f), Prop("lily-pads", 1.8f), Prop("stilt-hut", 2.0f), Prop("flamingo", 0.7f), Prop("river-rocks", 1.4f),
    ),
    Look(
        sky = 0xE58FB0, fog = 0xFFE2BB, light = 0xFFEEC2, shade = 0xC3B3DC, shadow = 0x5D4A78, bankY = 0.0f,
        Prop("broken-column", 0.7f), Prop("temple", 2.7f), Prop("stone-head", 0.8f), Prop("blossom-tree", 2.0f), Prop("urns", 1.1f), Prop("archway", 1.7f),
    ),
    Look(
        sky = 0x3FA9DC, fog = 0xFFD9A8, light = 0xFFF0CC, shade = 0xC9AED0, shadow = 0x7C3148, bankY = 0.0f,
        Prop("saguaro", 1.1f), Prop("barrel-cactus", 1.2f), Prop("mesa", 3.1f), Prop("mine-cart", 1.3f), Prop("rock-arch", 3.1f), Prop("dry-tree", 1.0f),
    ),
    Look(
        sky = 0x120F2E, fog = 0x2F2A66, light = 0xDFE4FF, shade = 0x9490DD, shadow = 0x0C0A22, bankY = 0.0f,
        Prop("crystal-cluster", 1.2f), Prop("glow-shrooms", 1.1f), Prop("stalagmites", 1.3f), Prop("lantern", 0.6f), Prop("geode", 1.1f), Prop("glow-fern", 1.1f),
    ),
    Look(
        sky = 0x4F9FE6, fog = 0xFFE0D6, light = 0xFFF3DC, shade = 0xA9BDEE, shadow = 0x3F62A8, bankY = 0.0f,
        Prop("snowy-pine", 1.6f), Prop("cabin", 1.9f), Prop("igloo", 1.7f), Prop("ice-spikes", 1.1f), Prop("snow-boulders", 1.5f), Prop("ski-post", 0.8f),
    ),
    Look(
        sky = 0x5F86F2, fog = 0xFFD3E6, light = 0xFFF4E0, shade = 0xBDB4EE, shadow = 0x6C58B8, bankY = -2.2f,
        Prop("sky-tree", 1.7f), Prop("sky-falls", 2.1f), Prop("sky-mill", 1.5f), Prop("balloons", 1.6f), Prop("cloud-heap", 1.9f), Prop("star-lamp", 0.7f),
    ),
)

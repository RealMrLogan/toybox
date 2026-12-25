package io.github.realmrlogan.wigglewatt.screens

import io.github.realmrlogan.wigglewatt.play.Goal
import io.github.realmrlogan.wigglewatt.play.Level

/** What a round asks for, in a few words. */
fun goalOf(l: Level) = when (l.goal) {
    Goal.GROW -> "Grow to ${l.target} watts"; Goal.SIGNS -> "Light ${l.target} signs"; Goal.MOTHS -> "Catch ${l.target} moths"; Goal.CATCH -> "Catch ${l.target} rivals"
    Goal.CROWN -> "Wear the crown for ${l.target} seconds"; Goal.BOSS -> "Ring ${l.boss!!.title}"; Goal.ENDLESS -> "Shine all night"
}

/** How to do it, the first time that something is new. */
fun tipOf(l: Level) = if (l.rush) "" else when (l.index) {
    0 -> if (l.endless) "" else "Slide your thumb to steer. Eat the sparks!"
    1 -> "Draw a ring round a sign with your own tail"
    2 -> "Sparks in a ring count double"
    3 -> "Moths flee from your nose. Ring them!"
    4 -> "Let rivals bump into you, or ring them"
    6 -> "Be the brightest one around"
    7 -> "Hold the yellow button to hurry in front of them"
    8 -> "Ring him, but keep out of his breath"
    9 -> "Bumpers throw you back"
    17 -> "He stops to get his breath back. That's your chance"
    18 -> "Moving floors carry you along"
    26 -> "Ring him while he's small"
    27 -> "Don't touch the red bars"
    35 -> "Ring her when her arms are in"
    36 -> "Red lamps mean a train is coming"
    44 -> "Ring him when his wagons roll away"
    45 -> "In a power cut, watch for their eyes"
    53 -> "Only the one with glowing eyes is real"
    else -> ""
}

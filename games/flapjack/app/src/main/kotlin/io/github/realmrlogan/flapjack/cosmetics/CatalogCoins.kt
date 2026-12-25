package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.CoinShape
import io.github.realmrlogan.flapjack.Slot

internal val COINS = listOf(
    c("coin_gold", Slot.COIN, "Gold", 0, 0xFFFFD166, 0xFFF4B740),
    c("coin_silver", Slot.COIN, "Silver", 25, 0xFFDDE3EA, 0xFFA9B4C2),
    c("coin_cookie", Slot.COIN, "Cookie", 40, 0xFFE8B47A, 0xFFB9783F, 0xFF4A2A17, coinShape = CoinShape.COOKIE),
    c("coin_heart", Slot.COIN, "Heart", 60, 0xFFFF7AA8, 0xFFD13C70, coinShape = CoinShape.HEART),
    c("coin_paw", Slot.COIN, "Paw", 80, 0xFFFFC58A, 0xFFD98545, 0xFF6B3E26, coinShape = CoinShape.PAW),
    c("coin_ruby", Slot.COIN, "Ruby", 105, 0xFFF0566A, 0xFFB8293B),
    c("coin_star", Slot.COIN, "Star", 130, 0xFFFFE14D, 0xFFF0A92A, coinShape = CoinShape.STAR),
    c("coin_button", Slot.COIN, "Button", 160, 0xFF6EC6FF, 0xFF2F86C9, 0xFF1B3B66, coinShape = CoinShape.BUTTON),
    c("coin_emerald", Slot.COIN, "Emerald", 190, 0xFF4ADE8A, 0xFF23A05A),
    c("coin_moon", Slot.COIN, "Moon", 220, 0xFFFFF1B8, 0xFFE8B84A, coinShape = CoinShape.MOON),
    c("coin_clover", Slot.COIN, "Clover", 255, 0xFF5FD068, 0xFF2B8F45, coinShape = CoinShape.CLOVER),
    c("coin_donut", Slot.COIN, "Donut", 290, 0xFFFF8FC7, 0xFFD99A5B, 0xFFFFFFFF, coinShape = CoinShape.DONUT),
    c("coin_flower", Slot.COIN, "Flower", 330, 0xFFFFB8DE, 0xFFE0559B, 0xFFFFD166, coinShape = CoinShape.FLOWER),
    c("coin_candy", Slot.COIN, "Candy", 370, 0xFFFF6B8B, 0xFFC93A62, 0xFFFFFFFF, coinShape = CoinShape.CANDY),
    c("coin_honey", Slot.COIN, "Honey", 415, 0xFFFFC233, 0xFFD98E04, coinShape = CoinShape.HEXAGON),
    c("coin_gift", Slot.COIN, "Gift", 460, 0xFF9D8CFF, 0xFF5B47D6, 0xFFFFD166, coinShape = CoinShape.GIFT),
    c("coin_planet", Slot.COIN, "Planet", 510, 0xFFB08CFF, 0xFFFFD166, 0xFF8A63E0, coinShape = CoinShape.PLANET),
    c("coin_gem", Slot.COIN, "Gem", 570, 0xFF5AD8FF, 0xFF2A8FD6, coinShape = CoinShape.GEM),
    c("coin_sun", Slot.COIN, "Sunshine", 640, 0xFFFFD84D, 0xFFFF8A3D, coinShape = CoinShape.SUN),
    c("coin_rainbow", Slot.COIN, "Rainbow", 750, 0xFFFFFFFF, 0xFFFFFFFF, coinShape = CoinShape.RAINBOW),
)

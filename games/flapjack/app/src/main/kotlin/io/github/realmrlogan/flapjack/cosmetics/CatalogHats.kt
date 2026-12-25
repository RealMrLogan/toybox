package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.Hat
import io.github.realmrlogan.flapjack.Slot

internal val HATS = listOf(
    c("hat_none", Slot.HAT, "No hat", 0, 0, 0),
    c("hat_bow", Slot.HAT, "Bow", 25, 0xFFFF6FB5, 0xFFFFD166, hat = Hat.BOW),
    c("hat_party", Slot.HAT, "Party", 40, 0xFFFF8A5B, 0xFFFFD166, hat = Hat.PARTY),
    c("hat_cap", Slot.HAT, "Cap", 60, 0xFF4FA3F7, 0xFF2E6FBF, hat = Hat.CAP),
    c("hat_halo", Slot.HAT, "Halo", 80, 0xFFFFE066, 0x66FFF3B0, 0xFFFFFFFF, hat = Hat.HALO),
    c("hat_beanie", Slot.HAT, "Beanie", 105, 0xFF2FBF9F, 0xFFFFF3D6, 0xFFFFFFFF, hat = Hat.BEANIE),
    c("hat_cat", Slot.HAT, "Cat ears", 130, 0xFFB48CFF, 0xFFFFA8D2, hat = Hat.CAT_EARS),
    c("hat_daisies", Slot.HAT, "Daisies", 160, 0xFF5CC45C, 0xFFFFFFFF, 0xFFFFC233, hat = Hat.DAISIES),
    c("hat_crown", Slot.HAT, "Crown", 190, 0xFFFFD166, 0xFFF0566A, hat = Hat.CROWN),
    c("hat_boppers", Slot.HAT, "Boppers", 220, 0xFF8EE04A, 0xFFFF6FB5, 0xFFFFFFFF, hat = Hat.BOPPERS),
    c("hat_bunny", Slot.HAT, "Bunny ears", 255, 0xFFF2EEFF, 0xFFFF9EC7, hat = Hat.BUNNY_EARS),
    c("hat_santa", Slot.HAT, "Santa", 290, 0xFFE8384F, 0xFFFFFFFF, hat = Hat.SANTA),
    c("hat_top", Slot.HAT, "Top hat", 330, 0xFF4F4680, 0xFFFF8A5B, hat = Hat.TOP),
    c("hat_chef", Slot.HAT, "Chef", 370, 0xFFFFFFFF, 0xFFF0566A, hat = Hat.CHEF),
    c("hat_pirate", Slot.HAT, "Pirate", 415, 0xFF453C6B, 0xFFFFD166, 0xFFFFFFFF, hat = Hat.PIRATE),
    c("hat_cowboy", Slot.HAT, "Cowboy", 460, 0xFFC27C3E, 0xFFFFD166, hat = Hat.COWBOY),
    c("hat_unicorn", Slot.HAT, "Unicorn", 510, 0xFFFFE08A, 0xFFFF8FC7, 0xFF8FD3FF, hat = Hat.UNICORN),
    c("hat_viking", Slot.HAT, "Viking", 570, 0xFFB4BED2, 0xFFE0A030, 0xFFF6E7C1, hat = Hat.VIKING),
    c("hat_wizard", Slot.HAT, "Wizard", 640, 0xFF8A6CFF, 0xFFFFB02E, hat = Hat.WIZARD),
    c("hat_cake", Slot.HAT, "Birthday cake", 750, 0xFFC98652, 0xFF6EC6FF, 0xFFFFA8D2, hat = Hat.CAKE),
)

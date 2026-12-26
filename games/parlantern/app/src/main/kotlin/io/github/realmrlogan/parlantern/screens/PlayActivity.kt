package io.github.realmrlogan.parlantern.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.Configuration
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.realmrlogan.gamekit.BackListener
import io.github.realmrlogan.gamekit.Music
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.exitToToybox
import io.github.realmrlogan.gamekit.goFullscreen
import io.github.realmrlogan.gamekit.showIf
import io.github.realmrlogan.parlantern.ButtonStyle
import io.github.realmrlogan.parlantern.CoinDrawable
import io.github.realmrlogan.parlantern.Fonts
import io.github.realmrlogan.parlantern.Icon
import io.github.realmrlogan.parlantern.Palette
import io.github.realmrlogan.parlantern.StarsDrawable
import io.github.realmrlogan.parlantern.TicketDrawable
import io.github.realmrlogan.parlantern.look
import io.github.realmrlogan.parlantern.play.Book
import io.github.realmrlogan.parlantern.play.Extra
import io.github.realmrlogan.parlantern.play.Lang
import io.github.realmrlogan.parlantern.play.Menu
import io.github.realmrlogan.parlantern.play.Night
import io.github.realmrlogan.parlantern.play.PER_TOWN
import io.github.realmrlogan.parlantern.play.Player
import io.github.realmrlogan.parlantern.play.Progress
import io.github.realmrlogan.parlantern.play.Shelf
import io.github.realmrlogan.parlantern.play.Shop
import io.github.realmrlogan.parlantern.play.Stock
import io.github.realmrlogan.parlantern.play.Tool
import io.github.realmrlogan.parlantern.play.Town
import io.github.realmrlogan.parlantern.play.Visit
import io.github.realmrlogan.parlantern.scene.Art
import io.github.realmrlogan.parlantern.scene.Folk
import io.github.realmrlogan.parlantern.scene.file
import io.github.realmrlogan.parlantern.ticketButton
import java.util.Locale
import kotlin.random.Random

/** The whole game on one screen: the stall, with the first screen or another card over it. */
class PlayActivity : Activity() {
    /** What is over the stall. */
    private enum class Card { TITLE, LANGUAGES, PLAYERS, TOWNS, NIGHT, STALL, WORDS, FRIENDS, PAUSE, END }

    /** Both languages of a player, read once. */
    private class Texts(val learns: Lang, val base: Lang, val book: Book, val help: Book, val clips: Clips)

    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val voice = Voice()
    private val music by lazy { Music(this, loudness = 0.26f) } // low, for the voices
    private lateinit var view: StallView
    private lateinit var root: FrameLayout
    private lateinit var stock: Stock
    private lateinit var art: Art
    private val menuText by lazy { read("menus") }
    private lateinit var menu: Menu

    /** Null during a night. */
    private var card: Card? = Card.TITLE
    private var shown: View? = null
    private lateinit var pause: Button
    private val me get() = progress.player
    private var texts: Texts? = null
    /** Waits for the books. */
    private var waiting: ((Texts) -> Unit)? = null
    /** The night on the card, or null for the Long Night. */
    private var night: Night? = null
    private var ended: Ended? = null
    private var paid = 0
    private val slipped = LinkedHashSet<String>()

    /** What the card after a night says. */
    private class Ended(val shift: Shift, val byEar: Boolean, val title: String, val lines: List<String>, val words: List<String>, var seen: Boolean = false)

    private val roomy get() = resources.configuration.smallestScreenWidthDp >= 600 // a tablet
    private val buttonDp get() = if (roomy) 64 else 50
    private val sp get() = if (roomy) 24f else 17f

    private fun read(name: String) = assets.open("words/$name.txt").bufferedReader().use { it.readText() }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fonts.load(assets)
        window.decorView; window.setBackgroundDrawable(null) // the game paints every pixel itself, so Android needn't fill the window first
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        stock = Stock(read("goods")); art = Art(assets, stock); sounds = Sounds(assets)
        if (!me.begun) Lang.entries.firstOrNull { it.code == Locale.getDefault().language }.let { l -> first = l ?: Lang.EN }
        view = StallView(this, art, voice, sounds, onOver = ::onOver, onServed = ::onServed)
        root = FrameLayout(this)
        setContentView(root)
        root.setOnApplyWindowInsetsListener { _, insets ->
            val hole = insets.displayCutout
            view.clearOfCamera((hole?.safeInsetLeft ?: 0).toFloat(), (hole?.safeInsetRight ?: 0).toFloat()); placeButtons(); shown?.let(::clearOfCamera)
            insets
        }
        speakAs(); layOut(); home()
    }
    /** What a new player speaks, going by the tablet. */
    private var first = Lang.EN

    /** The menus in the player's language, and their books on the way. */
    private fun speakAs() {
        menu = Menu(menuText, if (me.begun) me.base else first); showSound()
        if (me.begun) fetch()
    }

    private fun fetch() {
        val l = me.learns; val b = me.base; if (texts?.learns == l && texts?.base == b) return
        val old = texts; texts = null
        art.behind({ Texts(l, b, old?.takeIf { it.learns == l }?.book ?: Book(read(l.code)), old?.takeIf { it.base == b }?.help ?: Book(read(b.code)), Clips(assets, l)) }) { t ->
            if (t.learns == me.learns && t.base == me.base && !isDestroyed) { texts = t; voice.clips = t.clips; waiting?.let { w -> waiting = null; w(t) } }
        }
    }
    /** Goes on once the books are there, which is at once except just after the start. */
    private fun withTexts(then: (Texts) -> Unit) { val t = texts; if (t != null) then(t) else { waiting = then; fetch() } }

    /** Builds what's over the stall for the screen as it is now. */
    private fun layOut() {
        root.removeAllViews(); root.addView(view)
        pause = button("", ButtonStyle.SECONDARY, Icon.PAUSE, says = menu["pause"]) { hold() }
        root.addView(pause); placeButtons(); shown = null
    }

    private fun placeButtons() {
        val h = resources.displayMetrics.heightPixels; val b = maxOf(h * 0.085f, dp(48).toFloat()).toInt() + dp(4)
        pause.layoutParams = FrameLayout.LayoutParams(b, b, Gravity.TOP or Gravity.END).apply { setMargins(0, (h * 0.012f).toInt(), maxOf(view.safeRight.toInt(), (resources.displayMetrics.widthPixels * 0.015f).toInt()), 0) }
    }
    private fun clearOfCamera(v: View) { val s = view.safeRight.toInt(); v.setPadding(s, 0, s, 0) }

    override fun onConfigurationChanged(c: Configuration) { super.onConfigurationChanged(c); layOut(); show(card) }

    // ---- Cards, made when they're shown

    private fun show(what: Card?) {
        card = what
        shown?.let(root::removeView)
        shown = when (what) {
            Card.TITLE -> title(); Card.LANGUAGES -> languages(); Card.PLAYERS -> players(); Card.TOWNS -> towns(); Card.NIGHT -> eve(texts!!); Card.STALL -> stall(); Card.WORDS -> words(texts!!)
            Card.FRIENDS -> friends(); Card.PAUSE -> paused(); Card.END -> end(); null -> null
        }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); clearOfCamera(it) }
        pause.showIf(what == null); pause.contentDescription = menu["pause"]
        backListener.listen(what != Card.TITLE)
        if (what == null || what == Card.TITLE || what == Card.PAUSE || what == Card.END) view.wake() else view.sleep() // the others cover it
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        ticketButton(this, label, style, icon, says, size) { sounds.play(Sound.TAP); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun <T : View> T.tap(sound: Sound? = Sound.TAP, then: () -> Unit): T { isSoundEffectsEnabled = false; setOnClickListener { sound?.let(sounds::play); then() }; return this }

    private fun title(): View {
        val c = resources.configuration; val h = c.screenHeightDp; val w = c.screenWidthDp; val n = me.furthest
        val play = button(menu["play"], ButtonStyle.PRIMARY, Icon.PLAY, size = if (roomy) 44f else 30f) { play() }
        play.setPadding(dp(if (roomy) 40 else 26), 0, dp(if (roomy) 50 else 34), dp(4)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 46 else 32)
        val doors = listOf(Triple("towns", Icon.TOWNS, Card.TOWNS), Triple("stall", Icon.STALL, Card.STALL), Triple("words", Icon.WORDS, Card.WORDS), Triple("friends", Icon.HEART, Card.FRIENDS))
        return FrameLayout(this).apply {
            val side = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; clipChildren = false
                addView(ImageView(context).apply { setImageBitmap(art.picture("logo")); adjustViewBounds = true; contentDescription = "Parlantern" }, LinearLayout.LayoutParams(dp(minOf((w * 0.62f).toInt(), (h * 0.32f / 0.225f).toInt())), WRAP_CONTENT))
                addView(play, LinearLayout.LayoutParams(WRAP_CONTENT, dp(if (roomy) 100 else 66)).apply { topMargin = dp(h / 40) })
                if (me.begun) addView(label("${me.learns.own} · ${menu["town.${n.town.file}"]} · ${menu.of("night", n.number)}", sp * 0.9f).apply { setTextColor(Palette.WHITE); setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), 0xFF101630.toInt()) })
            }
            addView(side, FrameLayout.LayoutParams(dp((w * 0.64f).toInt()), WRAP_CONTENT, Gravity.TOP or Gravity.END).apply { topMargin = dp((h * 0.19f).toInt()); marginEnd = dp(w / 60) })
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER; clipChildren = false
                for ((k, i, to) in doors) addView(button(menu[k], ButtonStyle.SECONDARY, i, size = sp * 0.92f) { if (!me.begun) show(Card.LANGUAGES) else if (to == Card.WORDS) withTexts { show(to) } else show(to) }.apply { setPadding(dp(if (roomy) 24 else 11), 0, dp(if (roomy) 26 else 13), dp(4)) }, LinearLayout.LayoutParams(WRAP_CONTENT, dp(if (roomy) 84 else 56)).apply { setMargins(dp(if (roomy) 9 else 5), 0, dp(if (roomy) 9 else 5), 0) })
            }, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM).apply { setMargins(dp(w / 60), 0, dp(w / 60), dp((h * 0.28f - if (roomy) 84 else 56).toInt() / 2)) })
            addView(button(menu["exit"], ButtonStyle.SECONDARY, Icon.EXIT, says = menu["exit_long"]) { exitToToybox() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(12), dp(8), 0, 0) })
            sound = button("", ButtonStyle.SECONDARY, Icon.SOUND) { progress.sound = !progress.sound; showSound() }; tune = button("", ButtonStyle.SECONDARY, Icon.MUSIC) { progress.music = !progress.music; showSound() }
            addView(LinearLayout(context).apply {
                addView(button(if (me.begun) me.learns.own else menu["languages"], ButtonStyle.SECONDARY, Icon.TALK, says = menu["languages"]) { show(Card.LANGUAGES) }, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { marginEnd = dp(8) })
                addView(button("${progress.who + 1}", ButtonStyle.SECONDARY, Icon.WHO, says = menu.of("player", progress.who + 1)) { show(Card.PLAYERS) }, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { marginEnd = dp(8) })
                addView(tune, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)).apply { marginEnd = dp(8) }); addView(sound, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)))
            }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.END).apply { setMargins(0, dp(8), dp(12), 0) })
            showSound()
        }
    }
    private var sound: Button? = null; private var tune: Button? = null

    private fun showSound() {
        sounds.muted = !progress.sound; voice.muted = !progress.sound; music.muted = !progress.music
        sound?.look(ButtonStyle.SECONDARY, if (progress.sound) Icon.SOUND else Icon.SILENT); sound?.contentDescription = menu["sound"]
        tune?.look(if (progress.music) ButtonStyle.SECONDARY else ButtonStyle.LOCKED, Icon.MUSIC); tune?.contentDescription = menu["music"]
    }

    /** A full screen of its own, with a way back, something at the other end of the top, and perhaps buttons below. */
    private fun page(heading: String, end: View?, body: View, foot: View? = null, back: () -> Unit = ::home): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setBackgroundColor(Palette.SHEET); isClickable = true // nothing behind it can be touched
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(8), dp(12), dp(6))
            addView(button("", ButtonStyle.SECONDARY, Icon.BACK, says = menu["back"], onClick = back), LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)))
            addView(label(heading, sp * 1.25f).apply { gravity = Gravity.START; maxLines = 1 }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(16) })
            if (end != null) addView(end, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)))
        })
        addView(ScrollView(context).apply { isVerticalScrollBarEnabled = false; clipToPadding = false; isFillViewport = true; setPadding(dp(12), 0, dp(12), dp(12)); addView(body) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        if (foot != null) addView(foot)
    }

    /** Rows of things that all have one size and fill the width. */
    private fun rows(things: List<View>, across: Int, tall: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        for (line in things.chunked(across)) addView(LinearLayout(context).apply {
            for (t in line) addView(t, LinearLayout.LayoutParams(0, dp(tall), 1f).apply { setMargins(dp(5), dp(5), dp(5), dp(5)) })
            repeat(across - line.size) { addView(View(context), LinearLayout.LayoutParams(0, 1, 1f).apply { setMargins(dp(5), 0, dp(5), 0) }) }
        })
    }
    private fun column(vararg parts: View) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; for (p in parts) addView(p) }
    private fun heading(s: String) = label(s, sp).apply { gravity = Gravity.START; setPadding(dp(8), dp(12), 0, dp(2)) }

    private fun tally(text: String, icon: Drawable, says: String) = label(text, sp).apply {
        setCompoundDrawablesRelativeWithIntrinsicBounds(icon, null, null, null); compoundDrawablePadding = dp(6); contentDescription = says; setPadding(dp(6), 0, dp(10), 0); gravity = Gravity.CENTER_VERTICAL
    }
    private fun starTally() = tally("${me.starsHere}/${3 * Night.ALL.size}", StarsDrawable(dp(if (roomy) 32 else 24), 0).apply { of = 1; n = 1 }, menu.of("stars", me.starsHere))
    private fun purse() = tally("${me.coins}", CoinDrawable(dp(if (roomy) 32 else 24)), menu.of("earned", me.coins))

    // ---- Who, and which languages

    private fun players(): View = page(menu["who"], null, rows(progress.players.map { p ->
        PlayerCard(this, menu.of("player", p.id + 1), if (p.begun) p.learns.own else menu["new_player"], if (p.begun) p.starsHere else 0, p.id == progress.who, AVATARS[p.id], art).tap { progress.who = p.id; speakAs(); layOut(); if (p.begun) home() else show(Card.LANGUAGES) }
    }, 4, if (roomy) 420 else 230))

    private var base = Lang.EN; private var learns = Lang.ES; private var choosing = false

    /** A new player comes here before anything else. */
    private fun languages(): View {
        if (!choosing) { choosing = true; base = if (me.begun) me.base else first; learns = if (me.begun) me.learns else if (first == Lang.EN) Lang.ES else Lang.EN }
        val m = Menu(menuText, base); val tall = if (roomy) 92 else 54
        fun pick(now: Lang, set: (Lang) -> Unit) = rows(Lang.entries.map { l -> button(l.own, if (l == now) ButtonStyle.CHOSEN else ButtonStyle.SECONDARY, if (l == now) Icon.OK else null, size = sp * 1.05f) { set(l); show(Card.LANGUAGES) }.apply { setPadding(dp(8), 0, dp(8), dp(4)); isSelected = l == now } }, 5, tall)
        val body = column(heading(m["i_speak"]), pick(base) { l -> if (l == learns) learns = base; base = l }, heading(m["i_learn"]), pick(learns) { l -> if (l == base) base = learns; learns = l })
        val go = button(m["ready"], ButtonStyle.PRIMARY, Icon.OK, size = sp * 1.2f) { choosing = false; val fresh = !me.begun; me.base = base; me.learns = learns; speakAs(); layOut(); if (fresh) play() else home() }
        return page(m["languages"], null, body, buttons(go)) { choosing = false; home() }
    }

    // ---- Towns and nights

    private fun towns(): View {
        val next = me.furthest; val longOpen = me.doneNights >= PER_TOWN; val tall = if (roomy) 78 else 56
        val cards = Town.entries.map { t ->
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.BOTTOM; setPadding(dp(8), dp(8), dp(8), dp(8)); background = PosterBack(resources.displayMetrics.density, art.picture("town/${t.file}-small"))
                addView(label(menu["town.${t.file}"], sp * 0.9f).apply { background = TicketDrawable(Palette.of(t), dp(3).toFloat()); setTextColor(Palette.WHITE); setPadding(dp(12), dp(4), dp(12), dp(8)) }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)); addView(View(context), LinearLayout.LayoutParams(0, 0, 1f))
                addView(rows(Night.ALL.filter { it.town == t }.map { n -> NightCard(context, n.number, me.stars(n.index), me.ear(n.index) > 0, me.open(n.index), n === next && me.stars(n.index) == 0, "${menu["town.${t.file}"]}, ${menu.of("night", n.number)}, " + if (me.open(n.index)) menu.of("stars", me.stars(n.index)) else menu["locked"]).apply { if (me.open(n.index)) tap { look(n) } } }, 4, tall))
            }
        }
        val long = button(if (!longOpen) menu["long_locked"] else menu["long"] + if (me.longest > 0) " · ${me.longest}" else "", ButtonStyle.PRIMARY, says = menu["long"], size = sp * 0.9f) { look(null) }
        long.isEnabled = longOpen; long.look(if (longOpen) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (longOpen) Icon.ENDLESS else Icon.LOCK)
        val body = rows(cards, 2, if (roomy) 290 else 190)
        return page(menu["towns"], LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(starTally()); addView(long, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp))) }, body).also { v ->
            v.post { val row = body.getChildAt(next.town.ordinal / 2); (body.parent as ScrollView).scrollTo(0, row.top) }
        }
    }

    private fun play() { if (!me.begun) show(Card.LANGUAGES) else look(me.furthest) }
    /** The evening before a night, or before the Long Night. */
    private fun look(n: Night?) { night = n; withTexts { view.rest((n ?: me.furthest).town, wears()); show(Card.NIGHT) } }

    private fun wordCard(t: Texts, word: String, memory: io.github.realmrlogan.parlantern.play.Memory?) = WordCard(this, word, t.book.word(word), t.help.word(word), art, memory?.strength(word)).tap(null) { pronounce(t, word) }
    private fun pronounce(t: Texts, word: String) { val whole = t.book.text(Book.row(word)); voice.say(if (voice.can(whole)) whole else Book.bare(whole)) }

    private fun eve(t: Texts): View {
        val n = night; val done = n != null && me.stars(n.index) > 0
        val open = button(menu["open"], ButtonStyle.PRIMARY, Icon.PLAY, size = sp * 1.15f) { start(t, false) }
        val ear = button(menu["by_ear"], ButtonStyle.SECONDARY, Icon.EAR) { start(t, true) }
        val body = when {
            n == null -> middle(menu["long_text"], if (me.longest > 0) menu.of("best", me.longest) else null)
            n.teaches.isEmpty() -> middle(menu["feast"], null)
            else -> { val c = if (n.teaches.size > 4 || n.teaches.size == 3) 3 else 2; column(label(menu["tap_words"], sp * 0.85f).apply { gravity = Gravity.START; setTextColor(Palette.SOFT); setPadding(dp(8), 0, 0, dp(4)) }, rows(n.teaches.map { wordCard(t, it, null) }, c, if (roomy) (if (n.teaches.size <= 4) 210 else 160) else if (n.teaches.size <= 3) 120 else 86)) }
        }
        val title = if (n == null) menu["long"] else "${menu["town.${n.town.file}"]} · ${menu.of("night", n.number)}" + if (n.teaches.isNotEmpty()) " · ${menu["new_words"]}" else ""
        return page(title, if (n != null) ImageView(this).apply { setImageDrawable(StarsDrawable(dp(if (roomy) 34 else 24), dp(3)).also { it.n = me.stars(n.index) }) } else null, body, if (done) buttons(open, ear) else buttons(open), ::back)
    }
    private fun middle(s: String, more: String?) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; addView(ImageView(context).apply { setImageBitmap(art.picture("folk/lumi-glad")) }, LinearLayout.LayoutParams(WRAP_CONTENT, dp(if (roomy) 300 else 120))); addView(label(s, sp * 1.1f)); if (more != null) addView(label(more, sp)) }

    // ---- The stall, the words and the regulars

    private fun wears() = Look(me.wears(Shelf.AWNING), me.wears(Shelf.LANTERN), me.wears(Shelf.PET))

    private fun stall(): View {
        val at = ((shown as? ViewGroup)?.getChildAt(1) as? ScrollView)?.takeIf { it.tag == "stall" }?.scrollY ?: 0; val across = if (roomy) 5 else 5
        val tools = rows(Tool.entries.map { t -> val l = me.level(t); val cost = t.prices.getOrNull(l); ToolCard(this, t, l, cost != null && me.coins >= cost, menu["tool.${t.file}"], menu["tool.${t.file}_text"]).tap(null) { if (me.improve(t)) { sounds.play(Sound.BUY); show(Card.STALL) } else sounds.play(Sound.BACK) } }, 3, if (roomy) 150 else 88)
        val body = column(heading(menu["tools"]), tools)
        for (s in Shelf.entries) {
            body.addView(heading(menu[when (s) { Shelf.AWNING -> "awnings"; Shelf.LANTERN -> "lanterns"; Shelf.PET -> "pets" }]))
            body.addView(rows(Extra.entries.filter { it.shelf == s }.map { e ->
                val owned = me.has(e); val worn = me.wears(s) == e; val name = if (e == Extra.NOBODY) menu["nobody"] else "${s.file} ${e.file}"
                ExtraCard(this, e, owned, worn, me.coins >= e.price && e.stars == 0, name + if (worn) ", ${menu["in_use"]}" else if (!owned) ", " + (if (e.stars > 0) menu.of("stars", e.stars) else "${e.price}") else "", art).tap(null) {
                    if (me.has(e)) { sounds.play(Sound.TAP); me.wear(e); show(Card.STALL) } else if (me.buy(e)) { sounds.play(Sound.BUY); me.wear(e); show(Card.STALL) } else sounds.play(Sound.BACK)
                }
            }, across, if (roomy) 170 else 104))
        }
        return page(menu["stall"], LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(tally("${me.allStars}", StarsDrawable(dp(if (roomy) 32 else 24), 0).apply { of = 1; n = 1 }, menu.of("stars", me.allStars))); addView(purse()) }, body).also { v ->
            val scroll = (v as ViewGroup).getChildAt(1) as ScrollView; scroll.tag = "stall"; if (at > 0) scroll.post { scroll.scrollTo(0, at) }
        }
    }

    private fun words(t: Texts): View {
        val memory = me.memory(); val met = Night.ALL.flatMap { it.teaches }.filter { memory.seen(it) > 0 }
        val body = if (met.isEmpty()) middle(menu["none_yet"], null) else rows(met.sortedBy { memory.strength(it) }.map { wordCard(t, it, memory) }, 3, if (roomy) 130 else 84)
        return page("${menu["words"]} · ${t.learns.own}", label(menu.of("known", memory.size), sp * 0.9f).apply { gravity = Gravity.CENTER_VERTICAL }, body)
    }

    private fun friends(): View = page(menu["friends"], null, rows(Folk.entries.map { f -> val n = me.friend(f.ordinal); FolkCard(this, f, Player.hearts(n), n > 0, art) }, if (roomy) 6 else 6, if (roomy) 320 else 134))

    // ---- During and after a night

    private fun paused() = over(label(menu["paused"], sp * 1.6f), buttons(button(menu["carry_on"], ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() }), buttons(
        button(menu["again"], ButtonStyle.SECONDARY, Icon.AGAIN) { again() }, button(menu["home"], ButtonStyle.SECONDARY, Icon.HOME) { home() },
    ))

    private fun end(): View {
        val e = ended!!; val s = e.shift.shop; val n = s.night; val parts = ArrayList<View>(); parts += label(e.title, sp * 1.45f)
        if (n != null) {
            val stars = StarsDrawable(dp(if (roomy) 72 else 40), dp(10)); val row = ImageView(this).apply { setImageDrawable(stars); contentDescription = menu.of("stars", s.stars) }
            if (e.seen) stars.n = s.stars else { for (i in 1..s.stars) row.postDelayed({ if (stars.n < i) { stars.n = i; sounds.play(Sound.STAR, up = i) } }, 300L + i * 330); e.seen = true }
            parts += row
        }
        parts += label(e.lines.joinToString("\n"), sp * 0.85f).apply { setLineSpacing(dp(3).toFloat(), 1f) }
        val t = texts
        if (e.words.isNotEmpty() && t != null) { parts += label(menu["practise"], sp * 0.85f).apply { setTextColor(Palette.TEAL) }; parts += rows(e.words.take(3).map { wordCard(t, it, null) }, minOf(3, e.words.size), if (roomy) 110 else 66).apply { minimumWidth = dp(if (roomy) 760 else 470) } }
        val next = if (n == null) null else Night.ALL.getOrNull(n.index + 1)
        val then = ArrayList<View>()
        if (next != null) then += button(menu["next"], ButtonStyle.PRIMARY, Icon.NEXT) { look(next) }
        then += button(menu["again"], if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { again() }; then += button(menu["home"], ButtonStyle.SECONDARY, Icon.HOME) { home() }
        parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A big card in the middle, over the dimmed stall. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x8C101630.toInt()); isClickable = true
        addView(ScrollView(context).apply {
            background = TicketDrawable(Palette.PAPER, dp(6).toFloat(), 0x401D2440, round = 2.6f); isVerticalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(28), dp(if (roomy) 24 else 10), dp(28), dp(if (roomy) 24 else 12))
                for (p in parts) addView(p, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(10), dp(6), dp(10), dp(6)) })
    }

    private fun buttons(vararg b: View) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (x in b) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp + 4)).apply { setMargins(dp(5), dp(7), dp(5), dp(7)) })
    }

    private fun label(s: String, size: Float) = TextView(this).apply { text = s.replace('\u202f', '\u00a0'); textSize = size; typeface = Fonts.bold; setTextColor(Palette.INK); gravity = Gravity.CENTER; includeFontPadding = false; setPadding(0, dp(4), 0, dp(4)) }

    // ---- What the buttons do

    /** What the night has earned so far is the player's, however it ends. */
    private fun keep(over: Boolean = false) { val s = view.shift?.shop ?: return; me.coins += s.coins - paid; paid = s.coins; me.remember(s.memory, over) }

    private fun home() { if (ended == null) keep(); ended = null; voice.hush(); quiet(false); view.rest(me.furthest.town, wears()); music.play("title"); show(Card.TITLE) }

    private var byEar = false
    private fun start(t: Texts, ear: Boolean) {
        if (ended == null) keep(); ended = null; paid = 0; byEar = ear; slipped.clear(); val n = night; val reach = (me.doneNights - 1).coerceIn(0, Night.ALL.lastIndex); val town = n?.town ?: Town.entries[Random.nextInt(reach / PER_TOWN + 1)]
        val shop = Shop(stock, t.book, me.memory(), n, Random(System.nanoTime()), me.help, ear, t.clips.known, reach)
        quiet(true); sounds.play(Sound.OPEN); view.start(Shift(shop, stock, t.book, t.help, menu, town), wears()); music.play(town.file); show(null)
    }
    private fun again() { withTexts { start(it, byEar) } }
    private fun quiet(on: Boolean) { if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }

    /** Stops a night and shows how to carry on. Does nothing on the other screens. */
    private fun hold() { if (card != null || view.phase == StallView.Phase.OVER) return; keep(); view.held = true; voice.hush(); quiet(false); show(Card.PAUSE) }
    private fun carryOn() { quiet(true); show(null); view.carryOn() }

    private fun onServed(v: Visit) { me.served(v.who); if (view.shift!!.shop.slips > 0) slipped += v.words.filter { !it.startsWith("t.") } }

    private fun onOver(shift: Shift) {
        val s = shift.shop; val n = s.night; val hadLong = me.doneNights >= PER_TOWN; val best = me.longest; keep(true); quiet(false); sounds.play(Sound.CLOSE)
        val lines = ArrayList<String>(); val title: String
        if (n == null) { title = if (s.served > best) { me.longest = s.served; menu["new_best"] } else menu["long"]; lines += menu.of("end.long", s.served); lines += menu.of("best", me.longest) }
        else {
            val was = me.stars(n.index); if (byEar) me.heard(n.index, s.stars); me.earned(n.index, s.stars)
            title = menu[if (was == 0 && n.index == Night.ALL.lastIndex) "end.all" else if (was == 0 && n.feast) "end.town" else "end.${s.stars}"]; lines += menu.of("first", "${s.first}/${s.customers}")
        }
        lines += menu.of("earned", s.coins); lines += menu.of("known", s.memory.size); if (!hadLong && me.doneNights >= PER_TOWN) lines += menu["long_open"]
        ended = Ended(shift, byEar, title, lines, slipped.toList()); show(Card.END)
    }

    // ---- Android

    override fun onResume() { super.onResume(); if (card == null || card == Card.TITLE || card == Card.PAUSE || card == Card.END) view.wake(); sounds.resume(); music.resume() }
    override fun onPause() { hold(); view.sleep(); voice.hush(); sounds.pause(); music.pause(); super.onPause() }
    override fun onDestroy() { view.sleep(); voice.release(); art.release(); sounds.release(); music.release(); super.onDestroy() }
    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) goFullscreen() else hold() } // notification shade, a call, recents

    /** Back pauses a night, then leaves it. On the first screen it's Android's own Back, which leaves the app. */
    private fun back() { when (card) { null -> hold(); Card.NIGHT -> if (me.doneNights > 0) show(Card.TOWNS) else home(); else -> { choosing = false; home() } } }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (card == Card.TITLE) super.onBackPressed() else back()
    }

    private companion object { val AVATARS = listOf(Folk.FOX, Folk.OTTER, Folk.OWL, Folk.CAT) }
}

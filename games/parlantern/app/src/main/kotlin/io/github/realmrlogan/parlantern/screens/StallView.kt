package io.github.realmrlogan.parlantern.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.parlantern.Fonts
import io.github.realmrlogan.parlantern.Icon
import io.github.realmrlogan.parlantern.Palette
import io.github.realmrlogan.parlantern.coin
import io.github.realmrlogan.parlantern.fade
import io.github.realmrlogan.parlantern.play.Book
import io.github.realmrlogan.parlantern.play.Extra
import io.github.realmrlogan.parlantern.play.Guide
import io.github.realmrlogan.parlantern.play.Item
import io.github.realmrlogan.parlantern.play.Kind
import io.github.realmrlogan.parlantern.play.Menu
import io.github.realmrlogan.parlantern.play.Put
import io.github.realmrlogan.parlantern.play.Reply
import io.github.realmrlogan.parlantern.play.Say
import io.github.realmrlogan.parlantern.play.Serve
import io.github.realmrlogan.parlantern.play.Shop
import io.github.realmrlogan.parlantern.play.Step
import io.github.realmrlogan.parlantern.play.Stock
import io.github.realmrlogan.parlantern.play.Town
import io.github.realmrlogan.parlantern.play.Visit
import io.github.realmrlogan.parlantern.play.Walker
import io.github.realmrlogan.parlantern.play.Ware
import io.github.realmrlogan.parlantern.scene.Art
import io.github.realmrlogan.parlantern.scene.Face
import io.github.realmrlogan.parlantern.scene.Folk
import io.github.realmrlogan.parlantern.scene.Lamps
import io.github.realmrlogan.parlantern.scene.Lettering
import io.github.realmrlogan.parlantern.scene.Painter
import io.github.realmrlogan.parlantern.scene.Picture
import io.github.realmrlogan.parlantern.scene.Room
import io.github.realmrlogan.parlantern.scene.Setter
import io.github.realmrlogan.parlantern.scene.Stall
import io.github.realmrlogan.parlantern.scene.Thing
import io.github.realmrlogan.parlantern.scene.Tile
import io.github.realmrlogan.parlantern.scene.file
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val MAX_FRAME_S = 1 / 20f

/** What the stall wears. */
class Look(val awning: Extra, val lantern: Extra, val pet: Extra)

/** One night as the view needs it: the rules, and both languages. [base] is what help is given in. */
class Shift(val shop: Shop, val stock: Stock, val book: Book, val base: Book, val menu: Menu, val town: Town)

/** The stall at night: the customer, what they say, and everything the player answers with. */
@SuppressLint("ViewConstructor")
class StallView(context: Context, private val art: Art, private val voice: Voice, private val sounds: Sounds, private val onOver: (Shift) -> Unit, private val onServed: (Visit) -> Unit = {}) : View(context) {
    /** Something that can be touched. */
    enum class Id { BUBBLE, HINT, WARE, TRAY, GIVE, BANK, STRIP, THING, SPOT, PLACE }
    class Hit(val id: Id, val n: Int, val at: RectF)
    enum class Phase { REST, COME, ASK, SPEAK, WALK, GLAD, HUH, GO, OVER }

    var shift: Shift? = null; private set
    var phase = Phase.REST; private set
    var held = false
    private val dp = resources.displayMetrics.density
    private var safeLeft = 0f; var safeRight = 0f; private set
    private var time = 0f; private var t = 0f
    private var ready = false; private var loading = 0
    private var look = Look(Extra.STRIPES, Extra.ROUND, Extra.NOBODY); private var town = Town.ORCHARD

    // ---- The pictures on the screen now
    private var back: Bitmap? = null; private var backOf: Town? = null; private var awning: Bitmap? = null; private var counter: Bitmap? = null; private var dressed: Look? = null
    private var pet: Bitmap? = null; private var lumi: Bitmap? = null
    private class Props(val faces: Array<Bitmap>, val shelf: List<Bitmap>, val picture: Picture?, val room: Room, val map: Painter.MapArt?, val streets: Bitmap?)
    private var props: Props? = null; private var face = Face.CALM
    /** Drawn in the bubble instead of the usual picture, after a wrong answer. */
    private var meantPicture: Picture? = null

    // ---- What the player has put together
    private val visit get() = shift!!.shop.visit
    private val tray = LinkedHashMap<Ware, Int>()
    private val bank = ArrayList<Tile>(); private val line = ArrayList<Tile>()
    private var letters = 20f
    private var picked = -1; private var dragX = 0f; private var dragY = 0f; private var dragged = false; private var putAt: String? = null
    private var revealed = false; private var ghosted = false; private var slow = false; private var named = -1
    /** How each customer went: 0 not here yet, 1 served, 2 served right the first time. */
    private var tally = IntArray(0)
    private var gained = 0; private var bonus = false; private var lastTap = 0f
    private var steps: List<Step?> = emptyList(); private var walk: List<Walker?> = emptyList(); private var leg = -1; private var walkX = 0f; private var walkY = 0f; private var turn = 0f; private val trailed = ArrayList<Walker>()

    private val hits = ArrayList<Hit>()
    val touchable: List<Hit> get() = hits
    private var down: Hit? = null

    private val painter = Painter(); private var lamps: Lamps? = null; private val p = painter.p; private val r = RectF(); private val part = Rect(); private val path = Path()
    private val said = Lettering(Fonts.bold, Palette.INK); private val caption = Lettering(Fonts.text, Palette.TEAL); private val wish = Lettering(Fonts.bold, Palette.INK, centred = true); private val ghost = Lettering(Fonts.text, Palette.INK.fade(120)); private val giveText = Lettering(Fonts.bold, Palette.WHITE, centred = true); private val label = Lettering(Fonts.bold, Palette.INK, centred = true)
    private val setter = Setter(Fonts.bold)
    private val money = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.bold; color = Palette.WHITE }
    private var moneyText = "0"; private var hintText = "0"; private var gainText = ""
    private val iconPen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.8f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val icons = Icon.entries.associateWith { Path().apply(it.shape) }

    // ---- Where things are; all set by [layOut]
    private var top = 0f; private var shelfY = 0f; private var bubble = RectF(); private var pictureBox = RectF(); private var textBox = RectF(); private var strip = RectF(); private var stripInner = RectF(); private var bankBox = RectF(); private var give = RectF(); private var trayBox = RectF(); private var mapBox = RectF(); private var hintAt = RectF()
    private var folkX = 0f; private var folkY = 0f; private var folkH = 0f; private var roomS = 0f; private var roomX = FloatArray(3); private var roomY = 0f
    private val wares = ArrayList<RectF>(); private val guide get() = shift != null && visit is Guide

    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null
    private var awake = false; private var lastNs = 0L

    init { isFocusable = true; contentDescription = "" }

    private val frame = object : Choreographer.FrameCallback {
        override fun doFrame(ns: Long) {
            if (!awake) return
            val dt = if (lastNs == 0L) 0f else (ns - lastNs) / 1e9f
            lastNs = ns; meter?.frame(dt); advance(dt.coerceIn(0f, MAX_FRAME_S)); invalidate()
            if (!held) Choreographer.getInstance().postFrameCallback(this) // nothing moves under the pause card
        }
    }
    fun wake() { if (awake) return; awake = true; lastNs = 0L; Choreographer.getInstance().postFrameCallback(frame) }
    fun sleep() { awake = false; Choreographer.getInstance().removeFrameCallback(frame) }
    fun carryOn() { held = false; if (phase == Phase.ASK) speak(); if (awake) { lastNs = 0L; Choreographer.getInstance().run { removeFrameCallback(frame); postFrameCallback(frame) } } }
    fun clearOfCamera(l: Float, r: Float) { if (l == safeLeft && r == safeRight) return; safeLeft = l; safeRight = r; layOut() }

    // ---- What is on

    /** The first screen: the stall with nobody at it. */
    fun rest(at: Town, wears: Look) { shift = null; phase = Phase.REST; held = false; props = null; hits.clear(); voice.hush(); town = at; look = wears; dress(); wake() }

    fun start(s: Shift, wears: Look) {
        shift = s; town = s.town; look = wears; held = false; phase = Phase.REST; props = null; moneyText = "0"; tally = IntArray(min(s.shop.customers, 24)); dress(); come(); wake()
    }

    /** Fetches the street and paints the stall, if they changed. */
    private fun dress() {
        val w = width; val h = height; if (w == 0) return
        val a = look; val at = town; val turn = ++loading; val oldBack = backOf == at; val oldLook = dressed?.let { it.awning == a.awning && it.lantern == a.lantern } == true && awning?.width == w
        art.behind({
            val awn = if (oldLook) null else Bitmap.createBitmap(w, (h * 0.17f).toInt(), Bitmap.Config.ARGB_8888).also { stall0.awning(Canvas(it), a.awning, 0f, 0f, w.toFloat(), h * 0.155f); it.prepareToDraw() }
            val board = if (counter?.width == w && counter?.height == (h * 0.45f).toInt()) null else Bitmap.createBitmap(w, (h * 0.45f).toInt(), Bitmap.Config.ARGB_8888).also { stall0.counter(Canvas(it), w.toFloat(), h * 0.45f); it.setHasAlpha(false); it.prepareToDraw() }
            val lights = if (oldLook) null else Lamps(stall0, a.lantern, h * 0.101f, h * 0.17f)
            lights to arrayOf(if (oldBack) null else art.poster(at.file), awn, board, if (a.pet == Extra.NOBODY) null else art.picture("folk/pet-${a.pet.file}"), art.folk0("lumi-glad"))
        }, { (lights, g) ->
            if (lights != null) lamps = lights
            if (g[0] != null) { back = g[0]; backOf = at }; if (g[1] != null) { awning = g[1]; dressed = a }; if (g[2] != null) counter = g[2]; if (turn == loading) { pet = g[3]; lumi = g[4]; ready = true }; invalidate()
        })
    }
    private val stall0 = Stall(); private val painter0 = Painter() // for the loading thread
    private fun Art.folk0(name: String) = picture("folk/$name")

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { dressed = null; dress(); layOut() }

    /** The next customer walks up. */
    private fun come() {
        val s = shift!!; val v = visit; phase = Phase.COME; t = 0f; face = Face.CALM; props = null; meantPicture = null
        tray.clear(); bank.clear(); line.clear(); picked = -1; putAt = null; revealed = false; ghosted = false; slow = false; named = -1; leg = -1; trailed.clear(); walk = emptyList()
        when (v) {
            is Say -> { v.given.forEach { line += Tile(it, -1).apply { kept = true } }; v.bank.forEachIndexed { i, x -> bank += Tile(x, i) } }
            is Guide -> { v.bank.forEachIndexed { i, x -> bank += Tile(x, i) }; walkX = v.streets.start.x.toFloat(); walkY = v.streets.start.y.toFloat(); turn = v.streets.start.face.toFloat(); goalAt = v.streets.places.entries.first { it.value == v.streets.goal }.key }
            else -> Unit
        }
        need = when (v) { is Say -> s.book.tiles(v.answers[0]); is Guide -> if (v.whole) v.steps.map { s.book.text(it.file) } else v.steps.flatMap { s.book.tiles(it.file) }; else -> emptyList() }
        layOut()
        val mw = mapBox.width().toInt(); val mh = mapBox.height().toInt(); art.behind({ gather(s, v, mw, mh) }) { if (shift === s && visit === v) { props = it; t = 0f } }
    }

    /** On the loading thread. */
    private fun gather(s: Shift, v: Visit, mapW: Int, mapH: Int): Props {
        val who = Folk.entries[v.who]; fun thing(i: Item) = Thing(art.ware(Ware(i.good, i.paint)), i.count, i.paint?.takeIf { it == "big" || it == "small" })
        val picture = when (v) {
            is Serve -> if (v.shown) Picture(v.wants.map(::thing)) else null
            is Put -> if (v.shown) Picture(listOf(Thing(art.ware(v.thing))), spot = v.spot) else null
            is Guide -> null
            is Say -> when {
                v.spot != null -> Picture(listOf(thing(v.item!!)), spot = v.spot); v.sky != null -> Picture(listOf(Thing(art.ofWord(v.sky)!!))); v.stock != null -> Picture(v.stock.map { Thing(art.ware(it)) })
                v.item != null -> Picture(listOf(thing(if (v.kind == Kind.LIKE) v.item.copy(count = 1) else v.item)), v.coins, hearts = v.kind == Kind.LIKE); else -> null
            }
        }
        val shelf = when (v) { is Serve -> v.shelf.map(art::ware); is Put -> v.things.map(art::ware); else -> emptyList() }
        val map = (v as? Guide)?.let { g -> Painter.MapArt(g.streets.places.values.associateWith { art.picture("place/$it") }, if (g.streets.fountain != null) art.picture("place/fountain") else null, art.badge(art.folk(who, Face.CALM), Palette.PAPER)) }
        return Props(Array(3) { art.folk(who, Face.entries[it]) }, shelf, picture, Room(art), map, if (v is Guide) painter0.map(mapW, mapH, v.streets, map!!) else null)
    }

    // ---- Where everything goes

    private fun layOut() {
        val w = width.toFloat(); val h = height.toFloat(); if (w == 0f) return
        val l = max(safeLeft, w * 0.015f); val e = w - max(safeRight, w * 0.015f); val wide = e - l; val gap = max(5 * dp, h * 0.012f)
        top = h * 0.15f; shelfY = h * 0.55f
        val b = max(h * 0.085f, 48 * dp); hintAt.set(e - b * 2 - gap * 3, h * 0.012f, e - b - gap * 3, h * 0.012f + b)
        folkH = h * 0.4f; folkX = l + wide * 0.17f; folkY = shelfY
        bubble.set(l + wide * 0.325f, h * 0.225f, e, h * 0.52f)
        strip.set(l, h * 0.562f, e, h * 0.71f); bankBox.set(l, h * 0.725f, e, h * 0.985f)
        val s = shift; hits.clear(); wares.clear()
        if (s != null) {
            val v = visit
            when (v) {
                is Serve, is Put -> {
                    val n = if (v is Serve) v.shelf.size else (v as Put).things.size; val right = if (v is Serve) l + wide * 0.69f else l + wide * 0.27f; val y0 = h * 0.585f; val tall = h * 0.985f - y0
                    val rows = if (v is Put || n > 4) 2 else 1; val k = (n + rows - 1) / rows; val cw = (right - l) / k; val ch = tall / rows
                    for (i in 0 until n) { val inRow = if (i / k == rows - 1) n - (rows - 1) * k else k; val x = l + (right - l - inRow * cw) / 2 + (i % k) * cw; val y = y0 + (i / k) * ch; wares += RectF(x + gap / 2, y + gap / 2, x + cw - gap / 2, y + ch - gap / 2) }
                    trayBox.set(l + wide * 0.705f, h * 0.585f, e, h * 0.81f); give.set(l + wide * 0.705f, h * 0.828f, e, h * 0.97f)
                    if (v is Put) { val x0 = right + gap * 2; roomS = min(tall * 0.96f, (e - x0) / 3.3f); val used = roomS * 3.22f; val x = x0 + (e - x0 - used) / 2; roomX[0] = x; roomX[1] = x + roomS * 0.98f; roomX[2] = x + roomS * 2.3f; roomY = h * 0.975f - roomS }
                }
                is Say -> { val bw = min(wide * 0.2f, h * 0.34f); give.set(e - bw, strip.top, e, strip.bottom - 3 * dp); strip.right = e - bw - gap * 1.5f }
                is Guide -> {
                    val left = min(wide * 0.5f, wide - (h * 0.985f - h * 0.185f) * 1.08f)
                    mapBox.set(l + left + gap * 1.5f, h * 0.19f, e, h * 0.98f); folkH = h * 0.26f; folkX = l + folkH * 0.42f; folkY = h * 0.43f
                    bubble.set(l + folkH * 0.95f, h * 0.2f, l + left, h * 0.415f); val bw = max(52 * dp, h * 0.12f); strip.set(l, h * 0.452f, l + left - bw - gap, h * 0.625f); give.set(l + left - bw, h * 0.452f, l + left, h * 0.62f); bankBox.set(l, h * 0.645f, l + left, h * 0.985f)
                }
            }
            val pad = bubble.height() * 0.09f
            pictureBox.set(bubble); pictureBox.inset(pad, pad); val drawn = v is Say || v.shown && v !is Guide; if (drawn) pictureBox.left = bubble.right - bubble.width() * (if (v is Serve || v is Put) 0.44f else 0.5f)
            textBox.set(bubble.left + pad * 1.6f, bubble.top + pad, if (drawn) pictureBox.left - pad else bubble.right - pad * 1.6f, bubble.bottom - pad)
            stripInner.set(strip); stripInner.inset(gap * 1.4f, gap * 0.7f)
            hits += Hit(Id.BUBBLE, 0, bubble); hits += Hit(Id.HINT, 0, hintAt)
            when (v) {
                is Serve -> { wares.forEachIndexed { i, a -> hits += Hit(Id.WARE, i, a) }; hits += Hit(Id.TRAY, 0, trayBox); hits += Hit(Id.GIVE, 0, give); giveText.set(s.menu["give"], give.width() * 0.66f, give.height() * 0.8f, h * 0.04f) }
                is Put -> { wares.forEachIndexed { i, a -> hits += Hit(Id.THING, i, a) }; for ((i, spot) in SPOTS.withIndex()) if (spotOpen(spot)) hits += Hit(Id.SPOT, i, RectF().also { painter.spotAt(spot, roomX[ROOM_OF[i]], roomY, roomS, it); val k = 24 * dp - it.width() / 2; if (k > 0) it.inset(-k, -k) }) }
                is Say -> { hits += Hit(Id.GIVE, 0, give); giveText.set(s.menu["say"], give.width() * 0.6f, give.height() * 0.8f, h * 0.042f) }
                is Guide -> { hits += Hit(Id.GIVE, 0, give); v.streets.places.keys.forEachIndexed { i, (x, y) -> val q = min(mapBox.width() / 5, mapBox.height() / 4) * 0.46f; val cx = painter.crossX(mapBox, x.toFloat()); val cy = painter.crossY(mapBox, y.toFloat()) - q * 0.2f; hits += Hit(Id.PLACE, i, RectF(cx - q, cy - q, cx + q, cy + q)) } }
            }
            hintText = s.shop.hints.toString(); words(); tiles(true)
        }
        money.textSize = max(h * 0.036f, 15 * dp)
    }
    private fun spotOpen(spot: String) = shift!!.let { s -> spot == (visit as Put).spot || s.shop.memory.known("s.$spot") || (s.shop.night == null) || "s.$spot" in io.github.realmrlogan.parlantern.play.Night.taughtBy(s.shop.night.index) }

    /** What the customer says, and above it what to do, or what it means. */
    private fun words(answer: String? = null, over: String? = null) {
        val s = shift ?: return; val v = visit; val h = height.toFloat(); val m = s.menu
        caption.colour = if (over == null && revealed) Palette.RED else Palette.TEAL
        val top = over ?: if (revealed && v !is Say) s.base.text(v.ask) else m["do." + when (v.kind) { Kind.SERVE, Kind.PAIR -> "serve"; Kind.ORDER -> "order"; Kind.GUIDE -> "guide"; Kind.PLACE -> "put"; Kind.LIKE -> "like"; else -> "say" }]
        caption.set(top, textBox.width(), textBox.height() * (if (revealed || guide) 0.42f else 0.36f), h * (if (guide) 0.026f else 0.032f), 10 * dp)
        said.set(answer ?: s.book.text(v.ask), textBox.width(), textBox.height() - caption.height - h * 0.012f, h * (if (guide) 0.045f else 0.062f), 11 * dp)
        if (v is Say && v.item == null && v.sky == null && v.stock == null) wish.set("${m["say_this"]}\n${s.base.text(v.answers[0])}", pictureBox.width() * 0.88f, pictureBox.height() * 0.86f, h * 0.042f)
    }

    /** Puts the tiles in their places. */
    private fun tiles(jump: Boolean = false) {
        if (shift == null) return; val v = visit; if (v !is Say && v !is Guide) return
        val h = height.toFloat(); val gap = 6 * dp; val most = max(h * 0.05f, 17 * dp); val side = if (v is Guide && v.whole) most * 1.25f else 0f
        letters = setter.lay(bank, bankBox, most, gap, max(48 * dp, h * 0.1f), side); if (jump) bank.forEach(Tile::jump)
        lineLetters = setter.lay(line, stripInner, min(most, letters * 1.1f), gap, stripInner.height().coerceAtMost(max(44 * dp, h * 0.1f)), if (v is Guide && v.whole) letters * 1.25f else 0f, centred = false); if (jump) line.forEach(Tile::jump)
        if (v is Say) ghost.set(s0().book.text(v.answers[0]), stripInner.width(), stripInner.height(), h * 0.042f)
    }
    private var lineLetters = 20f; private var goalAt: Pair<Int, Int>? = null
    private fun s0() = shift!!

    // ---- Time

    private fun advance(dt: Float) {
        time += dt; voice.step(dt); for (i in bank.indices) bank[i].step(dt); for (i in line.indices) line[i].step(dt)
        if (props == null || !ready) return
        t += dt
        when (phase) {
            Phase.COME -> if (t > 0.55f) { phase = Phase.ASK; t = 0f; speak() }
            Phase.ASK -> s0().shop.wait(dt)
            Phase.SPEAK -> if (!voice.busy) judge()
            Phase.WALK -> walk(dt)
            Phase.GLAD -> if (t > 1.5f && !voice.busy || t > 6f) { phase = Phase.GO; t = 0f }
            Phase.HUH -> if (t > 1.7f && !voice.busy || t > 6f) askAgain()
            Phase.GO -> if (t > 0.4f) { val s = s0(); if (s.shop.next()) come() else over() }
            else -> Unit
        }
    }
    private fun over() { phase = Phase.OVER; hits.clear(); onOver(shift!!) }

    /** The customer's words, again if they were said before. */
    private fun speak() { voice.say(s0().book.text(visit.ask), slow = slow, pitch = pitch()) }
    private fun pitch() = 0.93f + 0.025f * (visit.who * 5 % 7)

    private fun judge() { val v = visit; react(if (v is Say) s0().shop.say(line.map { it.text }) else s0().shop.arrive(line.map { it.text })) }

    private fun react(reply: Reply) {
        val s = s0(); val v = visit; val book = s.book; t = 0f; picked = -1
        when (reply) {
            is Reply.Good -> {
                phase = Phase.GLAD; face = Face.GLAD; gained = reply.coins; gainText = "+${reply.coins}"; bonus = reply.first && s.shop.streak % 5 == 0; moneyText = s.shop.coins.toString()
                val i = s.shop.served - 1; if (s.shop.night != null && i < tally.size) tally[i] = if (reply.first) 2 else 1
                sounds.play(if (reply.first) Sound.FIRST else Sound.GOOD, up = if (reply.first) (s.shop.streak - 1) % 5 else 0); sounds.play(Sound.COIN, 0.7f)
                val thanks = if (v is Guide) "there.${v.streets.goal}" else "ok.${if (reply.first) 1 + s.shop.served % 2 else 0}"
                revealed = true; words(book.text(thanks), if (v is Serve || v is Put) s.base.text(v.ask) else ""); voice.say(book.text(thanks), pitch = pitch()); onServed(v)
            }
            is Reply.Wrong -> {
                phase = Phase.HUH; face = Face.PUZZLED; sounds.play(Sound.WRONG)
                val meant = reply.meant; val text = book.text(meant ?: "huh")
                if (meant != null && meant.startsWith("want.")) { val i = Stock.item(meant); art.behind({ Picture(listOf(Thing(art.ware(Ware(i.good, i.paint)), i.count, i.paint?.takeIf { it == "big" || it == "small" }))) }) { if (phase == Phase.HUH) meantPicture = it } }
                words(text, when { meant == null -> ""; meant.startsWith("want.") -> s.menu["you_said"]; else -> s.base.text(meant) })
                // What was right so far may stay.
                if (v is Say) { keep = reply.kept }
                if (s.shop.over) voice.say(text, pitch = pitch()) else if (meant != null && !meant.startsWith("want.") && voice.can(text)) voice.say(text, pitch = pitch()) else voice.say(book.text("huh"), pitch = pitch())
            }
        }
    }
    private var keep = 0

    private fun askAgain() {
        val s = s0(); if (s.shop.over) { over(); return }
        val v = visit; phase = Phase.ASK; t = 0f; face = Face.CALM; meantPicture = null; tray.clear(); putAt = null; leg = -1; walk = emptyList(); trailed.clear()
        if (v is Say) { while (line.size > keep) bank.add(line.removeAt(line.size - 1).also { it.kept = false }); bank.sortBy { it.from }; line.forEach { it.kept = true } }
        if (v is Guide) { walkX = v.streets.start.x.toFloat(); walkY = v.streets.start.y.toFloat(); turn = v.streets.start.face.toFloat() }
        if (s.shop.slips >= 2) help()
        words(); tiles(); speak()
    }

    private fun help() { revealed = true; ghosted = true; words(); hintText = s0().shop.hints.toString() }

    /** The customer does just what they were told, a step at a time. */
    private fun walk(dt: Float) {
        val g = visit as Guide; val from = if (leg == 0) g.streets.start else walk[leg - 1]!!; val to = walk[leg]
        if (to == null) { // It can't be done: they look about, and give up.
            turn = from.face + sin(t * 9) * 0.35f; if (t > 1f && !voice.busy) judge(); return
        }
        val far = kotlin.math.abs(to.x - from.x) + kotlin.math.abs(to.y - from.y); val k = (t / (0.35f + 0.42f * far)).coerceIn(0f, 1f); val go = ((k - 0.2f) / 0.8f).coerceIn(0f, 1f)
        walkX = from.x + (to.x - from.x) * go; walkY = from.y + (to.y - from.y) * go
        var d = (to.face - from.face + 4) % 4; if (d == 3) d = -1; turn = from.face + d * min(1f, k / 0.2f)
        if (k >= 1f && !voice.busy) { trailed += to; if (leg + 1 < walk.size) startLeg(leg + 1) else judge() }
    }
    private fun startLeg(n: Int) { leg = n; t = 0f; if (n == 0) trailed += (visit as Guide).streets.start; steps.getOrNull(n)?.let { voice.say(s0().book.text(it.file)) }; sounds.play(Sound.STEP, 0.6f) }

    // ---- The player

    @SuppressLint("ClickableViewAccessibility") // where it is touched is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (shift == null || held) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (phase == Phase.GLAD && t > 0.5f) { voice.hush(); phase = Phase.GO; t = 0f; return true }; if (phase == Phase.HUH && t > 0.7f && !s0().shop.over) { voice.hush(); askAgain(); return true }
                if (phase != Phase.ASK) return true
                down = find(e.x, e.y); lastTap = time; dragged = false; val d = down
                if (d?.id == Id.THING) { if (picked != d.n) { picked = d.n; sounds.play(Sound.PICK); name((visit as Put).things[d.n].good) }; dragX = e.x; dragY = e.y }
            }
            MotionEvent.ACTION_MOVE -> if (down?.id == Id.THING && picked >= 0 && phase == Phase.ASK) { if (!dragged && kotlin.math.hypot(e.x - dragX, e.y - dragY) > 12 * dp) dragged = true; if (dragged) { dragX = e.x; dragY = e.y } }
            MotionEvent.ACTION_UP -> { val d = down; val on = find(e.x, e.y); down = null; if (phase == Phase.ASK && d != null) { if (dragged) { dragged = false; if (on?.id == Id.SPOT) use(on) } else if (on === d) use(d) } }
            MotionEvent.ACTION_CANCEL -> { down = null; dragged = false }
        }
        return true
    }

    private fun find(x: Float, y: Float): Hit? {
        // A tile moves, so it is looked up where it is going.
        for (i in line.indices) if (line[i].to.contains(x, y)) return Hit(Id.STRIP, i, line[i].to).let { h -> down?.takeIf { it.id == h.id && it.n == h.n } ?: h }
        val g = 3 * dp; for (i in bank.indices) { val b = bank[i].to; if (x > b.left - g && x < b.right + g && y > b.top - g && y < b.bottom + g) return down?.takeIf { it.id == Id.BANK && it.n == i } ?: Hit(Id.BANK, i, b) }
        for (i in hits.indices.reversed()) if (hits[i].at.contains(x, y) && (hits[i].id != Id.SPOT || picked >= 0)) return hits[i]
        return null
    }
    /** For the tests, and for keys: what is at a tile or a thing. */
    fun hit(id: Id, n: Int = 0): RectF? = when (id) { Id.BANK -> bank.firstOrNull { it.from == n }?.to; Id.STRIP -> line.getOrNull(n)?.to; else -> hits.firstOrNull { it.id == id && it.n == n }?.at }
    /** For the tests: a finger on it, and off again. */
    fun touch(id: Id, n: Int = 0) { val at = hit(id, n) ?: error("no $id $n"); for (what in intArrayOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) MotionEvent.obtain(0L, 0L, what, at.centerX(), at.centerY(), 0).let { onTouchEvent(it); it.recycle() } }
    val sentence: List<String> get() = line.map { it.text }
    val isReady get() = ready && (shift == null || props != null)

    private fun name(good: String) { voice.say(s0().book.word(good)) }

    private fun use(h: Hit) {
        val s = s0(); val v = visit; performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        when (h.id) {
            Id.BUBBLE -> { slow = !slow && voiceOnce; voiceOnce = true; speak() }
            Id.HINT -> { if (!ghosted) { sounds.play(Sound.HINT); s.shop.hint(); help() }; if (v is Say) voice.say(s.book.text(v.answers[0]), slow = true) else { slow = true; speak() } }
            Id.WARE -> { val w = (v as Serve).shelf[h.n]; if (tray.values.sum() >= 10 || tray.size > 2 && w !in tray) return; val n = (tray[w] ?: 0) + 1; tray[w] = n; sounds.play(Sound.DROP, up = min(n - 1, 5)); if (n == 1) name(w.good) else voice.say(s.book.text("c.$n")) }
            Id.TRAY -> { val last = tray.keys.lastOrNull() ?: return; sounds.play(Sound.BACK); val n = tray[last]!! - 1; if (n == 0) tray.remove(last) else tray[last] = n }
            Id.GIVE -> when (v) {
                is Serve -> if (tray.isEmpty()) sounds.play(Sound.BACK) else react(s.shop.serve(HashMap(tray)))
                is Say -> if (line.isEmpty()) sounds.play(Sound.BACK) else { phase = Phase.SPEAK; t = 0f; utter() }
                is Guide -> if (line.isEmpty()) sounds.play(Sound.BACK) else { val x = line.map { it.text }; steps = s.shop.steps(x); walk = s.shop.walk(x); phase = Phase.WALK; startLeg(0) }
                is Put -> Unit
            }
            Id.BANK -> {
                val b = bank[h.n]; if (v is Guide) { if (line.size >= if (v.whole) 7 else 14) return; line += Tile(b.text, b.from).apply { at.set(b.at) } } else { bank.removeAt(h.n); line += b }
                sounds.play(Sound.TILE); voice.say(b.text.let { if (v is Guide && v.whole) it else Book.bare(it) }); tiles()
            }
            Id.STRIP -> { if (line[h.n].from < 0) return; val b = line.removeAt(h.n); b.kept = false; if (v !is Guide) { bank += b; bank.sortBy { it.from } }; sounds.play(Sound.BACK); tiles() }
            Id.THING -> Unit
            Id.SPOT -> { val spot = SPOTS[h.n]; val thing = (v as Put).things[picked]; putAt = spot; putThing = picked; sounds.play(Sound.DROP); react(s.shop.put(thing, spot)) }
            Id.PLACE -> { named = h.n; val g = (v as Guide).streets; label.set(s.book.text("p.${g.places.values.elementAt(h.n)}"), mapBox.width() * 0.5f, height * 0.06f, height * 0.036f); voice.say(s.book.text("p.${g.places.values.elementAt(h.n)}")) }
        }
    }
    private var voiceOnce = false; private var putThing = -1

    /** The player's sentence aloud: whole if there is a voice for it, and otherwise word by word. */
    private fun utter() { val whole = line.joinToString(" ") { it.text }; if (voice.can(whole)) voice.say(whole) else voice.say(*line.map { Book.bare(it.text) }.toTypedArray()) }

    // ---- Drawing

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime(); val w = width.toFloat(); val h = height.toFloat(); val s = shift
        if (back == null || counter == null) c.drawColor(0xFF22305E.toInt())
        // Only the part of the street that shows between the awning and the counter.
        back?.let { b -> val k = max(w / b.width, h * 0.86f / b.height); val y = if (s == null) h * 0.72f else if (guide) folkY else shelfY; val x = (b.width - w / k) / 2; val y0 = h * 0.1f; part.set(x.toInt(), (y0 / k).toInt(), (x + w / k).toInt(), (y / k).toInt() + 1); r.set(0f, part.top * k, w, part.bottom * k); c.drawBitmap(b, part, r, painter.photo) }
        if (s == null) lumi?.let { folk(c, it, w * 0.225f, h * 0.72f, h * 0.5f, 0f) }
        else props?.let { q ->
            val slide = when (phase) { Phase.COME -> { val k = 1 - (t / 0.5f).coerceIn(0f, 1f); -k * k } Phase.GO -> (t / 0.4f).coerceIn(0f, 1f).let { it * it }; else -> 0f }
            folk(c, q.faces[face.ordinal], folkX + slide * (if (guide) w * 0.3f else w * 0.45f), folkY, folkH, if (voice.busy && phase == Phase.ASK || phase == Phase.GLAD) 1f else 0f)
        }
        counter?.let { b -> val y = if (s == null) h * 0.72f else if (guide) folkY else shelfY; r.set(0f, y, w, y + b.height * if (guide) 1.3f else 1f); c.drawBitmap(b, null, r, painter.photo) }
        pet?.let { val q = h * 0.13f; if (s == null) painter.image(c, it, w * 0.225f + h * 0.33f, h * 0.72f - q * 0.62f, q * 1.35f) else if (!guide) painter.image(c, it, folkX - folkH * 0.5f, shelfY - q * 0.47f, q) }
        posts(c, w, h); awning?.let { c.drawBitmap(it, 0f, 0f, null) }; lights(c, w, h)
        if (s != null) { if (props != null && phase != Phase.OVER) { if (phase != Phase.COME && phase != Phase.GO) talk(c, h); when (visit) { is Serve -> shelf(c, h); is Put -> room(c); is Say -> { sentence(c, h); drawBank(c) } is Guide -> { sentence(c, h); drawBank(c); streets(c, h) } } }; hud(c, h) }
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    private fun posts(c: Canvas, w: Float, h: Float) { val q = h * 0.018f; val y = if (shift == null) h * 0.72f else shelfY; if (guide) return; p.style = Paint.Style.FILL; p.color = 0xFF5E3520.toInt(); c.drawRect(0f, top * 0.7f, q, y, p); c.drawRect(w - q, top * 0.7f, w, y, p) }

    /** Breathes a little, and bobs with every word. */
    private fun folk(c: Canvas, b: Bitmap, x: Float, y: Float, h: Float, talk: Float) {
        val puff = 1 + 0.008f * sin(time * 2.2f) + talk * 0.014f * sin(time * 15); val w = h * b.width / b.height; r.set(x - w / 2 / puff, y - h * puff, x + w / 2 / puff, y + h * 0.01f); c.drawBitmap(b, null, r, painter.photo)
    }

    /** The string of lanterns: one for each customer, lit once they are served. On the Long Night, one for each slip that's left. */
    private fun lights(c: Canvas, w: Float, h: Float) {
        val s = shift; val q = lamps ?: return
        if (s == null) { for (i in 0 until 3) lamp(c, q.lit[i], w * (i + 0.5f) / 9 + sin(time * 1.4f + i) * h * 0.003f, h * (0.146f + i * 0.004f), 1.2f); return } // the name of the game hangs beside them
        val long = s.shop.night == null; val n = if (long) 3 else tally.size; val x0 = max(safeLeft, w * 0.015f) + h * 0.03f; val step = min(h * 0.07f, w * 0.5f / n); val y = h * 0.012f
        for (i in 0 until n) { val v = if (long) (if (i < s.shop.hearts) 2 else 0) else tally[i]; val k = if (long) 0 else i % 7; lamp(c, if (v == 1) q.dim else if (v == 2) q.lit[k] else q.dark[k], x0 + i * step, y, 1f) }
        if (!guide && phase != Phase.OVER) { // the customer's lantern burns down while they wait
            val x = x0 + h * 0.03f; val y0 = h * 0.143f; val b = q.full; lamp(c, q.spent, x, y0, 1f); val cut = y0 + h * 0.17f * (0.16f + 0.68f * (1 - s.shop.light)); if (s.shop.light > 0f) { c.save(); c.clipRect(x - b.width / 2f, cut, x + b.width / 2f, y0 + b.height); lamp(c, b, x, y0, 1f); c.restore() }
        }
    }
    private fun lamp(c: Canvas, b: Bitmap, x: Float, y: Float, k: Float) { r.set(x - b.width * k / 2, y, x + b.width * k / 2, y + b.height * k); c.drawBitmap(b, null, r, painter.photo) }

    private fun hud(c: Canvas, h: Float) {
        val on = !ghosted && phase == Phase.ASK; painter.ticket(c, hintAt, if (on) Palette.PAPER else Palette.GREY, 3 * dp, 9 * dp, if (down?.id == Id.HINT) 0.8f else 0f)
        icon(c, Icon.HINT, hintAt.centerX() - hintAt.width() * 0.06f, hintAt.centerY(), hintAt.width() * 0.6f, if (on) Palette.INK else Palette.SOFT)
        p.color = if (hintText == "0") Palette.GOLD else Palette.TEAL; val q = hintAt.width() * 0.2f; val x = hintAt.right - q * 0.9f; val y = hintAt.bottom - q * 0.8f
        if (hintText == "0") coin(c, x, y, q, p, path) else { c.drawCircle(x, y, q, p); val old = money.textSize; money.textSize = q * 1.5f; c.drawText(hintText, x - money.measureText(hintText) / 2, y + q * 0.52f, money); money.textSize = old }
        val m = money.measureText(moneyText); val rr = money.textSize * 0.62f; val e = hintAt.left - 10 * dp; r.set(e - m - rr * 3.6f, hintAt.centerY() - rr * 1.25f, e, hintAt.centerY() + rr * 1.25f); painter.box(c, r, rr * 1.25f, 0xD9182044.toInt()); coin(c, r.left + rr * 1.35f, r.centerY(), rr, p, path); c.drawText(moneyText, r.left + rr * 2.7f, r.centerY() + money.textSize * 0.36f, money)
        if (phase == Phase.GLAD) { // coins jump from the counter to the purse
            for (i in 0 until min(gained, 8)) { val k = ((t - 0.1f - i * 0.07f) / 0.55f).coerceIn(0f, 1f); if (k <= 0f || k >= 1f) continue; val x1 = r.left + rr * 1.35f; val y1 = r.centerY(); coin(c, folkX + (x1 - folkX) * k, folkY - h * 0.05f + (y1 - folkY + h * 0.05f) * k - sin(k * PI.toFloat()) * h * 0.12f, rr * 1.1f, p, path) }
        }
    }

    private fun icon(c: Canvas, i: Icon, x: Float, y: Float, size: Float, colour: Int) { iconPen.color = colour; c.save(); c.translate(x - size / 2, y - size / 2); c.scale(size / 24, size / 24); c.drawPath(icons.getValue(i), iconPen); c.restore() }

    /** The customer's bubble. */
    private fun talk(c: Canvas, h: Float) {
        val v = visit; val round = h * 0.025f; val lip = h * 0.007f; val quiet = v.byEar && !revealed && phase != Phase.HUH
        val colour = when (phase) { Phase.GLAD -> 0xFFE4EFC9.toInt(); Phase.HUH -> 0xFFF9D9B8.toInt(); else -> Palette.WHITE }
        val ty = bubble.top + bubble.height() * 0.62f; val tx = bubble.left - h * (if (guide) 0.025f else 0.045f); path.rewind(); path.moveTo(bubble.left + 1, ty - h * 0.03f); path.lineTo(tx, ty + h * 0.012f); path.lineTo(bubble.left + 1, ty + h * 0.03f); path.close()
        painter.ticket(c, bubble, colour, lip, round, if (down?.id == Id.BUBBLE) 0.6f else 0f); p.color = colour; c.drawPath(path, p)
        var y = textBox.top; caption.draw(c, textBox.left, y); y += caption.height + (if (caption.text.isEmpty()) 0f else h * 0.012f)
        if (quiet) { val q = min(textBox.height() - caption.height, h * 0.14f); icon(c, Icon.EAR, textBox.left + q * 0.5f, y + q * 0.5f, q * 0.8f, Palette.TEAL); painter.waves(c, textBox.left + q * 2.1f, y + q * 0.5f, q * 0.8f, time, voice.busy && phase == Phase.ASK, Palette.TEAL) }
        else { said.draw(c, textBox.left, y); if (!guide) icon(c, Icon.SOUND, textBox.left + h * 0.022f, bubble.bottom - h * 0.032f, h * 0.036f, if (voice.busy) Palette.TEAL else Palette.TEAL.fade(150)) }
        val q = props ?: return; val picture = meantPicture ?: q.picture
        if (v is Say || (v.shown && v !is Guide)) {
            painter.box(c, pictureBox, round * 0.6f, 0xFFF0E0BA.toInt()); painter.frame(c, pictureBox, round * 0.6f, 0x33101630, dp)
            val i = pictureBox.height() * 0.06f
            if (picture != null) painter.picture(c, picture, q.room, pictureBox.left + i, pictureBox.top + i, pictureBox.width() - 2 * i, pictureBox.height() - 2 * i) else if (v is Say) wish.draw(c, pictureBox.centerX(), pictureBox.centerY() - wish.height / 2)
        }
    }

    /** What the player is asked to touch next, when a word is new and they seem lost. */
    private val nudge get() = phase == Phase.ASK && visit.shown && time - lastTap > 4f && t > 4f

    private fun shelf(c: Canvas, h: Float) {
        val v = visit as Serve; val q = props!!; val lost = nudge; val round = h * 0.018f; var all = 0; for (n in tray.values) all += n
        for (i in wares.indices) {
            val at = wares[i]; val ware = v.shelf[i]; val hot = down?.let { it.id == Id.WARE && it.n == i } == true
            painter.box(c, at, round, if (hot) 0xFFFFE9B5.toInt() else 0xFFF0DDB0.toInt()); val s = min(at.width(), at.height()) * 0.92f * (when (ware.paint) { "small" -> 0.58f; "big" -> 1.06f; else -> 0.9f }) * if (hot) 1.06f else 1f
            painter.image(c, q.shelf[i], at.centerX(), at.centerY(), s)
            if (lost && all == 0 && v.wants[0].let { it.good == ware.good && it.paint == ware.paint }) painter.frame(c, at, round, Palette.RED.fade((150 + 100 * sin(time * 5)).toInt()), 4 * dp)
        }
        // The tray.
        painter.box(c, trayBox, round, 0xFF6E3F25.toInt()); r.set(trayBox); r.inset(h * 0.012f, h * 0.012f); painter.box(c, r, round * 0.7f, 0xFF8A5231.toInt())
        if (all > 0) {
            var x = r.left; val kinds = tray.size; val cell = r.width() / kinds; var k = 0; val right = r.width()
            for ((w, n) in tray) { val b = q.shelf[v.shelf.indexOf(w)]; painter.many(c, b, n, x + k * cell + right * 0.02f, trayBox.top + h * 0.018f, cell - right * 0.04f, trayBox.height() - h * 0.036f, trayBox.height() * 0.62f, if (w.paint == "small") 0.6f else 1f); k++ }
        }
        give(c, h, all > 0, Icon.OK, lost && all >= v.wants.sumOf { it.count })
    }

    private fun give(c: Canvas, h: Float, on: Boolean, i: Icon, lost: Boolean) {
        val lit = on && phase == Phase.ASK
        painter.ticket(c, give, if (lit) Palette.RED else 0xFFA58A66.toInt(), 4 * dp, h * 0.016f, if (down?.id == Id.GIVE) 0.8f else 0f)
        if (lost) painter.frame(c, give, h * 0.016f, Palette.GOLD.fade((150 + 100 * sin(time * 5)).toInt()), 4 * dp)
        if (guide) { icon(c, Icon.PLAY, give.centerX(), give.centerY(), min(give.width(), give.height()) * 0.6f, Palette.WHITE); return }
        val s = h * 0.045f; val w = giveText.width + s * 1.3f; val x = give.centerX() - w / 2; icon(c, i, x + s / 2, give.centerY(), s, Palette.WHITE); giveText.draw(c, x + s * 1.3f + giveText.width / 2, give.centerY() - giveText.height / 2)
    }

    private fun room(c: Canvas) {
        val v = visit as Put; val q = props!!; val lost = nudge
        r.set(roomX[0] - roomS * 0.08f, wares[0].top, roomX[2] + roomS * 1.02f, height * 0.985f + 1); painter.box(c, r, height * 0.018f, 0xFFF3E3BD.toInt()); r.top = roomY + roomS * 0.9f; painter.box(c, r, height * 0.018f, 0xFFDCC48F.toInt())
        for (i in 0..2) painter.furniture(c, q.room, i, roomX[i], roomY, roomS)
        for (i in hits.indices) if (hits[i].id == Id.SPOT) { val h = hits[i]; val at = h.at; if (picked >= 0 && putAt == null) painter.frame(c, at, at.width() * 0.2f, if (lost && SPOTS[h.n] == v.spot) Palette.RED else 0x991D2440.toInt(), 2.5f * dp) }
        putAt?.let { spot -> val i = SPOTS.indexOf(spot); val k = ROOM_OF[i]; painter.spotAt(spot, roomX[k], roomY, roomS, r); val x = r.centerX(); val y = r.centerY(); val size = r.width(); painter.image(c, q.shelf[putThing], x, y - (1 - min(1f, t * 6)) * size * 0.4f, size); if (spot == "in_box") painter.boxFront(c, q.room, roomX[0], roomY, roomS) }
        val round = height * 0.018f
        for (i in wares.indices) {
            val at = wares[i]; painter.box(c, at, round, if (picked == i) 0xFFFFE9B5.toInt() else 0xFFF0DDB0.toInt()); if (putAt != null && putThing == i || dragged && picked == i) continue
            painter.image(c, q.shelf[i], at.centerX(), at.centerY(), min(at.width(), at.height()) * 0.86f); if (picked == i) painter.frame(c, at, round, Palette.RED, 3 * dp) else if (lost && picked < 0 && v.things[i] == v.thing) painter.frame(c, at, round, Palette.RED.fade((150 + 100 * sin(time * 5)).toInt()), 4 * dp)
        }
        if (dragged && picked >= 0) painter.image(c, q.shelf[picked], dragX, dragY - roomS * 0.12f, roomS * 0.46f)
    }

    /** The player's own words, on a strip of paper. */
    private fun sentence(c: Canvas, h: Float) {
        painter.box(c, strip, h * 0.018f, 0xFFF7ECD2.toInt()); painter.frame(c, strip, h * 0.018f, 0x40101630, dp * 1.5f)
        val v = visit
        if (line.isEmpty()) { if (v is Say && (v.shown || ghosted)) ghost.draw(c, stripInner.left, stripInner.centerY() - ghost.height / 2) }
        val lit = if (phase == Phase.SPEAK) voice.said - 1 else -1; val whole = phase == Phase.SPEAK && voice.said <= 1 && t < 0.2f
        for (i in line.indices) tile(c, line[i], lineLetters, if (phase == Phase.SPEAK && (i <= lit || whole)) Palette.GOLD else if (phase == Phase.WALK && stepOf(i) == leg) Palette.GOLD else if (line[i].kept) 0xFFDCE6B8.toInt() else Palette.WHITE)
        give(c, h, line.isNotEmpty(), Icon.TALK, nudge && complete())
    }
    private fun complete(): Boolean { if (line.size != need.size) return false; for (i in line.indices) if (line[i].text != need[i]) return false; return true }
    private fun stepOf(i: Int) = if ((visit as Guide).whole) i else i / 2

    private fun drawBank(c: Canvas) {
        val want = if ((visit.shown && nudge || ghosted) && phase == Phase.ASK) nextTile() else null
        for (i in bank.indices) { val b = bank[i]; tile(c, b, letters, Palette.PAPER); if (b.text == want) painter.frame(c, b.at, height * 0.014f, Palette.RED.fade((150 + 100 * sin(time * 5)).toInt()), 3.5f * dp) }
    }
    /** The tiles of a right answer. */
    private var need: List<String> = emptyList()
    /** The one that comes next. */
    private fun nextTile(): String? { for (k in line.indices) if (k >= need.size || line[k].text != need[k]) return null; return need.getOrNull(line.size) }

    private fun tile(c: Canvas, b: Tile, size: Float, colour: Int) {
        val hot = down?.at === b.to; painter.ticket(c, b.at, if (hot) 0xFFFFE9B5.toInt() else colour, 2.5f * dp, height * 0.014f, if (hot) 0.8f else 0f)
        val g = visit as? Guide; val text = setter.p; text.textSize = size; text.color = Palette.INK; var x = b.at.centerX()
        if (g != null && g.whole) { val s = size * 1.1f; x += size * 0.62f; icon(c, STEP_ICONS[stepNamed(b.text)], b.at.left + size * 0.4f + s / 2, b.at.centerY(), s, Palette.RED) }
        c.drawText(b.text, x, b.at.centerY() + size * 0.35f, text)
    }
    private fun stepNamed(tile: String): Int { val book = s0().book; for (i in stepTexts.indices) if (stepTexts[i] == tile) return i; if (stepBook !== book) { stepBook = book; stepTexts = Array(Step.entries.size) { book.text(Step.entries[it].file) }; return stepNamed(tile) }; return 0 }
    private var stepTexts = emptyArray<String>(); private var stepBook: Book? = null

    private fun streets(c: Canvas, h: Float) {
        val v = visit as Guide; val q = props?.map ?: return; val goalAt = goalAt ?: return
        r.set(mapBox); r.inset(-h * 0.008f, -h * 0.008f); painter.ticket(c, r, Palette.WHITE, h * 0.008f, h * 0.02f)
        c.save(); c.clipRect(mapBox); c.drawBitmap(props!!.streets!!, null, mapBox, painter.photo); if (v.shown || revealed) painter.glow(c, mapBox, goalAt, time)
        val x = painter.crossX(mapBox, walkX); val y = painter.crossY(mapBox, walkY)
        for (i in 1 until trailed.size) painter.trail(c, mapBox, trailed[i - 1], painter.crossX(mapBox, trailed[i].x.toFloat()), painter.crossY(mapBox, trailed[i].y.toFloat())); if (trailed.isNotEmpty()) painter.trail(c, mapBox, trailed.last(), x, y)
        painter.walker(c, x, y, turn, min(mapBox.width() / 5, mapBox.height() / 4) * 0.56f, q.who)
        if (named >= 0) { val hit = hits.first { it.id == Id.PLACE && it.n == named }.at; val w = label.width + h * 0.03f; val cx = hit.centerX().coerceIn(mapBox.left + w / 2, mapBox.right - w / 2); r.set(cx - w / 2, hit.bottom - h * 0.02f, cx + w / 2, hit.bottom - h * 0.02f + label.height + h * 0.01f); painter.box(c, r, h * 0.01f, Palette.WHITE); label.draw(c, cx, r.top + h * 0.005f) }
        c.restore()
    }

    /** Frames a second, and the most work any one of them took. Debug builds only. */
    private class FrameMeter {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.WHITE; typeface = Fonts.bold; textSize = 22f; textAlign = Paint.Align.CENTER }
        private var frames = 0; private var time = 0f; private var worst = 0L; private var text = ""
        fun work(ns: Long) { worst = max(worst, ns) }
        fun frame(dt: Float) { frames++; time += dt; if (time < 1f) return; text = "${(frames / time + 0.5f).toInt()} fps, ${worst / 1_000_000} ms"; frames = 0; time = 0f; worst = 0L }
        fun draw(c: Canvas, h: Int) = c.drawText(text, c.width / 2f, h - 8f, p)
    }

    companion object {
        val SPOTS = listOf("on_table", "under_table", "by_table", "in_box", "on_chair", "under_chair"); private val ROOM_OF = intArrayOf(1, 1, 1, 0, 2, 2)
        private val STEP_ICONS = arrayOf(Icon.AHEAD, Icon.LEFT, Icon.RIGHT, Icon.BRIDGE, Icon.FOUNTAIN)
    }
}

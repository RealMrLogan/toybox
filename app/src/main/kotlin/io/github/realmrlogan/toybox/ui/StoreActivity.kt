package io.github.realmrlogan.toybox.ui

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.Toybox
import io.github.realmrlogan.toybox.device.Notifier
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.library.Shelf
import io.github.realmrlogan.toybox.store.Store
import io.github.realmrlogan.toybox.store.StoreEvents

/** Home: "My games" (the launcher) and "Get games" (the store), switched by two big tabs. */
class StoreActivity : Activity() {
    private enum class Tab { MINE, GET }

    private lateinit var store: Store
    private lateinit var scroll: ScrollView
    private lateinit var content: LinearLayout
    private lateinit var nav: LinearLayout
    private var tab = Tab.MINE
    private var shelf: Shelf? = null
    private var tidyFor: String? = null
    private val progressLabels = mutableMapOf<String, TextView>()
    private val tablet get() = resources.configuration.smallestScreenWidthDp >= 600
    private val onEvent: (Boolean) -> Unit = { reload -> if (reload) reload() else updateProgress() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Fonts.load(assets)
        store = Toybox.store(this)
        window.setDecorFitsSystemWindows(false)

        content = column(22)
        scroll = ScrollView(this).apply { isFillViewport = true; addView(content) }
        nav = row(12).apply { setBackgroundColor(Palette.INK) }
        val root = column().apply {
            addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(nav, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        root.setOnApplyWindowInsetsListener { _, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val side = dp(if (tablet) 32 else 20)
            content.setPadding(side + bars.left, dp(28) + bars.top, side + bars.right, dp(28))
            nav.setPadding(dp(16) + bars.left, dp(14), dp(16) + bars.right, dp(14) + bars.bottom)
            insets
        }
        setContentView(root)
        handleOpen(intent)
        askForNotifications()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOpen(intent)
        render()
    }

    /** Notifications open a tab, or the put-away question for one game. */
    private fun handleOpen(intent: Intent) {
        when (intent.getStringExtra(Notifier.EXTRA_OPEN)) {
            Notifier.OPEN_GET_GAMES -> tab = Tab.GET
            Notifier.OPEN_TIDY -> { tab = Tab.MINE; tidyFor = intent.getStringExtra(Notifier.EXTRA_PACKAGE) }
        }
        intent.removeExtra(Notifier.EXTRA_OPEN)
    }

    override fun onResume() {
        super.onResume()
        StoreEvents.visibleScreens++
        StoreEvents.listen(onEvent)
        reload()
        store.io.execute {
            if (store.refresh()) store.updateGames(store.shelf())
        }
    }

    override fun onPause() {
        super.onPause()
        StoreEvents.visibleScreens--
        StoreEvents.unlisten(onEvent)
        if (tab == Tab.GET) markSeen()
    }

    private fun markSeen() {
        shelf?.toGet?.map { it.packageName }?.let { pkgs -> store.io.execute { store.markSeen(pkgs) } }
    }

    private fun reload() {
        store.io.execute {
            val next = store.shelf()
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                shelf = next
                render()
                StoreEvents.message?.let {
                    StoreEvents.message = null
                    Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                }
                tidyFor?.let { pkg ->
                    tidyFor = null
                    next.myGames.firstOrNull { it.packageName == pkg }?.let { askPutAway(listOf(it), fromTidy = true) }
                }
            }
        }
    }

    private fun updateProgress() {
        if (StoreEvents.progress.keys.any { it !in progressLabels }) return render()
        progressLabels.forEach { (pkg, label) -> showProgress(label, StoreEvents.progress[pkg]) }
    }

    private fun switchTo(next: Tab) {
        if (tab == next) return
        if (tab == Tab.GET) markSeen()
        tab = next
        render()
        scroll.scrollTo(0, 0)
    }

    private fun render() {
        val shelf = shelf ?: return
        val y = scroll.scrollY
        progressLabels.clear()
        content.removeAllViews()
        scroll.background = DotsDrawable(this, if (tab == Tab.MINE) Palette.YELLOW else Palette.MINT)
        if (tab == Tab.MINE) renderMine(shelf) else renderGet(shelf)
        renderNav(shelf)
        scroll.post { scroll.scrollTo(0, y) }
    }

    // ---- My games -------------------------------------------------------------------------------

    private fun renderMine(shelf: Shelf) {
        content.addView(header(if (tablet) 52 else 40, "Let's play!", onlineSticker() ?: View(this)).apply {
            // Admin corner: long-press the title for the settings the store needs.
            getChildAt(0).setOnLongClickListener { showAdmin(); true }
        })
        if (!store.apps.canInstall()) content.addView(setupCard())

        if (store.online && shelf.newCount > 0) content.addView(newGamesStrip(shelf.newCount))
        shelf.myGames.firstOrNull()?.let { content.addView(lastPlayedCard(it)) }

        if (shelf.myGames.isEmpty()) {
            content.addView(messageCard("No games yet!", if (store.catalog != null) "Pick one to start." else
                "Connect to the internet to find games.", if (store.catalog != null) "Get games" else null) { switchTo(Tab.GET) })
        } else {
            val tidy = if (shelf.tidy.isEmpty()) null else pill("Tidy up", R.drawable.ic_put_away, Palette.WHITE,
                heightDp = 48, sizeSp = 17) { askPutAway(shelf.tidy, fromTidy = true) }
            content.addView(sectionHeader("All my games", tidy))
            content.addView(grid(shelf.myGames, TileKind.PLAY))
        }

        if (shelf.putAway.isNotEmpty()) {
            content.addView(column(14).apply {
                background = chunky(0x73FFFFFF, 26, shadowDp = 0, dashed = true, pressable = false)
                setPadding(dp(16), dp(16), dp(16), dp(20))
                addView(column(2).apply {
                    addView(title("Put away", 22))
                    addView(text(if (store.online) "Tap one to bring it back" else "Needs internet to bring back", 14,
                        color = Palette.TEXT_SOFT))
                })
                addView(grid(shelf.putAway, TileKind.AWAY, inset = 32))
            })
        }
    }

    /** Online/Offline, or nothing until the first catalog check finishes. */
    private fun onlineSticker(): View? {
        val online = store.reachable ?: return null
        return row(6).apply {
            background = chunky(if (online) Palette.WHITE else Palette.GREY, 99, shadowDp = 3, pressable = false)
            setPadding(dp(12), dp(6), dp(12) + dp(3), dp(6) + dp(3))
            if (online) addView(View(context).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Palette.GREEN) }
            }, LinearLayout.LayoutParams(dp(10), dp(10)))
            else addView(icon(R.drawable.ic_offline, 16))
            addView(text(if (online) "Online" else "Offline", 14, Fonts.heavy))
            rotation = 4f
        }
    }

    private fun setupCard() = column(12).apply {
        background = chunky(Palette.WHITE, 24, pressable = false)
        setPadding(dp(18), dp(16), dp(18) + dp(SHADOW_DP), dp(18) + dp(SHADOW_DP))
        addView(title("For admins", 22))
        addView(text("Let Toybox install games on this device. You only need to do this once.", 16))
        addView(pill("Allow", null, Palette.YELLOW, heightDp = 52, sizeSp = 19) {
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
        }.lp(LinearLayout.LayoutParams.WRAP_CONTENT))
    }

    private fun newGamesStrip(count: Int) = row(14).apply {
        background = chunky(Palette.PURPLE, 24)
        setPadding(dp(16), dp(14), dp(16) + dp(SHADOW_DP), dp(14) + dp(SHADOW_DP))
        val stack = FrameLayout(context)
        Palette.TILES.take(3).forEachIndexed { i, color ->
            stack.addView(View(context).apply {
                background = chunky(color, 12, shadowDp = 0, pressable = false)
                rotation = floatArrayOf(-8f, 4f, -3f)[i]
            }, FrameLayout.LayoutParams(dp(38), dp(38)).apply { leftMargin = dp(26) * i })
        }
        addView(stack, LinearLayout.LayoutParams(dp(38 + 26 * 2), dp(40)))
        addView(title(if (count == 1) "1 new game!" else "$count new games!", 23, Palette.WHITE).lp(0, weight = 1f))
        addView(FrameLayout(context).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Palette.WHITE); setStroke(dp(3), Palette.INK) }
            addView(icon(R.drawable.ic_next, 20), FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        contentDescription = "$count new games. Open Get games."
        setOnClickListener { switchTo(Tab.GET) }
    }

    private fun lastPlayedCard(game: Game) = row(14).apply {
        background = chunky(Palette.WHITE, 28)
        setPadding(dp(14), dp(14), dp(14) + dp(SHADOW_DP), dp(14) + dp(SHADOW_DP))
        val size = dp(if (tablet) 104 else 88)
        addView(SquareFrame(context).apply {
            background = chunky(Palette.tileFor(game.packageName), 22, shadowDp = 0, pressable = false)
            rotation = -4f
            fillIcon(this, game, store, size)
        }, LinearLayout.LayoutParams(size, size))
        addView(column(2).apply {
            addView(text("READY TO PLAY", 13, Fonts.heavy, Palette.LABEL).apply { letterSpacing = 0.08f })
            addView(title(game.name, if (tablet) 36 else 30))
        }.lp(0, weight = 1f))
        addView(FrameLayout(context).apply {
            background = chunky(Palette.PINK, 99, shadowDp = 3)
            addView(icon(R.drawable.ic_play, 30), FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER).apply {
                rightMargin = dp(3); bottomMargin = dp(3)
            })
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(68), dp(68)))
        contentDescription = "Play ${game.name}"
        setOnClickListener { play(game) }
        setOnLongClickListener { openGame(game); true }
    }

    // ---- Get games ------------------------------------------------------------------------------

    private fun renderGet(shelf: Shelf) {
        content.addView(header(if (tablet) 52 else 40, "Get games", sticker("All free · no ads", Palette.WHITE, -4f).apply {
            textSize = 14f
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }))
        if (!store.online) content.addView(messageCard("You're offline", "Connect to the internet to get new games.", null) {})
        if (store.catalog != null && shelf.toGet.isEmpty()) {
            content.addView(messageCard("You have every game!", "New ones will show up here.", null) {})
        }
        val featured = shelf.toGet.firstOrNull() ?: return
        content.addView(featuredCard(featured))
        val rest = shelf.toGet.drop(1)
        if (rest.isNotEmpty()) {
            content.addView(sectionHeader("More to try", null))
            content.addView(grid(rest, TileKind.GET))
        }
    }

    private fun featuredCard(game: Game) = column().apply {
        background = chunky(Palette.WHITE, 28)
        setPadding(dp(3), dp(3), dp(3) + dp(SHADOW_DP), dp(3) + dp(SHADOW_DP)) // inside the 3dp outline
        val heroHeight = dp(if (tablet) 190 else 150)
        addView(FrameLayout(context).apply {
            background = GradientDrawable().apply {
                val r = dp(25).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
                setColor(Palette.tileFor(game.packageName))
            }
            val size = dp(if (tablet) 120 else 96)
            addView(SquareFrame(context).apply {
                background = chunky(Palette.WHITE, 24, pressable = false)
                setPadding(0, 0, dp(SHADOW_DP), dp(SHADOW_DP))
                rotation = -5f
                fillIcon(this, game, store, size - dp(SHADOW_DP))
            }, FrameLayout.LayoutParams(size, size, Gravity.CENTER))
            if (game.isNew) addView(sticker("Just added!", Palette.PINK, -6f).apply { textSize = 15f },
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = dp(14); topMargin = dp(14)
                })
            addView(progressOverlay(game.packageName, progressLabels))
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, heroHeight))
        addView(View(context).apply { setBackgroundColor(Palette.INK) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3)))
        addView(row(12).apply {
            setPadding(dp(16), dp(14), dp(16), dp(16))
            addView(column(2).apply {
                addView(title(game.name, 26))
                game.listing?.summary?.takeIf { it.isNotBlank() }?.let { addView(text(it, 15, color = Palette.TEXT_SOFT)) }
            }.lp(0, weight = 1f))
            addView(getButton(game))
        })
        contentDescription = game.name
        setOnClickListener { openGame(game) }
    }

    private fun getButton(game: Game): View {
        val busy = StoreEvents.progress.containsKey(game.packageName)
        return when {
            busy -> pill("Getting…", null, null, heightDp = 56, onClick = null)
            store.online -> pill("Get", R.drawable.ic_get, Palette.INK, Palette.WHITE, heightDp = 56) { store.get(game.listing!!) }
            else -> pill("Get", R.drawable.ic_get, null, heightDp = 56, onClick = null)
        }
    }

    // ---- Shared pieces --------------------------------------------------------------------------

    private fun header(sizeSp: Int, label: String, side: View) = row().apply {
        addView(title(label, sizeSp).lp(0, weight = 1f))
        addView(side)
    }

    private fun sectionHeader(label: String, action: View?) = row().apply {
        addView(title(label, 26).lp(0, weight = 1f))
        action?.let { addView(it) }
    }

    private fun messageCard(heading: String, body: String, action: String?, onAction: () -> Unit) = column(10).apply {
        background = chunky(0x8CFFFFFF.toInt(), 26, shadowDp = 0, dashed = true, pressable = false)
        setPadding(dp(20), dp(18), dp(20), dp(20))
        addView(title(heading, 24))
        addView(text(body, 17, color = Palette.TEXT_SOFT))
        action?.let { addView(pill(it, R.drawable.ic_get, Palette.WHITE, heightDp = 56, onClick = onAction).lp(LinearLayout.LayoutParams.WRAP_CONTENT)) }
    }

    /** Games in rows; tiles are about 96dp on a phone and 140dp on a tablet, at least three across. */
    private fun grid(games: List<Game>, kind: TileKind, inset: Int = 0): View {
        val widthDp = resources.configuration.screenWidthDp - (if (tablet) 64 else 40) - inset
        val gap = 14
        val target = if (tablet) 140 else 96
        val cols = maxOf(3, (widthDp + gap) / (target + gap))
        val size = dp((widthDp - gap * (cols - 1)) / cols)
        return column(18).apply {
            games.chunked(cols).forEach { line ->
                addView(row(gap).apply {
                    line.forEach { game -> addView(tile(game, kind, size)) }
                })
            }
        }
    }

    private fun tile(game: Game, kind: TileKind, size: Int): View {
        val enabled = when (kind) {
            TileKind.PLAY -> true
            TileKind.AWAY, TileKind.GET -> store.online
        }
        return gameTile(game, kind, store, size, enabled, progressLabels,
            onClick = {
                when (kind) {
                    TileKind.PLAY -> play(game)
                    TileKind.AWAY -> store.bringBack(game.packageName)
                    TileKind.GET -> openGame(game)
                }
            },
            onLongClick = { openGame(game) })
    }

    private fun renderNav(shelf: Shelf) {
        nav.removeAllViews()
        val mine = tab == Tab.MINE
        nav.addView(tabButton("My games", R.drawable.ic_games, if (mine) Palette.YELLOW else null, null) { switchTo(Tab.MINE) })
        val badge = if (store.online && shelf.newCount > 0) shelf.newCount else null
        nav.addView(tabButton("Get games", R.drawable.ic_get, if (!mine) Palette.MINT else null, badge) { switchTo(Tab.GET) })
    }

    private fun tabButton(label: String, iconRes: Int, activeFill: Int?, badge: Int?, onClick: () -> Unit): View {
        val color = if (activeFill != null) Palette.INK else Palette.WHITE
        val face = row(8).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { cornerRadius = dp(22).toFloat(); setColor(activeFill ?: Palette.INK_SOFT) }
            addView(icon(iconRes, 26, color))
            addView(title(label, 21, color))
        }
        return FrameLayout(this).apply {
            addView(face, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(64), Gravity.BOTTOM))
            if (badge != null) addView(sticker("$badge", Palette.PINK, 8f).apply { textSize = 15f },
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END).apply { rightMargin = dp(6) })
            setPadding(0, dp(10), 0, 0)
            contentDescription = if (badge != null) "$label, $badge new" else label
            isSelected = activeFill != null
            setOnClickListener { onClick() }
        }.lp(0, weight = 1f)
    }

    // ---- Actions --------------------------------------------------------------------------------

    private fun play(game: Game) {
        if (!store.apps.launch(game.packageName)) Toast.makeText(this, "Can't open ${game.name}", Toast.LENGTH_SHORT).show()
    }

    private fun openGame(game: Game) = startActivity(GameActivity.intent(this, game.packageName))

    private fun askPutAway(games: List<Game>, fromTidy: Boolean) {
        val game = games.firstOrNull() ?: return
        PutAwayDialog.show(this, store, game, fromTidy) { askPutAway(games.drop(1), fromTidy) }
    }

    private fun askForNotifications() {
        val prefs = getPreferences(MODE_PRIVATE)
        if (prefs.getBoolean("askedNotifications", false)) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        prefs.edit().putBoolean("askedNotifications", true).apply()
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    /** Settings an admin sets once, hidden behind a long-press on the title. */
    private fun showAdmin() {
        val items = arrayOf(
            "Install games: " + if (store.apps.canInstall()) "allowed" else "not allowed yet",
            "Usage access: " + if (store.apps.hasUsageAccess()) "on" else "off (tidy up only counts games opened here)",
            "Notifications",
        )
        AlertDialog.Builder(this)
            .setTitle("Admins")
            .setItems(items) { _, which ->
                val intent = when (which) {
                    0 -> Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
                    1 -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    else -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                }
                startActivity(intent)
            }
            .setNegativeButton("Close", null)
            .show()
    }
}

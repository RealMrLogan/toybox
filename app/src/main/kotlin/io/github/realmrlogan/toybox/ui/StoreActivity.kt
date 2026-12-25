package io.github.realmrlogan.toybox.ui

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.Toybox
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.library.Shelf
import io.github.realmrlogan.toybox.store.Store
import io.github.realmrlogan.toybox.store.UNANSWERED_MILLIS

/** Home: "My games" (the launcher) and "Get games" (the store), switched by two big tabs. */
class StoreActivity : Activity() {
    companion object {
        private const val EXTRA_OPEN = "io.github.realmrlogan.toybox.OPEN"
        private const val OPEN_GET_GAMES = "get"
        private const val OPEN_TIDY = "tidy"
        private const val EXTRA_PACKAGE = "io.github.realmrlogan.toybox.NOTIFIED_PACKAGE"

        fun openGetGames(context: Context): Intent = Intent(context, StoreActivity::class.java).putExtra(EXTRA_OPEN, OPEN_GET_GAMES)

        /** Opens My games and asks about putting [pkg] away. */
        fun openTidy(context: Context, pkg: String): Intent =
            Intent(context, StoreActivity::class.java).putExtra(EXTRA_OPEN, OPEN_TIDY).putExtra(EXTRA_PACKAGE, pkg)
    }

    internal enum class Tab { MINE, GET }

    internal lateinit var store: Store
    private lateinit var scroll: ScrollView
    internal lateinit var content: LinearLayout
    private lateinit var nav: LinearLayout
    private var tab = Tab.MINE
    private var shelf: Shelf? = null
    private var tidyFor: String? = null
    internal val veils = mutableMapOf<String, ProgressVeil>()
    internal val tablet get() = resources.configuration.smallestScreenWidthDp >= 600
    private val onEvent: (Boolean) -> Unit = { reload ->
        updateProgress() // straight away: loading the shelf can wait on the network
        if (reload) reload()
    }
    private val releaseUnanswered = Runnable { store.releaseUnanswered() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Fonts.load(assets)
        store = Toybox.store(this)
        drawEdgeToEdge()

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
        when (intent.getStringExtra(EXTRA_OPEN)) {
            OPEN_GET_GAMES -> tab = Tab.GET
            OPEN_TIDY -> { tab = Tab.MINE; tidyFor = intent.getStringExtra(EXTRA_PACKAGE) }
        }
        intent.removeExtra(EXTRA_OPEN)
    }

    override fun onResume() {
        super.onResume()
        store.events.visibleScreens++
        store.events.listen(onEvent)
        onEvent(true)
        scroll.postDelayed(releaseUnanswered, UNANSWERED_MILLIS)
        store.io.execute {
            if (store.refresh()) store.updateGames(store.shelf())
        }
    }

    override fun onPause() {
        super.onPause()
        store.events.visibleScreens--
        store.events.unlisten(onEvent)
        scroll.removeCallbacks(releaseUnanswered)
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
                store.events.message?.let {
                    store.events.message = null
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
        veils.forEach { (pkg, veil) -> veil.show(store.events.progress[pkg]) }
    }

    internal fun switchTo(next: Tab) {
        if (tab == next) return
        if (tab == Tab.GET) markSeen()
        tab = next
        render()
        scroll.scrollTo(0, 0)
    }

    private fun render() {
        val shelf = shelf ?: return
        val y = scroll.scrollY
        veils.clear()
        content.removeAllViews()
        scroll.background = DotsDrawable(this, if (tab == Tab.MINE) Palette.YELLOW else Palette.MINT)
        if (tab == Tab.MINE) renderMine(shelf) else renderGet(shelf)
        renderNav(shelf)
        scroll.post { scroll.scrollTo(0, y) }
    }

    // ---- Shared pieces --------------------------------------------------------------------------

    internal fun header(sizeSp: Int, label: String, side: View) = row().apply {
        addView(title(label, sizeSp).lp(0, weight = 1f))
        addView(side)
    }

    internal fun sectionHeader(label: String, action: View?) = row().apply {
        addView(title(label, 26).lp(0, weight = 1f))
        action?.let { addView(it) }
    }

    internal fun messageCard(heading: String, body: String, action: String?, onAction: () -> Unit) = column(10).apply {
        background = chunky(0x8CFFFFFF.toInt(), 26, shadowDp = 0, dashed = true, pressable = false)
        setPadding(dp(20), dp(18), dp(20), dp(20))
        addView(title(heading, 24))
        addView(text(body, 17, color = Palette.TEXT_SOFT))
        action?.let { addView(pill(it, R.drawable.ic_get, Palette.WHITE, heightDp = 56, onClick = onAction).lp(LinearLayout.LayoutParams.WRAP_CONTENT)) }
    }

    /** Games in rows; tiles are about 96dp on a phone and 140dp on a tablet, at least three across. */
    internal fun grid(games: List<Game>, kind: TileKind, inset: Int = 0): View {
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
        return gameTile(game, kind, store, size, enabled, veils,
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
        if (!store.launch(game.packageName)) Toast.makeText(this, "Can't open ${game.name}", Toast.LENGTH_SHORT).show()
    }

    internal fun openGame(game: Game) = startActivity(GameActivity.intent(this, game.packageName))

    internal fun askPutAway(games: List<Game>, fromTidy: Boolean) {
        val game = games.firstOrNull() ?: return
        PutAwayDialog.show(this, store, game, fromTidy) { askPutAway(games.drop(1), fromTidy) }
    }

    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT < 33) return // granted at install before Android 13
        val prefs = getPreferences(MODE_PRIVATE)
        if (prefs.getBoolean("askedNotifications", false)) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        prefs.edit().putBoolean("askedNotifications", true).apply()
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    /** Settings an admin sets once, hidden behind a long-press on the title. */
    internal fun showAdmin() {
        val items = arrayOf(
            "Install games: " + if (store.canInstall()) "allowed" else "not allowed yet",
            "Usage access: " + if (store.hasUsageAccess()) "on" else "off (tidy up only counts games opened here)",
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

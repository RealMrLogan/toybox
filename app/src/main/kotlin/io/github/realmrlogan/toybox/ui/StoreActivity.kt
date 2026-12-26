package io.github.realmrlogan.toybox.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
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
import io.github.realmrlogan.toybox.library.Speed
import io.github.realmrlogan.toybox.store.Store
import io.github.realmrlogan.toybox.store.UNANSWERED_MILLIS

/** The side navigation, its padding included. */
private const val NAV_WIDTH_DP = 104

/** Home: "My games" (the launcher), "Get games" (the store) and "Settings". The navigation is at the bottom, or at the side when wide. */
class StoreActivity : Activity() {
    companion object {
        private const val EXTRA_OPEN = "io.github.realmrlogan.toybox.OPEN"
        private const val OPEN_GET_GAMES = "get"
        private const val OPEN_TIDY = "tidy"
        private const val STATE_TAB = "tab"
        private const val EXTRA_PACKAGE = "io.github.realmrlogan.toybox.NOTIFIED_PACKAGE"

        fun openGetGames(context: Context): Intent = Intent(context, StoreActivity::class.java).putExtra(EXTRA_OPEN, OPEN_GET_GAMES)

        /** Opens My games and asks about removing [pkg]. */
        fun openTidy(context: Context, pkg: String): Intent =
            Intent(context, StoreActivity::class.java).putExtra(EXTRA_OPEN, OPEN_TIDY).putExtra(EXTRA_PACKAGE, pkg)
    }

    internal enum class Tab { MINE, GET, SETTINGS }

    internal lateinit var store: Store
    private lateinit var scroll: ScrollView
    internal lateinit var content: LinearLayout
    private lateinit var nav: LinearLayout
    private var tab = Tab.MINE
    private var shelf: Shelf? = null
    /** How smoothly each game has run, by package name. */
    internal var speeds: Map<String, Speed> = emptyMap(); private set
    private var tidyFor: String? = null
    internal val veils = Veils()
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

        savedInstanceState?.getString(STATE_TAB)?.let { tab = Tab.valueOf(it) }

        content = column(24)
        scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false; addView(content) }
        nav = (if (wide) column(8) else row(4)).apply { setBackgroundColor(Palette.SURFACE) }
        val root = LinearLayout(this).apply {
            orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            if (wide) {
                addView(nav.lp(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT))
                addView(scroll.lp(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
            } else {
                addView(scroll.lp(height = 0, weight = 1f))
                addView(nav.lp())
            }
        }
        root.setOnApplyWindowInsetsListener { _, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val side = dp(sideDp)
            content.setPadding(side + if (wide) 0 else bars.left, dp(24) + bars.top, side + bars.right, dp(28) + if (wide) bars.bottom else 0)
            if (wide) nav.setPadding(dp(8) + bars.left, dp(20) + bars.top, dp(8), dp(8) + bars.bottom)
            else nav.setPadding(dp(8) + bars.left, dp(8), dp(8) + bars.right, dp(8) + bars.bottom)
            insets
        }
        setContentView(root)
        handleOpen(intent)
        askForNotifications()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_TAB, tab.name)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOpen(intent)
        render()
    }

    /** Notifications open a tab, or the question about removing for one game. */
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
            val plays = Toybox.of(this).playReports.all()
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                speeds = plays
                shelf = next
                render()
                store.events.message?.let {
                    store.events.message = null
                    Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                }
                tidyFor?.let { pkg ->
                    tidyFor = null
                    next.myGames.firstOrNull { it.packageName == pkg }?.let { askRemove(listOf(it)) }
                }
            }
        }
    }

    private fun updateProgress() {
        veils.show(store.events.progress)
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
        when (tab) {
            Tab.MINE -> renderMine(shelf)
            Tab.GET -> renderGet(shelf)
            Tab.SETTINGS -> renderSettings(shelf)
        }
        renderNav(shelf)
        scroll.post { scroll.scrollTo(0, y) }
    }

    // ---- Shared pieces --------------------------------------------------------------------------

    private val sideDp get() = if (wide) 28 else 20

    internal fun header(label: String, side: View?) = row(12).apply {
        minimumHeight = dp(40)
        addView(title(label, if (wide) 34 else 30).lp(0, weight = 1f))
        side?.let { addView(it) }
    }

    internal fun sectionHeader(label: String, count: String, action: View?) = row(10).apply {
        minimumHeight = dp(if (action == null) 28 else 48)
        addView(title(label, 20))
        addView(text(count, 16, Fonts.medium, Palette.TEXT_SOFT).lp(0, weight = 1f))
        action?.let { addView(it) }
    }

    internal fun messageCard(heading: String, body: String, action: String?, onAction: () -> Unit) = column(12).apply {
        background = surface(Palette.SURFACE, 20)
        setPadding(dp(20), dp(20), dp(20), dp(20))
        addView(title(heading, 20))
        addView(prose(body))
        action?.let { addView(button(it, R.drawable.ic_get, ButtonStyle.MAIN, onClick = onAction).lp(LinearLayout.LayoutParams.WRAP_CONTENT)) }
    }

    /** Games in rows of at least three; the icons are about 100dp on a phone and 130dp on a tablet. */
    internal fun grid(games: List<Game>, away: Boolean): View {
        val bars = window.decorView.rootWindowInsets?.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        val barsPx = if (bars == null) 0 else bars.left + bars.right
        val widthDp = resources.configuration.screenWidthDp - 2 * sideDp - (if (wide) NAV_WIDTH_DP else 0) -
            (barsPx / resources.displayMetrics.density).toInt()
        val gap = if (wide) 20 else 16
        val target = if (wide) 124 else 96
        val columns = maxOf(3, (widthDp + gap) / (target + gap))
        val size = (widthDp - gap * (columns - 1)) / columns
        return column(16).apply {
            games.chunked(columns).forEach { line ->
                addView(row(gap).apply {
                    line.forEach { game ->
                        addView(gameTile(game, away, store, size, enabled = !away || store.online, veils,
                            onClick = { if (away) store.bringBack(game.packageName) else play(game) },
                            onMore = { openGame(game) }))
                    }
                })
            }
        }
    }

    private fun renderNav(shelf: Shelf) {
        nav.removeAllViews()
        nav.addView(tabButton(Tab.MINE, "My games", R.drawable.ic_games, 0))
        nav.addView(tabButton(Tab.GET, "Get games", R.drawable.ic_get, if (store.online) shelf.newCount else 0))
        nav.addView(tabButton(Tab.SETTINGS, "Settings", R.drawable.ic_settings, 0))
    }

    /** An icon in a pill over its name; [badge] counts what's new there. */
    private fun tabButton(to: Tab, label: String, iconRes: Int, badge: Int): View {
        val on = tab == to
        val pill = FrameLayout(this).apply {
            background = surface(if (on) Palette.ACCENT else 0, 16)
            addView(icon(iconRes, 24, if (on) Palette.ON_ACCENT else Palette.TEXT_SOFT), FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
            if (badge > 0 && !on) addView(tag("$badge"), FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END))
        }
        return column(5).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            addView(pill.lp(dp(64), dp(32)))
            addView(text(label, 13, Fonts.medium, if (on) Palette.TEXT else Palette.TEXT_SOFT).lp(LinearLayout.LayoutParams.WRAP_CONTENT))
            background = pressable(0, 16)
            setPadding(0, dp(6), 0, dp(6))
            contentDescription = if (badge > 0) "$label, $badge new" else label
            isSelected = on
            setOnClickListener { switchTo(to) }
            if (wide) lp(dp(NAV_WIDTH_DP - 16)) else lp(0, weight = 1f)
        }
    }

    // ---- Actions --------------------------------------------------------------------------------

    internal fun play(game: Game) {
        if (!store.launch(game.packageName)) Toast.makeText(this, "Can't open ${game.name}", Toast.LENGTH_SHORT).show()
    }

    internal fun openGame(game: Game) = startActivity(GameActivity.intent(this, game.packageName))

    /** Asks about each of [games] in turn; the store suggests them, the player didn't pick them. */
    internal fun askRemove(games: List<Game>) {
        val game = games.firstOrNull() ?: return
        RemoveDialog.show(this, store, game, suggested = true) { askRemove(games.drop(1)) }
    }

    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT < 33) return // granted at install before Android 13
        val prefs = getPreferences(MODE_PRIVATE)
        if (prefs.getBoolean("askedNotifications", false)) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        prefs.edit().putBoolean("askedNotifications", true).apply()
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }
}

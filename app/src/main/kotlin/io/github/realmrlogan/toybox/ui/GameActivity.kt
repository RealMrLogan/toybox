package io.github.realmrlogan.toybox.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.Toybox
import io.github.realmrlogan.toybox.device.ImageCache
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.store.Store
import io.github.realmrlogan.toybox.store.UNANSWERED_MILLIS

/** One game's page: its own pictures and words from the catalog, and the one action that fits (Get, Play, Bring back), and what can be done with it. */
class GameActivity : Activity() {
    companion object {
        private const val EXTRA_PACKAGE = "io.github.realmrlogan.toybox.GAME"
        private const val MAX_WIDTH_DP = 880
        fun intent(context: Context, pkg: String) = Intent(context, GameActivity::class.java).putExtra(EXTRA_PACKAGE, pkg)
    }

    private lateinit var store: Store
    private lateinit var images: ImageCache
    private lateinit var pkg: String
    private lateinit var scroll: ScrollView
    private lateinit var content: LinearLayout
    private var game: Game? = null
    private val veils = Veils()
    private val onEvent: (Boolean) -> Unit = { reload ->
        if (reload) {
            // Loading the shelf can wait on the network, so swap Play for "Updating…" (or back) before that.
            if (game?.installed?.archived == false) render()
            reload()
        } else veils.show(store.events.progress)
    }

    private val releaseUnanswered = Runnable { store.releaseUnanswered() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Fonts.load(assets)
        store = Toybox.store(this)
        images = Toybox.of(this).images
        pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: return finish()
        drawEdgeToEdge()
        content = column(28)
        scroll = ScrollView(this).apply {
            clipToPadding = false
            isFillViewport = true
            addView(FrameLayout(context).apply {
                val width = minOf(dp(MAX_WIDTH_DP), resources.displayMetrics.widthPixels)
                addView(content, FrameLayout.LayoutParams(width, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL))
            })
            setOnApplyWindowInsetsListener { v, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                insets
            }
        }
        content.setPadding(dp(20), dp(12), dp(20), dp(32))
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        store.events.visibleScreens++
        store.events.listen(onEvent)
        onEvent(true)
        scroll.postDelayed(releaseUnanswered, UNANSWERED_MILLIS)
    }

    override fun onPause() {
        super.onPause()
        store.events.visibleScreens--
        store.events.unlisten(onEvent)
        scroll.removeCallbacks(releaseUnanswered)
    }

    private fun reload() {
        store.io.execute {
            val shelf = store.shelf()
            val found = (shelf.myGames + shelf.putAway + shelf.toGet).firstOrNull { it.packageName == pkg }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                if (found == null) return@runOnUiThread finish() // removed, or left the catalog uninstalled
                game = found
                render()
                store.events.message?.let {
                    store.events.message = null
                    Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun render() {
        val game = game ?: return
        val y = scroll.scrollY
        veils.clear()
        content.removeAllViews()
        content.addView(iconButton(R.drawable.ic_back, "Back") { finish() }.lp(dp(48), dp(48)))

        val words = column(8).apply {
            addView(title(game.name, if (wide) 34 else 28))
            game.listing?.summary?.takeIf { it.isNotBlank() }?.let { addView(prose(it)) }
        }
        val action = column(10, mainAction(game).lp()).apply {
            if (game.installed == null && game.keptSave) addView(prose("Your progress will come back.", 15, Palette.GOOD))
        }
        val top = row(if (wide) 24 else 18, liveIcon(game, store, if (wide) 136 else 104, veils), words.lp(0, weight = 1f))
        if (wide) {
            words.addView(action.lp(dp(260)).apply { (layoutParams as LinearLayout.LayoutParams).topMargin = dp(8) })
            content.addView(top)
        } else content.addView(column(20, top, action.lp()))

        game.listing?.screenshotUrls?.takeIf { it.isNotEmpty() }?.let { content.addView(screenshots(it)) }
        game.listing?.description?.takeIf { it.isNotBlank() }?.let {
            content.addView(section("About", prose(it)))
        }
        manageRows(game).takeIf { it.isNotEmpty() }?.let { content.addView(section("Manage", *it.toTypedArray())) }
        version(game)?.let { content.addView(prose(it, 14)) }
        // render() runs again on install progress; keep the reader where they were.
        scroll.post { scroll.scrollTo(0, y) }
    }

    private fun section(label: String, vararg children: View) = column(12, title(label, 20), *children)

    /** What can be done with a game on the device, or with the save it left behind, one row each. */
    private fun manageRows(game: Game): List<View> = buildList {
        if (game.installed?.archived == false) add(actionRow(R.drawable.ic_trash, "Remove game",
            if (store.canKeepSave(game)) "Frees up space. You can keep your progress." else "Frees up space. Your progress is deleted too.",
            ink = Palette.DANGER) { RemoveDialog.show(this@GameActivity, store, game, suggested = false) {} })
        if (store.canClearSave(game)) add(actionRow(R.drawable.ic_restart, "Clear save data", "Deletes your progress in this game.",
            ink = Palette.DANGER) { ClearSaveDialog.show(this@GameActivity, store, game) })
    }

    private fun version(game: Game): String? {
        val listing = game.listing ?: return null
        val megabytes = maxOf(1, (listing.size + 500_000) / 1_000_000)
        return listOf(listing.versionName.takeIf { it.isNotBlank() }?.let { "Version $it" }, "$megabytes MB").filterNotNull().joinToString(" · ")
    }

    private fun screenshots(urls: List<String>): View {
        val height = dp(if (wide) 260 else 200)
        val strip = row(12)
        urls.forEachIndexed { i, url ->
            val image = RoundedPicture(this, dp(16).toFloat()).apply {
                contentDescription = "Screenshot ${i + 1} of ${urls.size}"
            }
            images.show(url, height * 2, fetch = true) { picture ->
                if (picture != null) {
                    image.lp(height * picture.width / picture.height, height)
                    image.bitmap = picture
                }
            }
            if (image.bitmap == null) image.lp(height * 8 / 5, height) // until it loads
            strip.addView(image)
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(strip)
        }
    }

    private fun mainAction(game: Game): View {
        val installed = game.installed
        val busy = store.events.progress.containsKey(game.packageName)
        fun waiting(label: String, iconRes: Int? = null) = button(label, iconRes, heightDp = 56, onClick = null)
        fun main(label: String, iconRes: Int, onClick: () -> Unit) = button(label, iconRes, ButtonStyle.MAIN, 56, onClick = onClick)
        return when {
            installed != null && !installed.archived ->
                if (busy) waiting("Updating…")
                else main("Play", R.drawable.ic_play) {
                    if (!store.launch(game.packageName)) Toast.makeText(this, "Can't open ${game.name}", Toast.LENGTH_SHORT).show()
                }
            busy -> waiting(if (installed != null) "Bringing back…" else "Getting…")
            !store.online -> waiting("Needs internet", R.drawable.ic_offline)
            installed != null -> main("Bring back", R.drawable.ic_get) { store.bringBack(game.packageName) }
            else -> main("Get", R.drawable.ic_get) { store.get(game.listing!!) }
        }
    }
}

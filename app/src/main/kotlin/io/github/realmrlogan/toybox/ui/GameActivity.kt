package io.github.realmrlogan.toybox.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.Toybox
import io.github.realmrlogan.toybox.device.ImageCache
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.store.Store
import io.github.realmrlogan.toybox.store.UNANSWERED_MILLIS

/** One game's page: its own pictures and words from the catalog, and the one action that fits (Get, Play, Bring back). */
class GameActivity : Activity() {
    companion object {
        private const val EXTRA_PACKAGE = "io.github.realmrlogan.toybox.GAME"
        fun intent(context: Context, pkg: String) = Intent(context, GameActivity::class.java).putExtra(EXTRA_PACKAGE, pkg)
    }

    private lateinit var store: Store
    private lateinit var images: ImageCache
    private lateinit var pkg: String
    private lateinit var root: LinearLayout
    private var game: Game? = null
    private val veils = mutableMapOf<String, ProgressVeil>()
    private var scroll: ScrollView? = null
    private var insetTop = 0
    private var insetBottom = 0
    private val tablet get() = resources.configuration.smallestScreenWidthDp >= 600
    private val onEvent: (Boolean) -> Unit = { reload ->
        if (reload) {
            // Loading the shelf can wait on the network, so swap Play for "Updating…" (or back) before that.
            if (game?.installed?.archived == false) render()
            reload()
        } else veils.forEach { (pkg, veil) -> veil.show(store.events.progress[pkg]) }
    }

    private val releaseUnanswered = Runnable { store.releaseUnanswered() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Fonts.load(assets)
        store = Toybox.store(this)
        images = Toybox.of(this).images
        pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: return finish()
        drawEdgeToEdge()
        root = column()
        root.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            v.setPadding(bars.left, 0, bars.right, 0)
            insetTop = bars.top
            insetBottom = bars.bottom
            render()
            insets
        }
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        store.events.visibleScreens++
        store.events.listen(onEvent)
        onEvent(true)
        root.postDelayed(releaseUnanswered, UNANSWERED_MILLIS)
    }

    override fun onPause() {
        super.onPause()
        store.events.visibleScreens--
        store.events.unlisten(onEvent)
        root.removeCallbacks(releaseUnanswered)
    }

    private fun reload() {
        store.io.execute {
            val shelf = store.shelf()
            val found = (shelf.myGames + shelf.putAway + shelf.toGet).firstOrNull { it.packageName == pkg }
            found?.listing?.screenshotUrls?.forEach { runCatching { images.fetch(it) } }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                if (found == null) return@runOnUiThread finish() // removed, or left the catalog uninstalled
                game = found
                render()
            }
        }
    }

    private fun render() {
        val game = game ?: return
        val keptScroll = scroll?.scrollY ?: 0
        veils.clear()
        root.removeAllViews()
        root.background = DotsDrawable(this, Palette.tileFor(game.packageName))

        val header = row(14).apply {
            setPadding(dp(20), insetTop + dp(10), dp(20), dp(12))
            addView(backButton(), LinearLayout.LayoutParams(dp(56), dp(56)))
            addView(SquareFrame(this@GameActivity).apply {
                val size = dp(56)
                background = chunky(Palette.WHITE, 16, shadowDp = 3, pressable = false)
                setPadding(0, 0, dp(3), dp(3))
                rotation = -3f
                fillIcon(this, game, store, size - dp(3))
                addView(progressVeil(game.packageName, veils).apply { show(store.events.progress[game.packageName]) })
            }, LinearLayout.LayoutParams(dp(56), dp(56)))
            addView(title(game.name, if (tablet) 34 else 28).apply {
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }.lp(0, weight = 1f))
        }

        val sheet = column(20).apply {
            background = GradientDrawable().apply {
                val r = dp(32).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
                setColor(Palette.WHITE)
                setStroke(dp(3), Palette.INK)
            }
            setPadding(dp(20), dp(24), dp(20), dp(20))
            game.listing?.summary?.takeIf { it.isNotBlank() }?.let { addView(text(it, 19, Fonts.heavy)) }
            game.listing?.screenshotUrls?.takeIf { it.isNotEmpty() }?.let { addView(screenshots(it)) }
            game.listing?.description?.takeIf { it.isNotBlank() }?.let {
                addView(text(it, 17, color = 0xFF2A2238.toInt()).apply { setLineSpacing(0f, 1.4f) })
            }
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(column().apply {
                addView(header)
                addView(sheet, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            })
        }
        this.scroll = scroll
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        // render() runs again on install progress; keep the reader where they were.
        scroll.post { scroll.scrollTo(0, keptScroll) }

        root.addView(row(12, *actions(game)).apply {
            setBackgroundColor(Palette.WHITE)
            setPadding(dp(16), dp(14), dp(16), dp(14) + insetBottom)
        })
    }

    private fun backButton() = FrameLayout(this).apply {
        background = chunky(Palette.WHITE, 99, shadowDp = 3)
        addView(icon(R.drawable.ic_back, 26), FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER).apply {
            rightMargin = dp(3); bottomMargin = dp(3)
        })
        contentDescription = "Back"
        setOnClickListener { finish() }
    }

    private fun screenshots(urls: List<String>): View {
        val height = dp(if (tablet) 300 else 220)
        val strip = row(14).apply { setPadding(0, dp(4), dp(20), dp(10)) }
        urls.forEachIndexed { i, url ->
            val image = ImageView(this).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                adjustViewBounds = true
                background = chunky(0xFFE8F6FF.toInt(), 18, pressable = false)
                setPadding(dp(3), dp(3), dp(3) + dp(SHADOW_DP), dp(3) + dp(SHADOW_DP))
                contentDescription = "Screenshot ${i + 1} of ${urls.size}"
                rotation = floatArrayOf(-1.5f, 1f, 0f)[i % 3]
            }
            val bitmap = images.inMemory(url, height * 2)
            if (bitmap != null) image.setImageBitmap(bitmap)
            else store.io.execute {
                val loaded = images.load(url, height * 2)
                image.post { if (loaded != null) image.setImageBitmap(loaded) }
            }
            strip.addView(image, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, height))
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
            addView(strip)
        }
    }

    private fun actions(game: Game): Array<View> {
        val installed = game.installed
        val busy = store.events.progress.containsKey(game.packageName)
        val online = store.online
        return when {
            installed != null && !installed.archived -> arrayOf(
                FrameLayout(this).apply {
                    background = chunky(Palette.WHITE, 24)
                    addView(icon(R.drawable.ic_put_away, 28), FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER).apply {
                        rightMargin = dp(SHADOW_DP); bottomMargin = dp(SHADOW_DP)
                    })
                    contentDescription = "Put away ${game.name}"
                    setOnClickListener { PutAwayDialog.show(this@GameActivity, store, game, fromTidy = false) {} }
                }.lp(dp(72), dp(72)),
                if (busy) pill("Updating…", null, null, heightDp = 72, sizeSp = 28, onClick = null).lp(0, weight = 1f)
                else pill("Play", R.drawable.ic_play, Palette.PINK, heightDp = 72, sizeSp = 30) {
                    if (!store.launch(game.packageName)) Toast.makeText(this, "Can't open ${game.name}", Toast.LENGTH_SHORT).show()
                }.lp(0, weight = 1f),
            )
            installed != null -> arrayOf(
                when {
                    busy -> pill("Bringing back…", null, null, heightDp = 72, sizeSp = 26, onClick = null)
                    online -> pill("Bring back", R.drawable.ic_get, Palette.PURPLE, Palette.WHITE, heightDp = 72, sizeSp = 28) {
                        store.bringBack(game.packageName)
                    }
                    else -> pill("Needs internet", R.drawable.ic_offline, null, heightDp = 72, sizeSp = 26, onClick = null)
                }.lp(0, weight = 1f),
            )
            else -> arrayOf(
                when {
                    busy -> pill("Getting…", null, null, heightDp = 72, sizeSp = 28, onClick = null)
                    online -> pill("Get", R.drawable.ic_get, Palette.INK, Palette.WHITE, heightDp = 72, sizeSp = 30) {
                        store.get(game.listing!!)
                    }
                    else -> pill("Needs internet", R.drawable.ic_offline, null, heightDp = 72, sizeSp = 26, onClick = null)
                }.lp(0, weight = 1f),
            )
        }
    }
}

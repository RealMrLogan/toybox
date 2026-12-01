package io.github.realmrlogan.toybox.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.Toybox
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.store.Store
import io.github.realmrlogan.toybox.store.StoreEvents

/** One game's page: its own pictures and words from the catalog, and the one action that fits (Get, Play, Bring back). */
class GameActivity : Activity() {
    companion object {
        private const val EXTRA_PACKAGE = "io.github.realmrlogan.toybox.GAME"
        fun intent(context: Context, pkg: String) = Intent(context, GameActivity::class.java).putExtra(EXTRA_PACKAGE, pkg)
    }

    private lateinit var store: Store
    private lateinit var pkg: String
    private lateinit var root: LinearLayout
    private var game: Game? = null
    private val progressLabels = mutableMapOf<String, TextView>()
    private var insetTop = 0
    private var insetBottom = 0
    private val tablet get() = resources.configuration.smallestScreenWidthDp >= 600
    private val onEvent: (Boolean) -> Unit = { reload -> if (reload) reload() else render() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Fonts.load(assets)
        store = Toybox.store(this)
        pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: return finish()
        window.setDecorFitsSystemWindows(false)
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
        StoreEvents.visibleScreens++
        StoreEvents.listen(onEvent)
        reload()
    }

    override fun onPause() {
        super.onPause()
        StoreEvents.visibleScreens--
        StoreEvents.unlisten(onEvent)
    }

    private fun reload() {
        store.io.execute {
            val shelf = store.shelf()
            val found = (shelf.myGames + shelf.putAway + shelf.toGet).firstOrNull { it.packageName == pkg }
            found?.listing?.screenshotUrls?.forEach { runCatching { store.images.fetch(it) } }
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
        progressLabels.clear()
        root.removeAllViews()
        val color = Palette.tileFor(game.packageName)
        root.background = DotsDrawable(this, color)

        val hero = column(12).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(16) + insetTop, dp(20), dp(24))
        }
        hero.addView(FrameLayout(this).apply {
            background = chunky(Palette.WHITE, 99, shadowDp = 3)
            addView(icon(R.drawable.ic_back, 26), FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER).apply {
                rightMargin = dp(3); bottomMargin = dp(3)
            })
            contentDescription = "Back"
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(56), dp(56)).apply { gravity = Gravity.START })
        val size = dp(if (tablet) 150 else 128)
        hero.addView(SquareFrame(this).apply {
            background = chunky(Palette.WHITE, 34, shadowDp = 6, pressable = false)
            setPadding(0, 0, dp(6), dp(6))
            rotation = -5f
            fillIcon(this, game, store, size - dp(6))
            addView(progressOverlay(game.packageName, progressLabels))
        }, LinearLayout.LayoutParams(size, size))
        hero.addView(title(game.name, if (tablet) 52 else 44).apply { gravity = Gravity.CENTER })
        game.listing?.summary?.takeIf { it.isNotBlank() }?.let {
            hero.addView(text(it, 17).apply { gravity = Gravity.CENTER })
        }
        root.addView(hero)

        val sheet = column(20).apply {
            setPadding(dp(20), dp(24), dp(20), dp(20))
            addView(row(10).apply {
                addView(sticker("Free", Palette.YELLOW, -3f).apply { textSize = 15f })
                addView(sticker("No ads", 0xFFFF9EBB.toInt(), 2f).apply { textSize = 15f })
                addView(sticker("Plays offline", Palette.MINT, -1f).apply { textSize = 15f })
            })
            game.listing?.screenshotUrls?.takeIf { it.isNotEmpty() }?.let { addView(screenshots(it)) }
            game.listing?.description?.takeIf { it.isNotBlank() }?.let {
                addView(text(it, 17, color = 0xFF2A2238.toInt()).apply { setLineSpacing(0f, 1.4f) })
            }
        }
        root.addView(ScrollView(this).apply {
            background = GradientDrawable().apply {
                val r = dp(32).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
                setColor(Palette.WHITE)
                setStroke(dp(3), Palette.INK)
            }
            addView(sheet)
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        root.addView(row(12, *actions(game)).apply {
            setBackgroundColor(Palette.WHITE)
            setPadding(dp(16), dp(14), dp(16), dp(14) + insetBottom)
        })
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
                clipToOutline = false
                contentDescription = "Screenshot ${i + 1} of ${urls.size}"
                rotation = floatArrayOf(-1.5f, 1f, 0f)[i % 3]
            }
            val bitmap = store.images.inMemory(url, height * 2)
            if (bitmap != null) image.setImageBitmap(bitmap)
            else store.io.execute {
                val loaded = store.images.load(url, height * 2)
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
        val busy = StoreEvents.progress.containsKey(game.packageName)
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
                    if (!store.apps.launch(game.packageName)) Toast.makeText(this, "Can't open ${game.name}", Toast.LENGTH_SHORT).show()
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

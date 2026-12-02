package com.carplay.music.overlay

import android.content.Context
import android.content.Intent
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.carplay.music.MainActivity
import com.carplay.music.domain.PlayerState
import com.carplay.music.playback.ArtworkBitmap

/**
 * Lightweight WindowManager overlay (flat translucent panel — no Compose/blur).
 */
class FloatingMiniPlayerWindow(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val windowManager =
        appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = appContext.resources.displayMetrics.density

    private var root: ViewGroup? = null
    private var coverView: ImageView? = null
    private var titleView: TextView? = null
    private var artistView: TextView? = null
    private var playPauseButton: ImageButton? = null

    private var layoutParams: WindowManager.LayoutParams? = null
    private var dragDownX = 0f
    private var dragDownY = 0f
    private var dragParamX = 0
    private var dragParamY = 0
    private var lastCoverKey: String? = null

    var onTogglePlayPause: (() -> Unit)? = null
    var onSkipPrevious: (() -> Unit)? = null
    var onSkipNext: (() -> Unit)? = null
    var onDismiss: (() -> Unit)? = null

    val isShowing: Boolean get() = root != null

    fun show(state: PlayerState) {
        if (root == null) {
            attach()
        }
        lastCoverKey = null
        bind(state)
    }

    fun update(state: PlayerState) {
        if (root == null) return
        bind(state)
    }

    fun hide() {
        val view = root ?: return
        runCatching { windowManager.removeView(view) }
        root = null
        coverView = null
        titleView = null
        artistView = null
        playPauseButton = null
        layoutParams = null
        lastCoverKey = null
    }

    private fun attach() {
        val panel = buildPanel()
        val params = WindowManager.LayoutParams(
            dp(320),
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(72)
        }
        layoutParams = params
        root = panel
        windowManager.addView(panel, params)
    }

    private fun buildPanel(): ViewGroup {
        val panelBackground = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setColor(0xCC121212.toInt())
        }

        val row = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(10), dp(10), dp(6), dp(10))
            background = panelBackground
            elevation = dp(6).toFloat()
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        val coverCorner = dp(10).toFloat()
        val cover = ImageView(appContext).apply {
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(52)).apply {
                marginEnd = dp(10)
            }
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(0x33FFFFFF)
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, coverCorner)
                }
            }
        }
        coverView = cover
        row.addView(cover)

        val meta = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        val title = TextView(appContext).apply {
            setTextColor(0xFFFFFFFF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        }
        val artist = TextView(appContext).apply {
            setTextColor(0xB3FFFFFF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        titleView = title
        artistView = artist
        meta.addView(title)
        meta.addView(artist)
        row.addView(meta)

        val playPause = ImageButton(appContext).apply {
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
            setBackgroundColor(0x00000000)
            setImageResource(android.R.drawable.ic_media_pause)
            setColorFilter(0xFFFFFFFF.toInt())
            contentDescription = "Play or pause"
            setOnClickListener { onTogglePlayPause?.invoke() }
        }
        playPauseButton = playPause
        row.addView(playPause)

        val previous = ImageButton(appContext).apply {
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(44))
            setBackgroundColor(0x00000000)
            setImageResource(android.R.drawable.ic_media_previous)
            setColorFilter(0xFFFFFFFF.toInt())
            contentDescription = "Previous"
            setOnClickListener { onSkipPrevious?.invoke() }
        }
        row.addView(previous)

        val next = ImageButton(appContext).apply {
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(44))
            setBackgroundColor(0x00000000)
            setImageResource(android.R.drawable.ic_media_next)
            setColorFilter(0xFFFFFFFF.toInt())
            contentDescription = "Next"
            setOnClickListener { onSkipNext?.invoke() }
        }
        row.addView(next)

        val close = ImageButton(appContext).apply {
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(44))
            setBackgroundColor(0x00000000)
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(0xB3FFFFFF.toInt())
            contentDescription = "Dismiss"
            setOnClickListener { onDismiss?.invoke() }
        }
        row.addView(close)

        val container = FrameLayout(appContext).apply {
            addView(row)
            setOnTouchListener { _, event -> handleDrag(event) }
            setOnClickListener { openApp() }
        }
        // Cover/meta open app; buttons consume their own clicks.
        cover.setOnClickListener { openApp() }
        meta.setOnClickListener { openApp() }
        title.setOnClickListener { openApp() }
        artist.setOnClickListener { openApp() }

        return container
    }

    private fun bind(state: PlayerState) {
        val track = state.currentTrack
        titleView?.text = track?.title?.takeIf { it.isNotBlank() }
            ?: if (state.isBluetooth) "Bluetooth audio" else "Nothing playing"
        artistView?.text = track?.artist?.takeIf { it.isNotBlank() }
            ?: if (state.isBluetooth) "Phone" else ""
        playPauseButton?.setImageResource(
            if (state.isPlaying) {
                android.R.drawable.ic_media_pause
            } else {
                android.R.drawable.ic_media_play
            },
        )
        val cover = coverView
        if (cover != null) {
            val size = (cover.layoutParams?.width?.takeIf { it > 0 } ?: dp(52))
            val coverKey = "${track?.id}|${ArtworkBitmap.identity(state.artwork)}|$size"
            if (coverKey != lastCoverKey) {
                lastCoverKey = coverKey
                cover.setImageBitmap(MiniCoverArt.forState(state, size))
            }
        }
    }

    private fun handleDrag(event: MotionEvent): Boolean {
        val params = layoutParams ?: return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragDownX = event.rawX
                dragDownY = event.rawY
                dragParamX = params.x
                dragParamY = params.y
                return false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - dragDownX).toInt()
                val dy = (event.rawY - dragDownY).toInt()
                if (dx * dx + dy * dy < dp(4) * dp(4)) return false
                params.x = dragParamX + dx
                params.y = dragParamY + dy
                root?.let { windowManager.updateViewLayout(it, params) }
                return true
            }
        }
        return false
    }

    private fun openApp() {
        val intent = Intent(appContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        runCatching { appContext.startActivity(intent) }
    }

    private fun dp(value: Int): Int = (value * density + 0.5f).toInt()
}

package com.cctv.tv

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val BG = 0xFF10131A.toInt()
private const val BLUE = 0xFF1E88E5.toInt()
private const val RED = 0xFFD32F2F.toInt()
private val SPEEDS = listOf(0.25f, 0.5f, 1.0f, 2.0f, 4.0f, 8.0f)

private fun speedLabel(s: Float): String =
    if (s == s.toInt().toFloat()) "${s.toInt()}x" else "${s}x"

private fun overlayText(act: MainActivity, size: Float): TextView {
    val t = TextView(act)
    t.setTextColor(Color.WHITE)
    t.setTextSize(size)
    t.setBackgroundColor(0xAA000000.toInt())
    t.setPadding(act.dp(10), act.dp(6), act.dp(10), act.dp(6))
    return t
}

private fun redFocusBg(act: MainActivity): StateListDrawable {
    val r = act.dp(8).toFloat()
    val normal = GradientDrawable().apply {
        setColor(RED)
        cornerRadius = r
    }
    val focused = GradientDrawable().apply {
        setColor(0xFFFF5252.toInt())
        cornerRadius = r
        setStroke(act.dp(3), Color.WHITE)
    }
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), focused)
        addState(intArrayOf(), normal)
    }
}

/* ------------------------------------------------------------------ */
/* 0. CONNECTED HOME ("CP Plus Connected - Tap to View")               */
/* ------------------------------------------------------------------ */
class ConnectedScreen(
    private val act: MainActivity,
    private val cfg: Cfg
) : Screen {
    private val tapBtn = Button(act)
    override val view: View = build()

    private fun build(): View {
        val root = LinearLayout(act)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER
        root.setBackgroundColor(BG)
        root.setPadding(act.dp(32), act.dp(32), act.dp(32), act.dp(32))

        val status = TextView(act)
        status.text = "CP Plus Connected"
        status.setTextSize(34f)
        status.setTextColor(0xFF4CAF50.toInt())
        status.gravity = Gravity.CENTER
        root.addView(status)

        val sub = TextView(act)
        sub.text = "DVR: ${cfg.ip}  •  ${cfg.channels} Channels"
        sub.setTextSize(18f)
        sub.setTextColor(0xFFB0BEC5.toInt())
        sub.gravity = Gravity.CENTER
        val slp = LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = act.dp(8) }
        root.addView(sub, slp)

        tapBtn.text = "Tap to View"
        tapBtn.isAllCaps = false
        tapBtn.setTextColor(Color.WHITE)
        tapBtn.setTextSize(26f)
        tapBtn.setPadding(act.dp(40), act.dp(18), act.dp(40), act.dp(18))
        tapBtn.background = focusBg(act)
        tapBtn.setOnClickListener { act.showGrid(cfg, 0) }
        val blp = LinearLayout.LayoutParams(act.dp(340), WRAP).apply { topMargin = act.dp(32) }
        root.addView(tapBtn, blp)

        val editBtn = Button(act)
        editBtn.text = "Edit Login / Settings"
        editBtn.isAllCaps = false
        editBtn.setTextColor(Color.WHITE)
        editBtn.setTextSize(18f)
        editBtn.background = focusBg(act)
        editBtn.setOnClickListener { act.showLogin() }
        val elp = LinearLayout.LayoutParams(act.dp(340), WRAP).apply { topMargin = act.dp(16) }
        root.addView(editBtn, elp)

        return root
    }

    override fun onShown() {
        tapBtn.requestFocus()
    }
}

/* ------------------------------------------------------------------ */
/* 1. LOGIN                                                            */
/* ------------------------------------------------------------------ */
class LoginScreen(private val act: MainActivity) : Screen {
    private val cfg = Cfg.load(act)
    private val ipField = makeField("DVR IP address (example 192.168.31.179)", cfg.ip, InputType.TYPE_CLASS_TEXT)
    private val portField = makeField("RTSP port (default 554)", cfg.port, InputType.TYPE_CLASS_NUMBER)
    private val userField = makeField("Username", cfg.user, InputType.TYPE_CLASS_TEXT)
    private val passField = makeField(
        "Password", cfg.pass,
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
    )
    private val chField = makeField("Number of cameras", cfg.channels.toString(), InputType.TYPE_CLASS_NUMBER)
    private val error = TextView(act)

    override val view: View = build()

    private fun makeField(hintText: String, value: String, type: Int): EditText {
        val e = EditText(act)
        e.hint = hintText
        e.setHintTextColor(0xFF8A93A3.toInt())
        e.setTextColor(Color.WHITE)
        e.setTextSize(20f)
        e.inputType = type
        e.imeOptions = EditorInfo.IME_ACTION_NEXT
        e.setText(value)
        e.setPadding(act.dp(16), act.dp(12), act.dp(16), act.dp(12))
        e.background = focusBg(act)
        return e
    }

    private fun makeButton(label: String, onClick: () -> Unit): Button {
        val b = Button(act)
        b.text = label
        b.isAllCaps = false
        b.setTextColor(Color.WHITE)
        b.setTextSize(20f)
        b.background = focusBg(act)
        b.setOnClickListener { onClick() }
        return b
    }

    private fun build(): View {
        val col = LinearLayout(act)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.setPadding(act.dp(24), act.dp(20), act.dp(24), act.dp(20))

        val title = TextView(act)
        title.text = "CCTV Viewer Login"
        title.setTextSize(30f)
        title.setTextColor(Color.WHITE)
        col.addView(title)

        val fields = listOf(ipField, portField, userField, passField, chField)
        for (f in fields) {
            val lp = LinearLayout.LayoutParams(act.dp(560), WRAP)
            lp.topMargin = act.dp(8)
            col.addView(f, lp)
        }

        error.setTextColor(0xFFFF8A80.toInt())
        error.setTextSize(16f)
        col.addView(error)

        val row = LinearLayout(act)
        row.orientation = LinearLayout.HORIZONTAL
        val lp1 = LinearLayout.LayoutParams(act.dp(270), WRAP)
        lp1.rightMargin = act.dp(20)
        row.addView(makeButton("Save & Live View") { go(false) }, lp1)
        row.addView(makeButton("Playback Menu") { go(true) }, LinearLayout.LayoutParams(act.dp(270), WRAP))
        val rowLp = LinearLayout.LayoutParams(WRAP, WRAP)
        rowLp.topMargin = act.dp(12)
        col.addView(row, rowLp)

        val scroll = ScrollView(act)
        scroll.setBackgroundColor(BG)
        scroll.addView(col, FrameLayout.LayoutParams(MATCH, WRAP))
        return scroll
    }

    private fun go(playback: Boolean) {
        val ip = ipField.text.toString().trim()
        val port = portField.text.toString().trim()
        val user = userField.text.toString().trim()
        val pass = passField.text.toString()
        val ch = chField.text.toString().trim().toIntOrNull()
        if (ip.isEmpty() || port.toIntOrNull() == null || user.isEmpty() || ch == null || ch < 1 || ch > 32) {
            error.text = "Please fill IP, port, username and number of cameras."
            return
        }
        val c = Cfg(ip, port, user, pass, ch)
        c.save(act)
        if (playback) act.showPlaybackSetup(c) else act.showGrid(c, 0)
    }

    override fun onShown() {
        ipField.requestFocus()
    }
}

/* ------------------------------------------------------------------ */
/* 2. GRID (4 cameras per page, full 16:9 edge-to-edge TV fit)         */
/* ------------------------------------------------------------------ */
class GridScreen(
    private val act: MainActivity,
    private val cfg: Cfg,
    startSel: Int
) : Screen {
    private var sel = startSel.coerceIn(0, cfg.channels - 1)
    private var page = -1
    private val cells = ArrayList<StreamView>()
    private val frames = ArrayList<FrameLayout>()
    private val rows = listOf(LinearLayout(act), LinearLayout(act))
    private val handler = Handler(Looper.getMainLooper())
    private val hint = overlayText(act, 15f)

    override val view: View = build()

    private fun build(): View {
        val root = FrameLayout(act)
        root.setBackgroundColor(Color.BLACK)
        root.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS

        val grid = LinearLayout(act)
        grid.orientation = LinearLayout.VERTICAL
        for (r in rows) {
            r.orientation = LinearLayout.HORIZONTAL
            grid.addView(r, LinearLayout.LayoutParams(MATCH, 0, 1f))
        }
        root.addView(grid, MATCH, MATCH)

        hint.text = "Arrows: select   OK: full screen   1-9: jump   Back: home"
        root.addView(hint, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        handler.postDelayed({ hint.visibility = View.GONE }, 7000)
        return root
    }

    override fun onShown() {
        showPage(sel / 4)
    }

    private fun showPage(p: Int) {
        page = p
        for (c in cells) c.release()
        cells.clear()
        frames.clear()
        for (r in rows) r.removeAllViews()
        val pad = act.dp(2)
        for (i in 0 until 4) {
            val ch = p * 4 + i + 1
            val frame = FrameLayout(act)
            frame.setPadding(pad, pad, pad, pad)
            if (ch <= cfg.channels) {
                val sv = StreamView(act, "CH $ch", false, true)
                frame.addView(sv.root, MATCH, MATCH)
                val tag = overlayText(act, 16f)
                tag.text = "CH $ch"
                frame.addView(tag, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.START))
                cells.add(sv)
                sv.start(cfg.live(ch, true))
            }
            frames.add(frame)
            rows[i / 2].addView(frame, LinearLayout.LayoutParams(0, MATCH, 1f))
        }
        updateHighlight()
    }

    private fun updateHighlight() {
        for (i in frames.indices) {
            frames[i].setBackgroundColor(if (i == sel % 4) BLUE else Color.BLACK)
        }
    }

    private fun move(newSel: Int) {
        sel = newSel
        if (sel / 4 != page) showPage(sel / 4) else updateHighlight()
    }

    override fun onKey(code: Int): Boolean {
        val n = cfg.channels
        if (code == KeyEvent.KEYCODE_DPAD_RIGHT) {
            move((sel + 1) % n)
        } else if (code == KeyEvent.KEYCODE_DPAD_LEFT) {
            move((sel + n - 1) % n)
        } else if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (sel % 4 < 2 && sel + 2 < n) move(sel + 2)
        } else if (code == KeyEvent.KEYCODE_DPAD_UP) {
            if (sel % 4 >= 2) move(sel - 2)
        } else if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER ||
            code == KeyEvent.KEYCODE_NUMPAD_ENTER
        ) {
            act.showFull(cfg, sel + 1)
        } else if (code >= KeyEvent.KEYCODE_1 && code <= KeyEvent.KEYCODE_9) {
            val c = code - KeyEvent.KEYCODE_0
            if (c <= n) act.showFull(cfg, c)
        } else {
            return false
        }
        return true
    }

    override fun onBack(): Boolean {
        act.showConnected(cfg)
        return true
    }

    override fun onStopped() {
        for (c in cells) c.stop()
    }

    override fun onStarted() {
        for (c in cells) c.restart()
    }

    override fun release() {
        handler.removeCallbacksAndMessages(null)
        for (c in cells) c.release()
    }
}

/* ------------------------------------------------------------------ */
/* 3. FULL SCREEN LIVE (with bottom RED Playback button + Speed)       */
/* ------------------------------------------------------------------ */
class FullScreen(
    private val act: MainActivity,
    private val cfg: Cfg,
    private var ch: Int
) : Screen {
    private var hd = true
    private var speedIdx = 2 // 1.0x
    private val stream = StreamView(act, "CH $ch", true, true)
    private val info = overlayText(act, 18f)
    private val bottomBar = LinearLayout(act)
    private val playbackBtn = Button(act)
    private val speedBtn = Button(act)
    private val handler = Handler(Looper.getMainLooper())
    private val hide = Runnable {
        info.visibility = View.GONE
        bottomBar.visibility = View.GONE
    }

    override val view: View = build()

    private fun build(): View {
        val root = FrameLayout(act)
        root.setBackgroundColor(Color.BLACK)
        root.addView(stream.root, MATCH, MATCH)
        root.addView(info, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.START))

        bottomBar.orientation = LinearLayout.HORIZONTAL
        bottomBar.gravity = Gravity.CENTER
        bottomBar.setPadding(act.dp(16), act.dp(12), act.dp(16), act.dp(20))

        playbackBtn.text = "Playback"
        playbackBtn.isAllCaps = false
        playbackBtn.setTextColor(Color.WHITE)
        playbackBtn.setTextSize(20f)
        playbackBtn.setPadding(act.dp(32), act.dp(12), act.dp(32), act.dp(12))
        playbackBtn.setOnClickListener {
            act.showPlaybackSetup(cfg)
        }

        speedBtn.text = "Speed: ${speedLabel(SPEEDS[speedIdx])}"
        speedBtn.isAllCaps = false
        speedBtn.setTextColor(Color.WHITE)
        speedBtn.setTextSize(18f)
        speedBtn.setPadding(act.dp(24), act.dp(12), act.dp(24), act.dp(12))
        speedBtn.background = focusBg(act)
        speedBtn.setOnClickListener { cycleSpeed() }

        val pLp = LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = act.dp(18) }
        bottomBar.addView(playbackBtn, pLp)
        bottomBar.addView(speedBtn, LinearLayout.LayoutParams(WRAP, WRAP))

        root.addView(bottomBar, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        return root
    }

    private fun cycleSpeed() {
        speedIdx = (speedIdx + 1) % SPEEDS.size
        val s = SPEEDS[speedIdx]
        stream.setSpeed(s)
        speedBtn.text = "Speed: ${speedLabel(s)}"
        showOverlay()
    }

    private fun showOverlay() {
        info.text = "CH $ch   ${if (hd) "HD" else "SD"}   ${speedLabel(SPEEDS[speedIdx])}\n" +
            "Left/Right: camera   Up/Down: HD/SD   Back: grid"
        info.visibility = View.VISIBLE
        bottomBar.visibility = View.VISIBLE
        handler.removeCallbacks(hide)
        handler.postDelayed(hide, 6000)
    }

    override fun onShown() {
        load()
        playbackBtn.requestFocus()
    }

    private fun load() {
        stream.label = "CH $ch"
        stream.setSpeed(SPEEDS[speedIdx])
        stream.start(cfg.live(ch, !hd))
        showOverlay()
    }

    override fun onKey(code: Int): Boolean {
        val n = cfg.channels
        if (code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN) {
            hd = !hd
            load()
            return true
        } else if (code == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD) {
            cycleSpeed()
            return true
        } else if (code >= KeyEvent.KEYCODE_1 && code <= KeyEvent.KEYCODE_9) {
            val c = code - KeyEvent.KEYCODE_0
            if (c <= n) {
                ch = c
                load()
                return true
            }
        } else if (code == KeyEvent.KEYCODE_DPAD_LEFT && bottomBar.visibility != View.VISIBLE) {
            ch = if (ch <= 1) n else ch - 1
            load()
            return true
        } else if (code == KeyEvent.KEYCODE_DPAD_RIGHT && bottomBar.visibility != View.VISIBLE) {
            ch = if (ch >= n) 1 else ch + 1
            load()
            return true
        } else if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) {
            if (bottomBar.visibility != View.VISIBLE) {
                showOverlay()
                playbackBtn.requestFocus()
                return true
            }
        }
        return false
    }

    override fun onBack(): Boolean {
        act.showGrid(cfg, ch - 1)
        return true
    }

    override fun onStopped() {
        stream.stop()
    }

    override fun onStarted() {
        stream.restart()
    }

    override fun release() {
        handler.removeCallbacksAndMessages(null)
        stream.release()
    }
}

/* ------------------------------------------------------------------ */
/* 4. PLAYBACK MENU (optional advanced picker)                         */
/* ------------------------------------------------------------------ */
class PlaybackSetupScreen(
    private val act: MainActivity,
    private val cfg: Cfg
) : Screen {
    private val nowCal = Calendar.getInstance()
    private val chRow = ValueRow(act, "Camera", 1, cfg.channels, 1, 1, true) { "CH $it" }
    private val dayRow = ValueRow(act, "Date", -30, 0, 1, 0, false) { dayLabel(it) }
    private val hourRow = ValueRow(
        act, "Hour", 0, 23, 1, Math.max(0, nowCal.get(Calendar.HOUR_OF_DAY) - 1), true
    ) { String.format(Locale.US, "%02d", it) }
    private val minRow = ValueRow(act, "Minute", 0, 55, 5, 0, true) { String.format(Locale.US, "%02d", it) }
    private val msg = TextView(act)

    override val view: View = build()

    private fun dayLabel(offset: Int): String {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, offset)
        val s = SimpleDateFormat("EEE dd MMM yyyy", Locale.getDefault()).format(c.time)
        return if (offset == 0) "Today ($s)" else s
    }

    private fun build(): View {
        val col = LinearLayout(act)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.setPadding(act.dp(24), act.dp(20), act.dp(24), act.dp(20))

        val title = TextView(act)
        title.text = "Playback"
        title.setTextSize(30f)
        title.setTextColor(Color.WHITE)
        col.addView(title)

        val sub = TextView(act)
        sub.text = "Up/Down: move   Left/Right: change value"
        sub.setTextSize(16f)
        sub.setTextColor(0xFF8A93A3.toInt())
        col.addView(sub)

        for (r in listOf(chRow, dayRow, hourRow, minRow)) {
            val lp = LinearLayout.LayoutParams(act.dp(560), WRAP)
            lp.topMargin = act.dp(10)
            col.addView(r, lp)
        }

        val play = Button(act)
        play.text = "Play"
        play.isAllCaps = false
        play.setTextColor(Color.WHITE)
        play.setTextSize(22f)
        play.background = focusBg(act)
        play.setOnClickListener { play() }
        val plp = LinearLayout.LayoutParams(act.dp(560), WRAP)
        plp.topMargin = act.dp(14)
        col.addView(play, plp)

        msg.setTextColor(0xFFFF8A80.toInt())
        msg.setTextSize(16f)
        col.addView(msg)

        val scroll = ScrollView(act)
        scroll.setBackgroundColor(BG)
        scroll.addView(col, FrameLayout.LayoutParams(MATCH, WRAP))
        return scroll
    }

    private fun play() {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, dayRow.value)
        c.set(Calendar.HOUR_OF_DAY, hourRow.value)
        c.set(Calendar.MINUTE, minRow.value)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis > System.currentTimeMillis() - 10000L) {
            msg.text = "Please choose a time in the past."
            return
        }
        act.showPlayback(cfg, chRow.value, c.timeInMillis)
    }

    override fun onShown() {
        chRow.requestFocus()
    }
    override fun onBack(): Boolean {
        act.showConnected(cfg)
        return true
    }
}

/* ------------------------------------------------------------------ */
/* 5. PLAYBACK PLAYER (with Speed 0.25x-8x + quick jump)               */
/* ------------------------------------------------------------------ */
class PlaybackScreen(
    private val act: MainActivity,
    private val cfg: Cfg,
    private val ch: Int,
    startMs: Long
) : Screen {
    private var baseMs = startMs
    private var savedMs = startMs
    private var speedIdx = 2 // 1.0x
    private val stream = StreamView(act, "Playback CH $ch", true, false)
    private val info = overlayText(act, 18f)
    private val bottomBox = LinearLayout(act)
    private val seekBar = android.widget.SeekBar(act)
    private val timeText = TextView(act)
    private val controlsRow = LinearLayout(act)
    private val rwBtn = Button(act)
    private val playPauseBtn = Button(act)
    private val ffBtn = Button(act)
    private val speedBtn = Button(act)
    private val liveBtn = Button(act)
    private val handler = Handler(Looper.getMainLooper())
    private var isScrubbing = false

    private val tick = object : Runnable {
        override fun run() {
            refreshInfo()
            handler.postDelayed(this, 1000)
        }
    }

    override val view: View = build()

    private fun dayStartMs(ms: Long): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = ms
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private fun makeCtrl(label: String, bg: android.graphics.drawable.Drawable, onClick: () -> Unit): Button {
        val b = Button(act)
        b.text = label
        b.isAllCaps = false
        b.setTextColor(Color.WHITE)
        b.setTextSize(16f)
        b.setPadding(act.dp(18), act.dp(8), act.dp(18), act.dp(8))
        b.background = bg
        b.setOnClickListener { onClick() }
        return b
    }

    private fun build(): View {
        val root = FrameLayout(act)
        root.setBackgroundColor(Color.BLACK)
        root.addView(stream.root, MATCH, MATCH)
        root.addView(info, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.START))

        bottomBox.orientation = LinearLayout.VERTICAL
        bottomBox.setBackgroundColor(0xBB000000.toInt())
        bottomBox.setPadding(act.dp(24), act.dp(10), act.dp(24), act.dp(16))

        // YouTube-style timeline (0 to 1440 minutes = full 24h day)
        val barRow = LinearLayout(act)
        barRow.orientation = LinearLayout.HORIZONTAL
        barRow.gravity = Gravity.CENTER_VERTICAL

        timeText.setTextColor(Color.WHITE)
        timeText.setTextSize(15f)
        timeText.setPadding(0, 0, act.dp(12), 0)
        barRow.addView(timeText)

        seekBar.max = 1440
        seekBar.progressDrawable?.setTint(RED)
        seekBar.thumb?.setTint(RED)
        seekBar.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val target = dayStartMs(currentMs()) + progress * 60000L
                    timeText.text = SimpleDateFormat("HH:mm", Locale.US).format(Date(target))
                }
            }
            override fun onStartTrackingTouch(sb: android.widget.SeekBar?) {
                isScrubbing = true
            }
            override fun onStopTrackingTouch(sb: android.widget.SeekBar?) {
                isScrubbing = false
                val target = dayStartMs(currentMs()) + (sb?.progress ?: 0) * 60000L
                begin(target)
            }
        })
        barRow.addView(seekBar, LinearLayout.LayoutParams(0, WRAP, 1f))
        bottomBox.addView(barRow, LinearLayout.LayoutParams(MATCH, WRAP))

        // Controls row
        controlsRow.orientation = LinearLayout.HORIZONTAL
        controlsRow.gravity = Gravity.CENTER
        controlsRow.setPadding(0, act.dp(8), 0, 0)

        rwBtn.text = "<< -10s"
        rwBtn.isAllCaps = false
        rwBtn.setTextColor(Color.WHITE)
        rwBtn.setTextSize(16f)
        rwBtn.setPadding(act.dp(18), act.dp(8), act.dp(18), act.dp(8))
        rwBtn.background = focusBg(act)
        rwBtn.setOnClickListener { jump(-10000L) }

        playPauseBtn.text = "Pause"
        playPauseBtn.isAllCaps = false
        playPauseBtn.setTextColor(Color.WHITE)
        playPauseBtn.setTextSize(16f)
        playPauseBtn.setPadding(act.dp(18), act.dp(8), act.dp(18), act.dp(8))
        playPauseBtn.background = focusBg(act)
        playPauseBtn.setOnClickListener {
            stream.togglePause()
            refreshInfo()
        }

        ffBtn.text = "+10s >>"
        ffBtn.isAllCaps = false
        ffBtn.setTextColor(Color.WHITE)
        ffBtn.setTextSize(16f)
        ffBtn.setPadding(act.dp(18), act.dp(8), act.dp(18), act.dp(8))
        ffBtn.background = focusBg(act)
        ffBtn.setOnClickListener { jump(10000L) }

        speedBtn.text = "Speed: ${speedLabel(SPEEDS[speedIdx])}"
        speedBtn.isAllCaps = false
        speedBtn.setTextColor(Color.WHITE)
        speedBtn.setTextSize(16f)
        speedBtn.setPadding(act.dp(18), act.dp(8), act.dp(18), act.dp(8))
        speedBtn.background = focusBg(act)
        speedBtn.setOnClickListener { cycleSpeed() }

        liveBtn.text = "Back to Live"
        liveBtn.isAllCaps = false
        liveBtn.setTextColor(Color.WHITE)
        liveBtn.setTextSize(16f)
        liveBtn.setPadding(act.dp(18), act.dp(8), act.dp(18), act.dp(8))
        liveBtn.background = redFocusBg(act)
        liveBtn.setOnClickListener { act.showFull(cfg, ch) }

        val gap = LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = act.dp(10) }
        controlsRow.addView(rwBtn, gap)
        controlsRow.addView(playPauseBtn, gap)
        controlsRow.addView(ffBtn, gap)
        controlsRow.addView(speedBtn, gap)
        controlsRow.addView(liveBtn, LinearLayout.LayoutParams(WRAP, WRAP))

        bottomBox.addView(controlsRow, LinearLayout.LayoutParams(MATCH, WRAP))
        root.addView(bottomBox, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
        return root
    }

    private fun cycleSpeed() {
        speedIdx = (speedIdx + 1) % SPEEDS.size
        val s = SPEEDS[speedIdx]
        stream.setSpeed(s)
        speedBtn.text = "Speed: ${speedLabel(s)}"
        refreshInfo()
    }

    private fun currentMs(): Long = baseMs + stream.positionMs()

    private fun begin(fromMs: Long) {
        val now = System.currentTimeMillis()
        val from = Math.min(fromMs, now - 10000L)
        baseMs = from
        val end = Math.min(from + 4 * 3600000L, now)
        stream.setSpeed(SPEEDS[speedIdx])
        stream.start(cfg.playback(ch, from, end))
        refreshInfo()
    }

    private fun jump(deltaMs: Long) {
        begin(currentMs() + deltaMs)
    }

    private fun refreshInfo() {
        val ms = currentMs()
        val t = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(ms))
        playPauseBtn.text = if (stream.isPaused()) "Play" else "Pause"
        info.text = "PLAYBACK CH $ch   $t   ${speedLabel(SPEEDS[speedIdx])}" +
            (if (stream.isPaused()) "   [PAUSED]" else "")
        if (!isScrubbing) {
            timeText.text = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(ms))
            val mins = ((ms - dayStartMs(ms)) / 60000L).toInt().coerceIn(0, 1440)
            seekBar.progress = mins
        }
    }

    override fun onShown() {
        begin(baseMs)
        handler.postDelayed(tick, 1000)
        seekBar.requestFocus()
    }

    override fun onKey(code: Int): Boolean {
        if (code == KeyEvent.KEYCODE_DPAD_RIGHT && !seekBar.isFocused) {
            jump(10000L)
            return true
        } else if (code == KeyEvent.KEYCODE_DPAD_LEFT && !seekBar.isFocused) {
            jump(-10000L)
            return true
        } else if (code == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD) {
            cycleSpeed()
            return true
        } else if (code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
            stream.togglePause()
            refreshInfo()
            return true
        }
        return false
    }

    override fun onBack(): Boolean {
        act.showFull(cfg, ch)
        return true
    }

    override fun onStopped() {
        savedMs = currentMs()
        stream.stop()
    }

    override fun onStarted() {
        begin(savedMs)
    }

    override fun release() {
        handler.removeCallbacksAndMessages(null)
        stream.release()
    }
}

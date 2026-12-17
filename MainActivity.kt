package com.cctv.tv

import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager

interface Screen {
    val view: View
    fun onShown() {}
    fun onKey(code: Int): Boolean = false
    fun onBack(): Boolean = false
    fun onStopped() {}
    fun onStarted() {}
    fun release() {}
}

class MainActivity : Activity() {
    private var screen: Screen? = null
    private var stopped = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val saved = Cfg.load(this)
        if (saved.ip.isNotEmpty() && saved.user.isNotEmpty()) {
            showConnected(saved)
        } else {
            showLogin()
        }
    }

    private fun show(s: Screen) {
        screen?.release()
        screen = s
        setContentView(s.view)
        s.onShown()
    }

    fun showConnected(cfg: Cfg) = show(ConnectedScreen(this, cfg))
    fun showLogin() = show(LoginScreen(this))
    fun showGrid(cfg: Cfg, sel: Int) = show(GridScreen(this, cfg, sel))
    fun showFull(cfg: Cfg, ch: Int) = show(FullScreen(this, cfg, ch))
    fun showPlaybackSetup(cfg: Cfg, initialCh: Int = 1) = show(PlaybackSetupScreen(this, cfg, initialCh))
    fun showPlayback(cfg: Cfg, ch: Int, startMs: Long) = show(PlaybackScreen(this, cfg, ch, startMs))

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (screen?.onKey(keyCode) == true) return true
        return super.onKeyDown(keyCode, event)
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (screen?.onBack() == true) return
        super.onBackPressed()
    }

    override fun onStop() {
        super.onStop()
        stopped = true
        screen?.onStopped()
    }

    override fun onStart() {
        super.onStart()
        if (stopped) {
            stopped = false
            screen?.onStarted()
        }
    }

    override fun onDestroy() {
        screen?.release()
        super.onDestroy()
    }
}

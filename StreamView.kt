package com.cctv.tv

import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

/** One video picture: a player + a small status text. Reconnects by itself on errors. */
class StreamView(
    private val ctx: Context,
    var label: String,
    private val audio: Boolean,
    private val autoRetry: Boolean
) {
    val root = FrameLayout(ctx)
    private val playerView = PlayerView(ctx)
    private val status = TextView(ctx)
    private val handler = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var url: String? = null
    private var released = false
    private var speed = 1.0f
    private val retry = Runnable { restart() }

    init {
        root.setBackgroundColor(Color.BLACK)
        playerView.setUseController(false)
        playerView.setFocusable(false)
        playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
        root.addView(playerView, MATCH, MATCH)
        status.setTextColor(Color.WHITE)
        status.setTextSize(14f)
        status.setBackgroundColor(0x99000000.toInt())
        status.setPadding(ctx.dp(8), ctx.dp(4), ctx.dp(8), ctx.dp(4))
        status.setGravity(Gravity.CENTER)
        root.addView(status, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER))
    }

    private fun setStatus(t: String?) {
        if (t == null) {
            status.visibility = View.GONE
        } else {
            status.text = t
            status.visibility = View.VISIBLE
        }
    }

    fun start(newUrl: String) {
        if (released) return
        url = newUrl
        handler.removeCallbacks(retry)
        stopPlayer()
        setStatus("Connecting $label ...")

        val p = ExoPlayer.Builder(ctx).build()
        if (!audio) {
            p.setTrackSelectionParameters(
                p.getTrackSelectionParameters().buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                    .build()
            )
        }
        p.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    setStatus(null)
                    p.setPlaybackParameters(PlaybackParameters(speed))
                } else if (state == Player.STATE_BUFFERING) {
                    setStatus("Loading $label ...")
                } else if (state == Player.STATE_ENDED) {
                    setStatus("End of stream")
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (autoRetry && !released) {
                    setStatus("$label: ${error.errorCodeName} - retrying")
                    handler.postDelayed(retry, 4000)
                } else {
                    setStatus("$label: ${error.errorCodeName}")
                }
            }
        })

        val source = RtspMediaSource.Factory()
            .setForceUseRtpTcp(true)
            .setTimeoutMs(15000)
            .createMediaSource(MediaItem.fromUri(newUrl))
        p.setMediaSource(source)
        p.setPlaybackParameters(PlaybackParameters(speed))
        p.setPlayWhenReady(true)
        p.prepare()
        playerView.setPlayer(p)
        player = p
    }

    fun setSpeed(newSpeed: Float) {
        speed = newSpeed
        player?.setPlaybackParameters(PlaybackParameters(speed))
    }

    fun getSpeed(): Float = speed

    fun restart() {
        val u = url
        if (u != null) start(u)
    }

    fun togglePause() {
        val p = player ?: return
        p.setPlayWhenReady(!p.playWhenReady)
    }

    fun isPaused(): Boolean {
        val p = player ?: return false
        return !p.playWhenReady
    }

    fun positionMs(): Long {
        val p = player ?: return 0L
        return p.currentPosition
    }

    fun stop() {
        handler.removeCallbacks(retry)
        stopPlayer()
    }

    fun release() {
        released = true
        handler.removeCallbacksAndMessages(null)
        stopPlayer()
    }

    private fun stopPlayer() {
        playerView.setPlayer(null)
        player?.release()
        player = null
    }
}

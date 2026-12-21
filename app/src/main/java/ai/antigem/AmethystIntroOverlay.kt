package ai.antigem

import android.app.Activity
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/**
 * Full-screen 3D AMETHYST intro video splash overlay.
 * Plays R.raw.intro once per cold launch with smart portrait framing, glowing progress bar,
 * tap-to-skip pill, and guaranteed cleanup.
 */
object AmethystIntroOverlay {

    private var shownInProcess = false

    fun attach(activity: ComponentActivity) {
        if (shownInProcess) return
        shownInProcess = true

        val content = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val density = activity.resources.displayMetrics.density
        fun dp(v: Float): Int = (v * density + 0.5f).toInt()

        val root = FrameLayout(activity).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#07050F"))
            isClickable = true
            isFocusable = true
            elevation = dp(32f).toFloat()
        }

        val textureView = TextureView(activity).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        root.addView(textureView)

        val skipBtn = TextView(activity).apply {
            text = "SKIP \u25B8"
            setTextColor(Color.parseColor("#F5F3FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(dp(16f), dp(8f), dp(16f), dp(8f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20f).toFloat()
                setColor(Color.parseColor("#8C120B24"))
                setStroke(dp(1f), Color.parseColor("#70A855F7"))
            }
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            ).apply {
                topMargin = dp(44f)
                marginEnd = dp(18f)
            }
        }
        root.addView(skipBtn)

        val progressTrack = FrameLayout(activity).apply {
            setBackgroundColor(Color.parseColor("#2AFFFFFF"))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(3f),
                Gravity.BOTTOM
            )
        }
        val progressFill = View(activity).apply {
            setBackgroundColor(Color.parseColor("#A855F7"))
            layoutParams = FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        progressTrack.addView(progressFill)
        root.addView(progressTrack)

        val handler = Handler(Looper.getMainLooper())
        var mediaPlayer: MediaPlayer? = null
        var dismissed = false

        val progressRunnable = object : Runnable {
            override fun run() {
                if (dismissed) return
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        val dur = mp.duration
                        val pos = mp.currentPosition
                        if (dur > 0 && progressTrack.width > 0) {
                            val frac = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                            val lp = progressFill.layoutParams
                            lp.width = (progressTrack.width * frac).toInt()
                            progressFill.layoutParams = lp
                        }
                    } catch (_: Exception) {
                    }
                }
                handler.postDelayed(this, 33L)
            }
        }

        fun releasePlayer() {
            handler.removeCallbacksAndMessages(null)
            try {
                mediaPlayer?.setOnCompletionListener(null)
                mediaPlayer?.setOnErrorListener(null)
                mediaPlayer?.stop()
            } catch (_: Exception) {
            }
            try {
                mediaPlayer?.release()
            } catch (_: Exception) {
            }
            mediaPlayer = null
        }

        fun dismiss(animate: Boolean) {
            if (dismissed) return
            dismissed = true
            releasePlayer()
            if (animate) {
                root.animate()
                    .alpha(0f)
                    .setDuration(360L)
                    .withEndAction {
                        try {
                            (root.parent as? ViewGroup)?.removeView(root)
                        } catch (_: Exception) {
                        }
                    }
                    .start()
            } else {
                try {
                    (root.parent as? ViewGroup)?.removeView(root)
                } catch (_: Exception) {
                }
            }
        }

        skipBtn.setOnClickListener { dismiss(true) }

        fun applyVideoTransform(viewW: Int, viewH: Int, vidW: Int, vidH: Int) {
            if (viewW <= 0 || viewH <= 0 || vidW <= 0 || vidH <= 0) return
            val viewRatio = viewW.toFloat() / viewH.toFloat()
            val vidRatio = vidW.toFloat() / vidH.toFloat()
            val scaleX: Float
            val scaleY: Float
            if (viewRatio < vidRatio) {
                // Portrait phone playing 16:9 video: smart 1.24x fit so AMETHYST title stays unclipped
                val fitScaleY = viewRatio / vidRatio
                val zoom = 1.24f
                scaleX = zoom
                scaleY = fitScaleY * zoom
            } else {
                // Landscape / tablet: full cover
                scaleX = 1f
                scaleY = viewRatio / vidRatio
            }
            val matrix = Matrix()
            matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
            textureView.setTransform(matrix)
        }

        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                if (dismissed) return
                try {
                    val afd = activity.resources.openRawResourceFd(R.raw.intro)
                    val mp = MediaPlayer()
                    mediaPlayer = mp
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    mp.setSurface(Surface(st))
                    mp.setOnVideoSizeChangedListener { _, vw, vh ->
                        applyVideoTransform(textureView.width, textureView.height, vw, vh)
                    }
                    mp.setOnPreparedListener { player ->
                        if (dismissed) {
                            releasePlayer()
                            return@setOnPreparedListener
                        }
                        applyVideoTransform(textureView.width, textureView.height, player.videoWidth, player.videoHeight)
                        player.start()
                        handler.post(progressRunnable)
                    }
                    mp.setOnCompletionListener { dismiss(true) }
                    mp.setOnErrorListener { _, _, _ ->
                        dismiss(true)
                        true
                    }
                    mp.prepareAsync()
                } catch (_: Exception) {
                    dismiss(false)
                }
            }

            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                val mp = mediaPlayer ?: return
                try {
                    applyVideoTransform(width, height, mp.videoWidth, mp.videoHeight)
                } catch (_: Exception) {
                }
            }

            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                releasePlayer()
                return true
            }

            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
        }

        activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                dismiss(false)
            }
        })

        // Guaranteed safety timeout so app never gets stuck
        handler.postDelayed({ dismiss(true) }, 11_500L)

        content.addView(root)
    }
}

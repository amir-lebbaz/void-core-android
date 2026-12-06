package com.unexus.voidcore

import android.app.Activity
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import com.unexus.voidcore.game.BastionView
import com.unexus.voidcore.game.GameView

class MainActivity : Activity() {

    private lateinit var gameView: GameView
    private var bastionView: BastionView? = null
    private var isBastionActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("VoidCoreCrash", "Uncaught exception on thread ${thread.name}", throwable)
            if (thread.name != "main") {
                return@setDefaultUncaughtExceptionHandler
            }
            prevHandler?.uncaughtException(thread, throwable)
        }

        volumeControlStream = AudioManager.STREAM_MUSIC
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL

        gameView = GameView(this)
        gameView.onLaunchBastion = { launchBastionMode() }
        setContentView(gameView)

        applyImmersiveFullscreen()
        applyEdgeGestureExclusion()
    }

    private fun applyEdgeGestureExclusion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.post {
                val w = window.decorView.width
                val h = window.decorView.height
                if (w > 0 && h > 0) {
                    val edgeW = (32f * resources.displayMetrics.density).toInt()
                    val rects = listOf(
                        android.graphics.Rect(0, h / 4, edgeW, h * 3 / 4),
                        android.graphics.Rect(w - edgeW, h / 4, w, h * 3 / 4)
                    )
                    window.decorView.systemGestureExclusionRects = rects
                }
            }
        }
    }

    private fun launchBastionMode() {
        isBastionActive = true
        gameView.onHostPause()
        val bv = BastionView(this, gameView.sharedUpgrades, gameView.sharedAudio) {
            exitBastionMode()
        }
        bastionView = bv
        setContentView(bv)
        bv.startLoop()
        applyImmersiveFullscreen()
    }

    private fun exitBastionMode() {
        isBastionActive = false
        bastionView?.destroyView()
        bastionView = null
        setContentView(gameView)
        gameView.onHostResume()
        applyImmersiveFullscreen()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveFullscreen()
        }
    }

    override fun onResume() {
        super.onResume()
        if (isBastionActive) bastionView?.startLoop() else gameView.onHostResume()
    }

    override fun onPause() {
        if (isBastionActive) bastionView?.stopLoop() else gameView.onHostPause()
        super.onPause()
    }

    override fun onDestroy() {
        bastionView?.destroyView()
        gameView.onHostDestroy()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isBastionActive) {
            exitBastionMode()
            return
        }
        if (!gameView.handleBackPress()) {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    private fun applyImmersiveFullscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                )
        }
    }
}

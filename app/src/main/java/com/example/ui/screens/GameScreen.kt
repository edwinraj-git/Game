package com.example.ui.screens

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.engine.GameViewModel
import com.example.game.engine.UrbanRenderer
import com.example.ui.components.HudOverlay

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onExitToMenu: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snap by viewModel.hudSnapshot.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val victorySummary by viewModel.lastVictoryResult.collectAsStateWithLifecycle()

    val glSurfaceView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setRenderer(UrbanRenderer(viewModel.simulation))
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.simulation.setPaused(true)
                    glSurfaceView.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceView.onPause()
        }
    }

    BackHandler {
        if (snap.isVictory || snap.isDefeat) {
            onExitToMenu()
        } else {
            viewModel.simulation.setPaused(!snap.isPaused)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { glSurfaceView },
            modifier = Modifier.fillMaxSize()
        )

        HudOverlay(
            snap = snap,
            settings = settings,
            minimapBlocks = viewModel.worldMap.minimapBlocks,
            simulation = viewModel.simulation,
            victorySummary = victorySummary,
            onUpdateSettings = { viewModel.updateSettings(it) },
            onRestartLevel = { viewModel.startMission(snap.level) },
            onNextLevel = { nextLvl -> viewModel.startMission(nextLvl) },
            onExitToMenu = onExitToMenu
        )
    }
}

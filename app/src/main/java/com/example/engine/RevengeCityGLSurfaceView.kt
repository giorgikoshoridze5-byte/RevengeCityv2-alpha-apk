package com.example.engine

import android.content.Context
import android.opengl.GLSurfaceView
import com.example.model.GraphicsQuality

class RevengeCityGLSurfaceView(
    context: Context,
    simulation: CitySimulation,
    onCutsceneTick: (Float) -> Unit,
    onHudFrameTick: (Int) -> Unit
) : GLSurfaceView(context) {

    private var baseWidth = 0
    private var baseHeight = 0
    private var appliedScale = 1f

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        preserveEGLContextOnPause = true
        setRenderer(CityRenderer(simulation, onCutsceneTick, onHudFrameTick))
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0 && baseWidth == 0) {
            baseWidth = w
            baseHeight = h
        }
    }

    fun applyQualityScale(quality: GraphicsQuality) {
        if (baseWidth <= 0 || baseHeight <= 0) return
        if (quality.renderScale == appliedScale) return
        appliedScale = quality.renderScale
        val scaledW = (baseWidth * appliedScale).toInt().coerceAtLeast(480)
        val scaledH = (baseHeight * appliedScale).toInt().coerceAtLeast(270)
        post {
            holder.setFixedSize(scaledW, scaledH)
        }
    }
}

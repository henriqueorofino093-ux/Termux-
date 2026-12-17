package com.remote.android00

import android.graphics.RectF

object AimState {
    @Volatile var hasTarget: Boolean = false
    @Volatile var targetX: Float = 0f
    @Volatile var targetY: Float = 0f
    @Volatile var boxes: List<RectF> = emptyList()
    @Volatile var lastUpdate: Long = 0L
}

package com.nowandthen.data.model

import android.graphics.RectF

data class DrawnRect(
    val rect: RectF,
    val id: Long = System.nanoTime()
)

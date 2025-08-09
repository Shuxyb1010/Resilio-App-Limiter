package com.solance.resilio.ui.utils

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.palette.graphics.Palette

fun Drawable.toBitmapCompat(): Bitmap {
    if (this is BitmapDrawable) {
        return this.bitmap
    }
    val bitmap = Bitmap.createBitmap(
        intrinsicWidth.takeIf { it > 0 } ?: 1,
        intrinsicHeight.takeIf { it > 0 } ?: 1,
        Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap
}

fun Bitmap.extractDominantColor(): Int {
    return Palette.from(this).generate().getDominantColor(0xFFFFFFFF.toInt())
}

fun isColorDark(color: Int): Boolean {
    val r = (color shr 16) and 0xFF
    val g = (color shr 8) and 0xFF
    val b = color and 0xFF
    // Standard luminance formula
    val luminance = 0.299 * r + 0.587 * g + 0.114 * b
    return luminance < 186 // threshold for dark color
} 

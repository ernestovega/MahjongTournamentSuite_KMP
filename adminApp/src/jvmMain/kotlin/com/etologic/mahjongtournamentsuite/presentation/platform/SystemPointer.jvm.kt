package com.etologic.mahjongtournamentsuite.presentation.platform

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import java.awt.GraphicsEnvironment
import java.awt.Point
import java.awt.Toolkit
import java.awt.image.BufferedImage

/** A cursor with no pixels, or null where there is no screen (the tests). */
private val blankPointer: PointerIcon? by lazy {
    if (GraphicsEnvironment.isHeadless()) return@lazy null
    runCatching {
        val image = BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB)
        PointerIcon(Toolkit.getDefaultToolkit().createCustomCursor(image, Point(0, 0), "mts-blank"))
    }.getOrNull()
}

actual fun Modifier.hideSystemPointer(hidden: Boolean): Modifier {
    val icon = blankPointer
    return if (hidden && icon != null) pointerHoverIcon(icon) else this
}

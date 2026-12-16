package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.semantics.Role
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsRippleConfiguration
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The click of a card face (a tile, a table) whose hover and press light up exactly the face, not one pixel more.
 *
 * Put it in the modifier of the card, before its background. The Material ripple of `Card(onClick)` is clipped by the
 * layer of the card, whose antialiased edge reaches about a pixel further than the antialiased face, so the tile looked
 * like it grew by a pixel under the mouse (Ernesto, 2026-12-16). This layer is drawn with the same outline as the face,
 * so both edges match. It uses the hover and press strengths of [MtsRippleConfiguration], in [color] (the content color
 * of the card, like the ripple).
 */
fun Modifier.faceClickable(
    shape: Shape,
    color: Color,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit,
): Modifier = clickable(
    interactionSource = interactionSource,
    indication = FaceIndication(shape, color),
    enabled = enabled,
    role = Role.Button,
    onClick = onClick,
)

private class FaceIndication(private val shape: Shape, private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = FaceIndicationNode(interactionSource, shape, color)

    override fun equals(other: Any?): Boolean = other is FaceIndication && other.shape == shape && other.color == color

    override fun hashCode(): Int = 31 * shape.hashCode() + color.hashCode()
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private class FaceIndicationNode(
    private val interactionSource: InteractionSource,
    private val shape: Shape,
    private val color: Color,
) : Modifier.Node(),
    DrawModifierNode {
    private val alpha = Animatable(0f)
    private var animation: Job? = null

    override fun onAttach() {
        coroutineScope.launch {
            val hovers = mutableSetOf<HoverInteraction.Enter>()
            val presses = mutableSetOf<PressInteraction.Press>()
            val drags = mutableSetOf<DragInteraction.Start>()
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is HoverInteraction.Enter -> hovers += interaction
                    is HoverInteraction.Exit -> hovers -= interaction.enter
                    is PressInteraction.Press -> presses += interaction
                    is PressInteraction.Release -> presses -= interaction.press
                    is PressInteraction.Cancel -> presses -= interaction.press
                    is DragInteraction.Start -> drags += interaction
                    is DragInteraction.Stop -> drags -= interaction.start
                    is DragInteraction.Cancel -> drags -= interaction.start
                }
                val strengths = MtsRippleConfiguration.rippleAlpha!!
                val target = when {
                    presses.isNotEmpty() -> strengths.pressedAlpha
                    drags.isNotEmpty() -> strengths.draggedAlpha
                    hovers.isNotEmpty() -> strengths.hoveredAlpha
                    else -> 0f
                }
                animation?.cancel()
                animation = launch { alpha.animateTo(target, tween(durationMillis = if (target > 0f) 90 else 150)) }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val strength = alpha.value
        if (strength > 0f) drawOutline(shape.createOutline(size, layoutDirection, this), color.copy(alpha = color.alpha * strength))
    }
}

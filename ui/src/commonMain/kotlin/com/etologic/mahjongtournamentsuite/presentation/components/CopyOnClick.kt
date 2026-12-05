package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberCopyTracking
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasizedIf
import kotlinx.coroutines.delay
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.copied_to_clipboard
import mahjongtournamentsuite.ui.generated.resources.copy_to_clipboard
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** What a copied value is, for the analytics (`value_copied`). */
enum class CopiedValue(val key: String) {
    APP_VERSION("app_version"),
    DATA_REVISION("data_revision"),
    TABLE_VERSION("table_version"),
    REPORT_ID("report_id"),
    USER_ID("user_id"),
    EMA_NUMBER("ema_number"),
}

/** Puts a text in the clipboard of the system. Tests replace it to read what was copied. */
fun interface ClipboardWriter {
    fun write(text: String)
}

/** The clipboard of the app. Null uses the one of Compose ([rememberSystemClipboardWriter]). */
val LocalClipboardWriter = staticCompositionLocalOf<ClipboardWriter?> { null }

/** How long the "Copied" notice stays. */
val CopiedNoticeDuration: Duration = 2.seconds

/**
 * A version or an ID that goes to the clipboard with a tap, a click or Enter, with a short notice at the bottom of the
 * window: "Copied: r123" (Ernesto, 2026-12-01). The same in both apps and on every platform.
 *
 * [value] is what is copied, which can be shorter than what [content] shows ("r123" from "Results r123 · checked …").
 * A blank [value] shows [content] without the click. The notice is a popup of this control, so it shows over a dialog
 * when the control is in one.
 */
@Composable
fun CopyOnClick(
    value: String,
    kind: CopiedValue,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (value.isBlank()) {
        Box(modifier) { content() }
        return
    }
    val copy = rememberCopyAction(value, kind)
    val interactionSource = remember { MutableInteractionSource() }
    FocusHighlightContainer(modifier = modifier, interactionSource = interactionSource, lightsUpContent = true) {
        val click = Modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = stringResource(Res.string.copy_to_clipboard),
                onClick = copy,
            )
            .activateOnEnter(enabled = true, onClick = copy)
        Box(click) { content() }
    }
}

/**
 * The copy of [value] for a control that takes the taps itself, such as a read-only text field: call the action on its
 * click. It shows the "Copied" notice of [CopyOnClick].
 */
@Composable
fun rememberCopyAction(value: String, kind: CopiedValue): () -> Unit {
    val writer = LocalClipboardWriter.current ?: rememberSystemClipboardWriter()
    val track = rememberCopyTracking(kind.key)
    // Each copy restarts the time of the notice. 0 hides it.
    var notice by remember { mutableIntStateOf(0) }
    if (notice > 0) {
        CopiedNotice(value)
        LaunchedEffect(notice) {
            delay(CopiedNoticeDuration)
            notice = 0
        }
    }
    return {
        writer.write(value)
        notice++
        track()
    }
}

/** A small text that is copied with a tap: [text] on the screen, [value] (the whole [text] by default) in the clipboard. */
@Composable
fun CopyableText(
    text: String,
    kind: CopiedValue,
    modifier: Modifier = Modifier,
    value: String = text,
    textModifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodySmall,
    color: Color = Color.Unspecified,
    fontFamily: FontFamily? = null,
    emphasized: Boolean = false,
) {
    CopyOnClick(value = value, kind = kind, modifier = modifier) {
        Text(text, modifier = textModifier, style = style.emphasizedIf(emphasized), color = color, fontFamily = fontFamily)
    }
}

/** The clipboard of Compose: Android, iOS, the desktop and the browser. */
@Suppress("DEPRECATION")
@Composable
fun rememberSystemClipboardWriter(): ClipboardWriter {
    val clipboard = LocalClipboardManager.current
    return remember(clipboard) { ClipboardWriter { clipboard.setText(AnnotatedString(it)) } }
}

/** The "Copied" notice: the common [BottomNotice]. */
@Composable
private fun CopiedNotice(value: String) {
    BottomNotice(stringResource(Res.string.copied_to_clipboard, value), Modifier.testTag(CopiedNoticeTag))
}

/**
 * A short message in a dark pill at the bottom center of the window, like a toast of Android, on every platform: "Copied",
 * "Hand 7 saved". Screen readers read it as it appears. With [icon] it starts with it, and [large] gives it a bigger text
 * for a message the player must not miss (UX review for older players, 5-dic-2026). The caller hides it after a while.
 */
@Composable
fun BottomNotice(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, large: Boolean = false) {
    val bottom = with(LocalDensity.current) { CopiedNoticeBottomMargin.roundToPx() }
    val position = remember(bottom) { BottomCenterOfWindow(bottom) }
    Popup(popupPositionProvider = position, properties = PopupProperties(focusable = false)) {
        Surface(
            shape = MtsTheme.shapes.pill,
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = 6.dp,
            modifier = modifier
                .padding(horizontal = MtsTheme.spacing.lg)
                .widthIn(max = 480.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Row(
                Modifier.padding(horizontal = MtsTheme.spacing.xl, vertical = if (large) MtsTheme.spacing.lg else MtsTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
            ) {
                icon?.let { Icon(it, contentDescription = null, Modifier.size(if (large) 28.dp else 20.dp), tint = MaterialTheme.colorScheme.inversePrimary) }
                Text(
                    text = text,
                    style = if (large) MaterialTheme.typography.titleMedium.emphasized() else MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The test tag of the "Copied" notice. */
const val CopiedNoticeTag = "copied-notice"

/** Room under the notice, over the navigation bar of a phone and the FABs. */
private val CopiedNoticeBottomMargin = 88.dp

/** Places a popup centered at the bottom of the window, wherever its control is. */
internal class BottomCenterOfWindow(private val bottomMargin: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset(
        x = ((windowSize.width - popupContentSize.width) / 2).coerceAtLeast(0),
        y = (windowSize.height - popupContentSize.height - bottomMargin).coerceAtLeast(0),
    )
}

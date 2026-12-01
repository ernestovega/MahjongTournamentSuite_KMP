package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryLink
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberOpenLink
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.action_close
import mahjongtournamentsuite.ui.generated.resources.credits_gong_text
import mahjongtournamentsuite.ui.generated.resources.credits_open_combinations
import mahjongtournamentsuite.ui.generated.resources.credits_open_timer
import mahjongtournamentsuite.ui.generated.resources.credits_tiles_text
import mahjongtournamentsuite.ui.generated.resources.credits_tiles_title
import mahjongtournamentsuite.ui.generated.resources.credits_gong_title
import mahjongtournamentsuite.ui.generated.resources.credits_title
import mahjongtournamentsuite.ui.generated.resources.credits_twemoji_text
import mahjongtournamentsuite.ui.generated.resources.credits_twemoji_title
import mahjongtournamentsuite.ui.generated.resources.flag_es
import mahjongtournamentsuite.ui.generated.resources.icon_chicken
import mahjongtournamentsuite.ui.generated.resources.icon_trophy
import mahjongtournamentsuite.ui.generated.resources.menu_credits
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * One work of somebody else that the apps use, with its author, its licence and the page it comes from.
 * [illustration] is an example of the work, above its text, like a few tiles. [openLabel] and [onOpen] are a button to
 * the screen of the app that uses it, like the Combinations for the tiles; null when the app has no such screen.
 */
class Credit(
    val title: String,
    val text: String,
    val url: String,
    val linkLabel: String,
    /** The kind of link for `link_opened`, one word of `TelemetryLink`. */
    val linkKind: String = TelemetryLink.CREDITS_SOURCE,
    val illustration: (@Composable () -> Unit)? = null,
    val openLabel: String? = null,
    val onOpen: (() -> Unit)? = null,
)

/** The tiles of the Combinations, by Martin Persson. Their licence asks for the link to his page. */
@Composable
private fun tilesCredit(onOpen: (() -> Unit)?) = Credit(
    title = stringResource(Res.string.credits_tiles_title),
    text = stringResource(Res.string.credits_tiles_text),
    url = "http://www.martinpersson.org",
    linkLabel = "www.martinpersson.org",
    linkKind = TelemetryLink.COMBINATIONS_SOURCE,
    // One tile of each kind: characters, dots, bamboos, a wind, a dragon, a flower and a season.
    illustration = { TileGroupsRow(CreditsExampleTiles, maxTileWidth = 32.dp, alignment = Alignment.TopCenter) },
    openLabel = stringResource(Res.string.credits_open_combinations),
    onOpen = onOpen,
)

private val CreditsExampleTiles = TileNotation.parse("1m 5p 9s E C 1f 1g")

/** The recording of the gong that starts the rounds in the Timer. Public domain, via Wikimedia Commons. */
@Composable
private fun gongCredit(onOpen: (() -> Unit)?) = Credit(
    title = stringResource(Res.string.credits_gong_title),
    text = stringResource(Res.string.credits_gong_text),
    url = "https://commons.wikimedia.org/wiki/File:Gong_or_bell_vibrant.ogg",
    linkLabel = "commons.wikimedia.org",
    openLabel = stringResource(Res.string.credits_open_timer),
    onOpen = onOpen,
)

/**
 * The flags and some icons (chicken, trophy, status of the tables) of both apps. CC-BY 4.0, which asks for the credit.
 * They show on many screens, so there is no button to one of them.
 */
@Composable
private fun twemojiCredit() = Credit(
    title = stringResource(Res.string.credits_twemoji_title),
    text = stringResource(Res.string.credits_twemoji_text),
    url = "https://github.com/jdecked/twemoji",
    linkLabel = "github.com/jdecked/twemoji",
    illustration = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Res.drawable.flag_es, Res.drawable.icon_chicken, Res.drawable.icon_trophy).forEach {
                Image(painterResource(it), contentDescription = null, modifier = Modifier.size(32.dp))
            }
        }
    },
)

/**
 * The credits of the suite, the same in both apps (Ernesto, 2026-12-01): the tiles, the gong and Twemoji.
 * [onOpenCombinations] and [onOpenTimer] open the screen that uses the tiles or the gong, when the app has it; the
 * dialog closes first. Null hides the button: the player app has no Timer, the admin app no Combinations.
 */
@Composable
fun AppCreditsDialog(onDismiss: () -> Unit, onOpenCombinations: (() -> Unit)? = null, onOpenTimer: (() -> Unit)? = null) {
    CreditsDialog(
        credits = listOf(
            tilesCredit(onOpenCombinations?.let { open -> { onDismiss(); open() } }),
            gongCredit(onOpenTimer?.let { open -> { onDismiss(); open() } }),
            twemojiCredit(),
        ),
        onDismiss = onDismiss,
    )
}

/**
 * The option "Credits" of the More menu of the main screens of both apps (Ernesto, 2026-12-01). The state of the dialog
 * is out of the button: on a phone the button is in the menu, which closes when it is pressed.
 */
@Composable
fun CreditsTopBarButton(onClick: () -> Unit) {
    AppTopBarButton(text = stringResource(Res.string.menu_credits), icon = Icons.Outlined.Info, onClick = onClick)
}

/**
 * The credits: the works of other people that it uses, each with its author, licence and a link to its page.
 * A cross in the top right corner closes it, like the profile; there is no Close button. The list scrolls when the
 * window is short.
 */
@Composable
private fun CreditsDialog(credits: List<Credit>, onDismiss: () -> Unit) {
    TrackedDialog("Credits") {
        AlertDialog(
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = onDismiss,
            title = {
                Box(Modifier.fillMaxWidth()) {
                    MtsDialogTitle(stringResource(Res.string.credits_title))
                    Box(Modifier.matchParentSize()) {
                        FocusedIconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                                .offset(x = 12.dp, y = (-12).dp),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.action_close))
                        }
                    }
                }
            },
            text = {
                // No 48 dp touch target around the compact link buttons, so that their gaps look like the others.
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().dialogVerticalScroll(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        credits.forEachIndexed { index, credit ->
                            if (index > 0) HorizontalDivider()
                            CreditSection(credit)
                        }
                    }
                }
            },
            confirmButton = {},
        )
    }
}

@Composable
private fun CreditSection(credit: Credit) {
    val openLink = rememberOpenLink(credit.linkKind)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            credit.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        credit.illustration?.invoke()
        Text(
            credit.text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (credit.openLabel != null && credit.onOpen != null) {
            // The screen of the app that uses the work.
            OutlinedButton(
                onClick = credit.onOpen,
                modifier = Modifier.defaultMinSize(minHeight = 1.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) { ButtonText(credit.openLabel) }
        }
        TextButton(
            onClick = { openLink(credit.url) },
            modifier = Modifier.defaultMinSize(minHeight = 1.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.tertiary),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        ) { ButtonText(credit.linkLabel) }
    }
}

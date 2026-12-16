package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.navigation.OpenElsewhere
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteAppHandoff
import com.etologic.mahjongtournamentsuite.presentation.platform.appTabOpener
import com.etologic.mahjongtournamentsuite.presentation.platform.currentAppSwitcher
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.app_chooser_hint
import mahjongtournamentsuite.ui.generated.resources.app_chooser_title
import mahjongtournamentsuite.ui.generated.resources.app_switch_to_admin
import mahjongtournamentsuite.ui.generated.resources.app_switch_to_player
import org.jetbrains.compose.resources.stringResource

/** The icon of each application, the same on the switch button and in the chooser. */
private val SuiteApp.icon: ImageVector
    get() = when (this) {
        SuiteApp.PLAYER -> Icons.Default.Smartphone
        SuiteApp.ADMIN -> Icons.Default.AdminPanelSettings
    }

/**
 * The top bar button that opens the other application of the suite, [target]. It shows nothing where the platform
 * cannot open it. The caller shows it only to admins and editors. With a [tournamentId] the other app opens that
 * tournament, so the button of a tournament lands on the same tournament (Ernesto, 2026-12-14).
 */
@Composable
fun SuiteAppSwitchButton(target: SuiteApp, tournamentId: String? = null) {
    val switcher = currentAppSwitcher() ?: return
    val label = when (target) {
        SuiteApp.PLAYER -> stringResource(Res.string.app_switch_to_player)
        SuiteApp.ADMIN -> stringResource(Res.string.app_switch_to_admin)
    }
    val open = {
        tournamentId?.let { SuiteAppHandoff.request(target, it) }
        switcher(target)
    }
    AppTopBarButton(
        text = label,
        icon = target.icon,
        // On the web the wheel or Ctrl+click opens the other app in a new tab of the browser, on the same tournament.
        onClick = appTabOpener?.let { tab -> OpenElsewhere(inNewTab = { tab(target, tournamentId) }, open = open) } ?: open,
    )
}

/**
 * The step after the sign-in of an admin or an editor: the player app or the admin app. [onChoose] gets the choice.
 * Closing the dialog keeps the player app. The top bar of each app can switch to the other one later.
 */
@Composable
fun SuiteAppChooserDialog(onChoose: (app: SuiteApp) -> Unit) {
    TrackedDialog("AppChooser") {
        AlertDialog(
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = { onChoose(SuiteApp.PLAYER) },
            title = { MtsDialogTitleWithInfo(stringResource(Res.string.app_chooser_title), stringResource(Res.string.app_chooser_hint)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // With big letters the two names do not fit side by side without breaking their words: one card
                    // under the other, as wide as the dialog (UX audit, 12-dic-2026).
                    if (LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ChooserCard(SuiteApp.PLAYER, stringResource(Res.string.app_switch_to_player), Modifier.fillMaxWidth(), square = false) { onChoose(SuiteApp.PLAYER) }
                            ChooserCard(SuiteApp.ADMIN, stringResource(Res.string.app_switch_to_admin), Modifier.fillMaxWidth(), square = false) { onChoose(SuiteApp.ADMIN) }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ChooserCard(SuiteApp.PLAYER, stringResource(Res.string.app_switch_to_player), Modifier.weight(1f)) { onChoose(SuiteApp.PLAYER) }
                            ChooserCard(SuiteApp.ADMIN, stringResource(Res.string.app_switch_to_admin), Modifier.weight(1f)) { onChoose(SuiteApp.ADMIN) }
                        }
                    }
                }
            },
            confirmButton = {},
        )
    }
}

/**
 * A card with the icon of the app and its name, square or taller: with big letters a square cut the name (UX review,
 * 12-dic-2026), so the card grows down to show it whole.
 */
@Composable
private fun ChooserCard(app: SuiteApp, title: String, modifier: Modifier, square: Boolean = true, onClick: () -> Unit) {
    MtsCard(style = MtsCardStyle.Outlined, onClick = onClick, modifier = modifier) {
        // The square goes on the column, so its icon and name stay centered in it.
        Column(
            modifier = Modifier.fillMaxWidth().then(if (square) Modifier.atLeastSquare() else Modifier).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(app.icon, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
}

/** At least as high as it is wide, and higher when its content needs it. */
private fun Modifier.atLeastSquare(): Modifier = layout { measurable, constraints ->
    val side = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
    val minHeight = side.coerceIn(constraints.minHeight, constraints.maxHeight)
    val placeable = measurable.measure(constraints.copy(minHeight = minHeight))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

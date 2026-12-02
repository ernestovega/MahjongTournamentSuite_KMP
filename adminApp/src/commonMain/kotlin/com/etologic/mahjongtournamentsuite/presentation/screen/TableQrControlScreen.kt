package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryQrControlAction
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.presentation.theme.icon
import com.etologic.mahjongtournamentsuite.presentation.theme.label
import kotlinx.coroutines.flow.flowOf
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_display
import mahjongtournamentsuite.adminapp.generated.resources.table_qr_control
import mahjongtournamentsuite.adminapp.generated.resources.table_qr_control_not_open_message
import mahjongtournamentsuite.adminapp.generated.resources.table_qr_control_not_open_title
import mahjongtournamentsuite.adminapp.generated.resources.table_qr_open_another_projection
import mahjongtournamentsuite.adminapp.generated.resources.table_qr_open_projection
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSegmentedButton as SegmentedButton

/**
 * Runs the projected QR of a tournament, like the control of the ranking (Ernesto, 2026-11-30): the "QR" button of the
 * tournament always opens this screen, and the projection opens from here. Here go the theme and the language of the
 * projection; "Open projection" opens a window, and with one open, "Open another projection" opens one more, so the
 * room can have several screens. An open window follows the theme and the language at once.
 */
@Composable
fun TableQrControlScreen(
    /** The name of the tournament for the subtitle. Null while it loads. */
    tournamentName: String?,
    /** The link that the code opens. Null while the tournament loads: nothing opens yet. */
    link: String?,
    onOpenProjection: (dark: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val themes by TableQrDisplayLink.dark.collectAsState()
    val dark = link?.let { themes[it] } ?: false
    val openFlow = remember(link) { link?.let(TableQrDisplayLink::openFlow) ?: flowOf(false) }
    val projectionOpen by openFlow.collectAsState(initial = link != null && TableQrDisplayLink.isOpen(link))
    // Asks the tabs of the browser which projections they show, so the buttons know whether one is open.
    LaunchedEffect(link) { if (link != null) TableQrDisplayLink.ping() }
    val telemetry = LocalTelemetry.current
    val open = {
        if (link != null) {
            telemetry.event(TelemetryEvent.QR_CONTROL, mapOf(TelemetryParam.ACTION to TelemetryQrControlAction.PROJECTION_OPENED))
            onOpenProjection(dark)
        }
    }
    val openLabel = stringResource(if (projectionOpen) Res.string.table_qr_open_another_projection else Res.string.table_qr_open_projection)

    AppScaffold(
        title = stringResource(Res.string.table_qr_control),
        subtitle = tournamentName,
        onBack = onBack,
        actions = {
            // With a projection open, it opens one more: the room can have several screens.
            Box(Modifier.testTag("table_qr_open_projection")) {
                AppTopBarButton(text = openLabel, icon = Icons.AutoMirrored.Filled.OpenInNew, onClick = open, enabled = link != null)
            }
        },
    ) {
        ScreenColumn(
            maxWidth = 760.dp,
            scrollable = true,
            contentPadding = PaddingValues(MtsTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        ) {
            if (!projectionOpen) {
                SectionCard(
                    modifier = Modifier.testTag("table_qr_control_not_open"),
                    title = stringResource(Res.string.table_qr_control_not_open_title),
                ) {
                    Text(stringResource(Res.string.table_qr_control_not_open_message))
                    FocusedButton(onClick = open, enabled = link != null) {
                        ButtonText(stringResource(Res.string.table_qr_open_projection))
                    }
                }
            }
            SectionCard(title = stringResource(Res.string.ranking_control_display)) {
                // The theme of the projection, not of this screen: black on white, which a projector shows brightest,
                // or white on dark.
                val options = listOf(ThemePreference.Light to false, ThemePreference.Dark to true)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().testTag("table_qr_control_theme")) {
                    options.forEachIndexed { index, (theme, optionDark) ->
                        SegmentedButton(
                            selected = dark == optionDark,
                            onClick = { if (link != null) TableQrDisplayLink.setDark(link, optionDark) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            modifier = Modifier.testTag(if (optionDark) "table_qr_theme_dark" else "table_qr_theme_light"),
                            icon = { Icon(theme.icon, contentDescription = null) },
                            label = { Text(theme.label) },
                        )
                    }
                }
                // The language that the room reads on the QR, English by default (Ernesto, 2026-11-29).
                ProjectionLanguageSelector(Projection.QR, Modifier.fillMaxWidth())
            }
        }
    }
}

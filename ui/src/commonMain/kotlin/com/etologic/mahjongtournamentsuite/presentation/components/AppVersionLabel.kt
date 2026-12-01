package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.app_version_label
import org.jetbrains.compose.resources.stringResource

/**
 * The version of the running product: the web, the admin app or the player app.
 * Each entry point provides its own version from `AppVersion`. Empty hides [AppVersionLabel].
 */
val LocalAppVersion = staticCompositionLocalOf { "" }

@Composable
fun AppVersionLabel(
    modifier: Modifier = Modifier,
) {
    val version = LocalAppVersion.current
    if (version.isEmpty()) return
    // A tap copies the version, for support (Ernesto, 2026-12-01). The room of the focus mark is part of the 8 dp.
    CopyableText(
        text = stringResource(Res.string.app_version_label, version),
        value = version,
        kind = CopiedValue.APP_VERSION,
        modifier = modifier,
        textModifier = Modifier.padding(5.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
    )
}


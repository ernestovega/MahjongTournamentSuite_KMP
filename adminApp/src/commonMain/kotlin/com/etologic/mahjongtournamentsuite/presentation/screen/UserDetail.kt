package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDotSeparatedText
import com.etologic.mahjongtournamentsuite.presentation.components.ProfilePhoto
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.account_permissions
import mahjongtournamentsuite.adminapp.generated.resources.admin_organizations
import mahjongtournamentsuite.adminapp.generated.resources.delete_account_action
import mahjongtournamentsuite.adminapp.generated.resources.disable_account_action
import mahjongtournamentsuite.adminapp.generated.resources.edit
import mahjongtournamentsuite.adminapp.generated.resources.ema_id
import mahjongtournamentsuite.adminapp.generated.resources.email_hidden
import mahjongtournamentsuite.adminapp.generated.resources.enable_account
import mahjongtournamentsuite.adminapp.generated.resources.remove_from_my_organizations
import mahjongtournamentsuite.adminapp.generated.resources.role
import mahjongtournamentsuite.adminapp.generated.resources.send_password_reset_email
import mahjongtournamentsuite.adminapp.generated.resources.tournament_assignments
import mahjongtournamentsuite.adminapp.generated.resources.user_status_active
import mahjongtournamentsuite.adminapp.generated.resources.user_status_disabled
import org.jetbrains.compose.resources.stringResource

/** The test tag of the EDIT button of the details of an account. */
internal const val USER_DETAIL_EDIT_TAG = "userDetailEdit"

/** What the details of an account do. A null action has no button. */
internal class UserDetailActions(
    val onEdit: (() -> Unit)?,
    val onResetPassword: () -> Unit,
    val onEditPermissions: () -> Unit,
    val onRemoveFromMyOrganizations: () -> Unit,
    val onChangeDisabled: () -> Unit,
    val onDelete: () -> Unit,
)

/**
 * The details of an account, read only, as the details of an EMA player (Ernesto, 2026-12-02): the photo, the alias and
 * the email, the role, the EMA player, the organizations and the tournaments. EDIT opens the form of the account; the
 * other buttons act on it at once or after their own dialog, as the account dialog did.
 */
@Composable
internal fun ColumnScope.UserDetailContent(
    user: ManagedUser,
    emaPlayer: Player?,
    organizations: List<Organization>,
    access: AdminStatus,
    isSelf: Boolean,
    enabled: Boolean,
    actions: UserDetailActions,
) {
    val name = user.alias.ifBlank { user.email }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ProfilePhoto(photoUrl = user.photoUrl, name = name, size = 96.dp)
        if (user.alias.isNotBlank()) {
            Text(user.alias, style = MaterialTheme.typography.titleMedium.emphasized(), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        }
        Text(
            if (user.emailHidden) stringResource(Res.string.email_hidden) else user.email,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(if (user.disabled) Res.string.user_status_disabled else Res.string.user_status_active),
            style = MaterialTheme.typography.labelLarge.emphasized(),
            color = if (user.disabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
    }
    DetailSection(stringResource(Res.string.role)) {
        Text(user.roles.sorted().map { it.label() }.joinToString(" + ").ifBlank { user.role.label() })
    }
    user.emaId?.let { emaId ->
        DetailSection(stringResource(Res.string.ema_id)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                emaPlayer?.country?.takeIf { it.isNotBlank() }?.let { CountryFlag(code = it, width = 20.dp) }
                MtsDotSeparatedText(listOfNotNull(emaId, emaPlayer?.let { "${it.firstName} ${it.lastName}".trim() }).joinToString(" · "))
            }
        }
    }
    if (user.adminOrganizations.isNotEmpty()) {
        DetailSection(stringResource(Res.string.admin_organizations)) {
            user.adminOrganizations.map { id -> organizations.firstOrNull { it.id == id }?.name ?: id }.sorted().forEach { Text(it) }
        }
    }
    if (user.tournamentAssignments.isNotEmpty()) {
        DetailSection(stringResource(Res.string.tournament_assignments)) {
            user.tournamentAssignments.map { it.tournamentName.ifBlank { it.tournamentId } }.forEach { Text(it) }
        }
    }
    // EDIT on top, filled. The account actions under it, outlined, the destructive ones in red.
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        actions.onEdit?.let {
            FocusedButton(onClick = it, enabled = enabled, buttonModifier = Modifier.testTag(USER_DETAIL_EDIT_TAG)) { ButtonText(stringResource(Res.string.edit)) }
        }
        if (isSelf) return@Column
        if (access.canSendPasswordResets && !user.emailHidden) {
            FocusedOutlinedButton(onClick = actions.onResetPassword, enabled = enabled) { ButtonText(stringResource(Res.string.send_password_reset_email)) }
        }
        // The role of an editor or a club admin can be a custom one, with single permissions changed.
        val customizable = GlobalUserRole.SUPER_ADMIN !in user.roles && (GlobalUserRole.EDITOR in user.roles || GlobalUserRole.CLUB_ADMIN in user.roles)
        if (customizable && access.canManageStaff && (user.canManage || access.isSuperAdmin)) {
            FocusedOutlinedButton(onClick = actions.onEditPermissions, enabled = enabled) { ButtonText(stringResource(Res.string.account_permissions)) }
        }
        // A club admin takes the account out of its organizations. A super admin disables or deletes it.
        if (access.canRequestRemoval && GlobalUserRole.SUPER_ADMIN !in user.roles) {
            FocusedOutlinedButton(
                onClick = actions.onRemoveFromMyOrganizations,
                enabled = enabled,
                colors = MtsButtons.destructiveOutlinedColors(),
                border = MtsButtons.destructiveBorder(enabled),
            ) { ButtonText(stringResource(Res.string.remove_from_my_organizations)) }
        }
        if (access.canDisableUsers) {
            // Enabling an account again is not destructive: only Disable is red.
            FocusedOutlinedButton(
                onClick = actions.onChangeDisabled,
                enabled = enabled,
                colors = if (user.disabled) ButtonDefaults.outlinedButtonColors() else MtsButtons.destructiveOutlinedColors(),
                border = if (user.disabled) ButtonDefaults.outlinedButtonBorder(enabled) else MtsButtons.destructiveBorder(enabled),
            ) { ButtonText(stringResource(if (user.disabled) Res.string.enable_account else Res.string.disable_account_action)) }
        }
        if (access.canDeleteUsers) {
            FocusedOutlinedButton(
                onClick = actions.onDelete,
                enabled = enabled,
                colors = MtsButtons.destructiveOutlinedColors(),
                border = MtsButtons.destructiveBorder(enabled),
            ) { ButtonText(stringResource(Res.string.delete_account_action)) }
        }
    }
}

/** One value of the details: its name in small bold letters above it. */
@Composable
private fun DetailSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelMedium.emphasized(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}
